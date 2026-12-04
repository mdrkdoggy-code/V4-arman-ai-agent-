package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.model.DataSourceType
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CalendarOccasionRepository(
    private val occasionDao: CalendarOccasionDao,
    private val database: ArmanDatabase? = null
) {
    fun observeAllOccasions(): Flow<List<CalendarOccasionEntity>> = occasionDao.observeAllOccasions()

    fun observeTotalCount(): Flow<Int> = occasionDao.observeOccasionCount()

    fun observeOnlineSyncedCount(): Flow<Int> = occasionDao.observeCountBySource(DataSourceType.ONLINE_SYNCED)

    fun observeLocalAdminCount(): Flow<Int> = occasionDao.observeCountBySource(DataSourceType.LOCAL_ADMIN)

    suspend fun addCustomOccasion(
        titleFa: String,
        titleEn: String,
        jalaliYear: Int,
        jalaliMonth: Int,
        jalaliDay: Int,
        category: OccasionCategory = OccasionCategory.CUSTOM_ADMIN,
        importance: OccasionImportance = OccasionImportance.NORMAL,
        description: String = "",
        isHoliday: Boolean,
        isLunar: Boolean,
        notes: String
    ): CalendarOccasionEntity {
        val now = System.currentTimeMillis()
        val iso = JalaliDateUtil.toGregorianIso(jalaliYear, jalaliMonth, jalaliDay)
        val entity = CalendarOccasionEntity(
            id = UUID.randomUUID().toString(),
            externalKey = null,
            titleFa = titleFa.trim(),
            titleEn = titleEn.trim().ifEmpty { titleFa.trim() },
            category = category,
            importance = importance,
            description = description.trim(),
            isHoliday = isHoliday,
            isLunar = isLunar,
            jalaliYear = jalaliYear,
            jalaliMonth = jalaliMonth,
            jalaliDay = jalaliDay,
            gregorianDateIso = iso,
            sourceType = DataSourceType.LOCAL_ADMIN,
            sourceName = "Admin",
            externalSourceId = null,
            syncYear = null,
            lastSyncedAtEpochMillis = null,
            sourceUpdatedAtEpochMillis = null,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
            isVisible = true,
            notes = notes.trim()
        )
        occasionDao.insertOccasion(entity)
        return entity
    }

    suspend fun updateCustomOccasion(
        occasionId: String,
        titleFa: String,
        titleEn: String,
        jalaliYear: Int,
        jalaliMonth: Int,
        jalaliDay: Int,
        category: OccasionCategory,
        importance: OccasionImportance,
        description: String,
        isHoliday: Boolean,
        isLunar: Boolean,
        isVisible: Boolean,
        notes: String
    ) {
        val existing = occasionDao.getOccasionById(occasionId) ?: return
        // Protect online-synced origin type; allow editing custom admin fields & global metadata safely
        val now = System.currentTimeMillis()
        val iso = JalaliDateUtil.toGregorianIso(jalaliYear, jalaliMonth, jalaliDay)
        val updated = if (existing.sourceType == DataSourceType.LOCAL_ADMIN) {
            existing.copy(
                titleFa = titleFa.trim(),
                titleEn = titleEn.trim().ifEmpty { titleFa.trim() },
                category = category,
                importance = importance,
                description = description.trim(),
                isHoliday = isHoliday,
                isLunar = isLunar,
                jalaliYear = jalaliYear,
                jalaliMonth = jalaliMonth,
                jalaliDay = jalaliDay,
                gregorianDateIso = iso,
                isVisible = isVisible,
                notes = notes.trim(),
                updatedAtEpochMillis = now
            )
        } else {
            // For online-synced occasions, administrator can customize category/importance/visibility/notes locally
            existing.copy(
                category = category,
                importance = importance,
                isVisible = isVisible,
                notes = notes.trim(),
                updatedAtEpochMillis = now
            )
        }
        occasionDao.updateOccasion(updated)
    }

    suspend fun setVisibility(occasionId: String, isVisible: Boolean) {
        occasionDao.updateVisibility(occasionId, isVisible, System.currentTimeMillis())
    }

    /**
     * Upserts occasions retrieved from online providers inside an atomic transaction.
     * - Deduplicates by externalKey.
     * - Never overwrites or deletes LOCAL_ADMIN occasions.
     * - Preserves user-configured visibility & local notes on existing ONLINE_SYNCED rows.
     * - Updates lunar or shifted dates when source data changes.
     */
    suspend fun mergeSyncedOccasions(occasions: List<CalendarOccasionEntity>): Int {
        if (occasions.isEmpty()) return 0
        val performMerge: suspend () -> Int = {
            var mergedCount = 0
            val now = System.currentTimeMillis()
            for (incoming in occasions) {
                val key = incoming.externalKey
                val existing = if (key != null) occasionDao.getByExternalKey(key) else null
                if (existing != null && existing.sourceType == DataSourceType.LOCAL_ADMIN) {
                    // Never overwrite LOCAL_ADMIN records
                    continue
                }
                if (existing != null) {
                    val target = incoming.copy(
                        id = existing.id,
                        sourceType = DataSourceType.ONLINE_SYNCED,
                        isVisible = existing.isVisible,
                        notes = existing.notes.ifBlank { incoming.notes },
                        createdAtEpochMillis = if (existing.createdAtEpochMillis > 0L) existing.createdAtEpochMillis else now,
                        updatedAtEpochMillis = now
                    )
                    occasionDao.updateOccasion(target)
                } else {
                    val target = incoming.copy(
                        sourceType = DataSourceType.ONLINE_SYNCED,
                        createdAtEpochMillis = if (incoming.createdAtEpochMillis > 0L) incoming.createdAtEpochMillis else now,
                        updatedAtEpochMillis = now
                    )
                    occasionDao.insertOccasion(target)
                }
                mergedCount++
            }
            mergedCount
        }
        return if (database != null) {
            database.withTransaction { performMerge() }
        } else {
            performMerge()
        }
    }

    suspend fun deleteCustomOccasion(id: String) {
        occasionDao.deleteCustomOccasion(id = id, requiredSource = DataSourceType.LOCAL_ADMIN)
    }
}
