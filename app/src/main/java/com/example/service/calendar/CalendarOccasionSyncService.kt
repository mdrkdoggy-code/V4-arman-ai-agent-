package com.example.service.calendar

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.model.DataSourceType
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

sealed interface ProviderFetchOutcome {
    data class Fetched(
        val providerId: String,
        val occasions: List<CalendarOccasionEntity>
    ) : ProviderFetchOutcome

    data class PendingConfiguration(
        val providerId: String,
        val reason: String
    ) : ProviderFetchOutcome

    data class NetworkOrParseError(
        val providerId: String,
        val errorMessage: String
    ) : ProviderFetchOutcome
}

data class ProviderSyncReport(
    val providerId: String,
    val displayNameFa: String,
    val displayNameEn: String,
    val categories: Set<OccasionCategory>,
    val status: ProviderSyncStatus,
    val mergedCount: Int = 0,
    val details: String = ""
)

enum class ProviderSyncStatus {
    SYNCED,
    PENDING_CONFIGURATION,
    OFFLINE,
    ERROR
}

sealed interface CalendarSyncResult {
    data class Success(
        val syncedYear: Int,
        val mergedCount: Int,
        val syncedAtEpochMillis: Long,
        val providerReports: List<ProviderSyncReport> = emptyList()
    ) : CalendarSyncResult

    data class PartialSuccess(
        val syncedYear: Int,
        val mergedCount: Int,
        val syncedAtEpochMillis: Long,
        val providerReports: List<ProviderSyncReport>
    ) : CalendarSyncResult

    data class PendingProviderIntegration(
        val targetYear: Int,
        val providerReports: List<ProviderSyncReport>
    ) : CalendarSyncResult

    data class OfflineOrUnavailable(
        val reason: String,
        val providerReports: List<ProviderSyncReport> = emptyList()
    ) : CalendarSyncResult

    // Kept for backward compatibility
    data class Phase01ServiceReady(val targetYear: Int) : CalendarSyncResult
}

/**
 * Modular synchronization contract for the ONLY network-enabled feature in ARMAN AGENT.
 */
interface CalendarOccasionSyncService {
    suspend fun syncOccasionsForYear(jalaliYear: Int): CalendarSyncResult
}

interface OccasionDataProvider {
    val providerId: String
    val displayNameFa: String
    val displayNameEn: String
    val supportedCategories: Set<OccasionCategory>
    suspend fun fetchOccasions(jalaliYear: Int): ProviderFetchOutcome
}

/**
 * Isolated HTTP client used strictly by Calendar Occasion providers.
 * No other module in ARMAN AGENT uses HttpURLConnection or network calls.
 */
class HttpOccasionFeedClient {
    suspend fun fetchJson(feedUrl: String): String = withContext(Dispatchers.IO) {
        val url = URL(feedUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

class ConfigurableFeedOccasionProvider(
    override val providerId: String,
    override val displayNameFa: String,
    override val displayNameEn: String,
    override val supportedCategories: Set<OccasionCategory>,
    private val defaultCategory: OccasionCategory,
    private val urlProvider: suspend () -> String,
    private val httpClient: HttpOccasionFeedClient = HttpOccasionFeedClient()
) : OccasionDataProvider {

    override suspend fun fetchOccasions(jalaliYear: Int): ProviderFetchOutcome {
        val rawUrl = urlProvider().trim()
        if (rawUrl.isEmpty()) {
            return ProviderFetchOutcome.PendingConfiguration(
                providerId = providerId,
                reason = "No verified feed URL configured"
            )
        }
        return try {
            val resolvedUrl = rawUrl
                .replace("{jalaliYear}", jalaliYear.toString())
                .replace("{year}", (jalaliYear + 621).toString())
            val body = httpClient.fetchJson(resolvedUrl)
            val parsed = parseOccasionFeedJson(
                rawJson = body,
                targetJalaliYear = jalaliYear,
                sourceName = displayNameEn,
                defaultCategory = defaultCategory
            )
            ProviderFetchOutcome.Fetched(providerId = providerId, occasions = parsed)
        } catch (e: Exception) {
            ProviderFetchOutcome.NetworkOrParseError(
                providerId = providerId,
                errorMessage = e.message ?: "Network error"
            )
        }
    }

    companion object {
        fun parseOccasionFeedJson(
            rawJson: String,
            targetJalaliYear: Int,
            sourceName: String,
            defaultCategory: OccasionCategory
        ): List<CalendarOccasionEntity> {
            val now = System.currentTimeMillis()
            val trimmed = rawJson.trim()
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("occasions")
                    ?: obj.optJSONArray("holidays")
                    ?: obj.optJSONArray("data")
                    ?: JSONArray()
            }

            val results = ArrayList<CalendarOccasionEntity>(array.length())
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val titleFa = item.optString("titleFa")
                    .ifBlank { item.optString("title") }
                    .ifBlank { item.optString("localName") }
                    .ifBlank { item.optString("name") }
                    .ifBlank { item.optString("event_name") }
                val titleEn = item.optString("titleEn")
                    .ifBlank { item.optString("name") }
                    .ifBlank { titleFa }
                if (titleFa.isBlank()) continue

                // Resolve Jalali & Gregorian dates cleanly
                val jalaliYear: Int
                val jalaliMonth: Int
                val jalaliDay: Int
                val gregorianIso: String

                if (item.has("jalaliYear") && item.has("jalaliMonth") && item.has("jalaliDay")) {
                    jalaliYear = item.optInt("jalaliYear", targetJalaliYear)
                    jalaliMonth = item.optInt("jalaliMonth", 1)
                    jalaliDay = item.optInt("jalaliDay", 1)
                    gregorianIso = item.optString("gregorianDateIso")
                        .ifBlank { JalaliDateUtil.toGregorianIso(jalaliYear, jalaliMonth, jalaliDay) }
                } else {
                    val gDate = item.optString("date").ifBlank { item.optString("gregorianDateIso") }
                    val parts = gDate.split("-")
                    if (parts.size == 3) {
                        val gy = parts[0].toIntOrNull() ?: continue
                        val gm = parts[1].toIntOrNull() ?: continue
                        val gd = parts[2].toIntOrNull() ?: continue
                        val j = JalaliDateUtil.gregorianToJalali(gy, gm, gd)
                        jalaliYear = j.year
                        jalaliMonth = j.month
                        jalaliDay = j.day
                        gregorianIso = "%04d-%02d-%02d".format(gy, gm, gd)
                    } else {
                        continue
                    }
                }

                val category = item.optString("category").takeIf { it.isNotBlank() }?.let { rawCat ->
                    OccasionCategory.entries.firstOrNull { it.name == rawCat }
                } ?: defaultCategory

                val importance = item.optString("importance").takeIf { it.isNotBlank() }?.let { rawImp ->
                    OccasionImportance.entries.firstOrNull { it.name == rawImp }
                } ?: if (item.optBoolean("isHoliday", false) || item.optBoolean("nationalHoliday", false)) {
                    OccasionImportance.HIGH
                } else {
                    OccasionImportance.NORMAL
                }

                val externalSourceId = item.optString("externalSourceId")
                    .ifBlank { item.optString("id") }
                    .ifBlank { "${gregorianIso}_${titleEn.lowercase().replace(Regex("[^a-z0-9]+"), "_")}" }
                val externalKey = item.optString("externalKey")
                    .ifBlank { "${sourceName.lowercase().replace(" ", "_")}_$externalSourceId" }

                results.add(
                    CalendarOccasionEntity(
                        id = UUID.randomUUID().toString(),
                        externalKey = externalKey,
                        titleFa = titleFa,
                        titleEn = titleEn,
                        category = category,
                        importance = importance,
                        description = item.optString("description", ""),
                        isHoliday = item.optBoolean("isHoliday", false) ||
                            item.optBoolean("is_holiday", false) ||
                            item.optBoolean("nationalHoliday", false),
                        isLunar = item.optBoolean("isLunar", false),
                        jalaliYear = jalaliYear,
                        jalaliMonth = jalaliMonth,
                        jalaliDay = jalaliDay,
                        gregorianDateIso = gregorianIso,
                        sourceType = DataSourceType.ONLINE_SYNCED,
                        sourceName = sourceName,
                        externalSourceId = externalSourceId,
                        syncYear = jalaliYear,
                        lastSyncedAtEpochMillis = now,
                        sourceUpdatedAtEpochMillis = item.optLong("sourceUpdatedAtEpochMillis", now),
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                        isVisible = true,
                        notes = item.optString("notes", "")
                    )
                )
            }
            return results
        }
    }
}

class OccasionSyncCoordinator(
    private val context: Context?,
    private val occasionRepository: CalendarOccasionRepository,
    private val settingsRepository: SettingsRepository?,
    private val providers: List<OccasionDataProvider>,
    private val networkChecker: (() -> Boolean)? = null
) : CalendarOccasionSyncService {

    override suspend fun syncOccasionsForYear(jalaliYear: Int): CalendarSyncResult {
        val isOnline = networkChecker?.invoke() ?: defaultIsNetworkAvailable()
        if (!isOnline) {
            val offlineReports = providers.map {
                ProviderSyncReport(
                    providerId = it.providerId,
                    displayNameFa = it.displayNameFa,
                    displayNameEn = it.displayNameEn,
                    categories = it.supportedCategories,
                    status = ProviderSyncStatus.OFFLINE,
                    details = "No active internet connection"
                )
            }
            return CalendarSyncResult.OfflineOrUnavailable(
                reason = "Offline / airplane mode",
                providerReports = offlineReports
            )
        }

        val now = System.currentTimeMillis()
        val reports = mutableListOf<ProviderSyncReport>()
        var totalMerged = 0
        var syncedProviders = 0
        var pendingProviders = 0
        var failedProviders = 0

        for (provider in providers) {
            when (val outcome = provider.fetchOccasions(jalaliYear)) {
                is ProviderFetchOutcome.Fetched -> {
                    val count = occasionRepository.mergeSyncedOccasions(outcome.occasions)
                    totalMerged += count
                    syncedProviders++
                    reports.add(
                        ProviderSyncReport(
                            providerId = provider.providerId,
                            displayNameFa = provider.displayNameFa,
                            displayNameEn = provider.displayNameEn,
                            categories = provider.supportedCategories,
                            status = ProviderSyncStatus.SYNCED,
                            mergedCount = count
                        )
                    )
                }
                is ProviderFetchOutcome.PendingConfiguration -> {
                    pendingProviders++
                    reports.add(
                        ProviderSyncReport(
                            providerId = provider.providerId,
                            displayNameFa = provider.displayNameFa,
                            displayNameEn = provider.displayNameEn,
                            categories = provider.supportedCategories,
                            status = ProviderSyncStatus.PENDING_CONFIGURATION,
                            details = outcome.reason
                        )
                    )
                }
                is ProviderFetchOutcome.NetworkOrParseError -> {
                    failedProviders++
                    reports.add(
                        ProviderSyncReport(
                            providerId = provider.providerId,
                            displayNameFa = provider.displayNameFa,
                            displayNameEn = provider.displayNameEn,
                            categories = provider.supportedCategories,
                            status = ProviderSyncStatus.ERROR,
                            details = outcome.errorMessage
                        )
                    )
                }
            }
        }

        return when {
            syncedProviders > 0 && failedProviders == 0 && pendingProviders == 0 -> {
                settingsRepository?.recordOccasionSync(jalaliYear, now, "SYNCED_$totalMerged")
                CalendarSyncResult.Success(jalaliYear, totalMerged, now, reports)
            }
            syncedProviders > 0 -> {
                settingsRepository?.recordOccasionSync(jalaliYear, now, "PARTIAL_$totalMerged")
                CalendarSyncResult.PartialSuccess(jalaliYear, totalMerged, now, reports)
            }
            failedProviders > 0 -> {
                settingsRepository?.recordOccasionSync(jalaliYear, null, "ERROR")
                CalendarSyncResult.OfflineOrUnavailable("Provider sync failed", reports)
            }
            else -> {
                settingsRepository?.recordOccasionSync(jalaliYear, null, "PENDING_INTEGRATION")
                CalendarSyncResult.PendingProviderIntegration(jalaliYear, reports)
            }
        }
    }

    private fun defaultIsNetworkAvailable(): Boolean {
        val ctx = context ?: return true
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun buildDefaultProviders(settingsRepository: SettingsRepository): List<OccasionDataProvider> {
            return listOf(
                ConfigurableFeedOccasionProvider(
                    providerId = "iranian_official",
                    displayNameFa = "مناسبت‌ها و تعطیلات رسمی ایران",
                    displayNameEn = "Iranian Official & National Holidays",
                    supportedCategories = setOf(
                        OccasionCategory.IRANIAN_NATIONAL,
                        OccasionCategory.IRANIAN_RELIGIOUS,
                        OccasionCategory.IRANIAN_OFFICIAL_HOLIDAY
                    ),
                    defaultCategory = OccasionCategory.IRANIAN_OFFICIAL_HOLIDAY,
                    urlProvider = { settingsRepository.settingsFlow.first().iranianFeedUrl }
                ),
                ConfigurableFeedOccasionProvider(
                    providerId = "international_observances",
                    displayNameFa = "مناسبت‌های بین‌المللی",
                    displayNameEn = "International Observances",
                    supportedCategories = setOf(OccasionCategory.INTERNATIONAL),
                    defaultCategory = OccasionCategory.INTERNATIONAL,
                    urlProvider = { settingsRepository.settingsFlow.first().internationalFeedUrl }
                ),
                ConfigurableFeedOccasionProvider(
                    providerId = "commercial_marketing",
                    displayNameFa = "مناسبت‌های تجاری و بازاریابی",
                    displayNameEn = "Commercial & Marketing Dates",
                    supportedCategories = setOf(OccasionCategory.COMMERCIAL_MARKETING),
                    defaultCategory = OccasionCategory.COMMERCIAL_MARKETING,
                    urlProvider = { settingsRepository.settingsFlow.first().commercialFeedUrl }
                )
            )
        }
    }
}
