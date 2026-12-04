package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.dao.CampaignDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.CampaignProjectCrossRefEntity
import com.example.data.local.entity.ProjectOccasionVisibilityEntity
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignWithDetails
import com.example.data.model.ContentItemWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class CampaignRepository(
    private val database: ArmanDatabase,
    private val campaignDao: CampaignDao,
    private val occasionDao: CalendarOccasionDao,
    private val projectDao: ProjectDao,
    private val contentRepository: ContentProductionRepository
) {
    fun observeAllProjectOccasionLinks(): Flow<List<ProjectOccasionVisibilityEntity>> =
        campaignDao.observeAllProjectOccasionLinks()

    fun observeLinksForProject(projectId: String): Flow<List<ProjectOccasionVisibilityEntity>> =
        campaignDao.observeLinksForProject(projectId)

    fun observeCampaignsWithDetails(): Flow<List<CampaignWithDetails>> {
        return combine(
            campaignDao.observeAllCampaigns(),
            campaignDao.observeAllCampaignProjects(),
            occasionDao.observeAllOccasions(),
            projectDao.observeAllProjects(),
            contentRepository.observeContentWithDetails()
        ) { campaigns, refs, occasions, projects, contentItems ->
            val occasionMap = occasions.associateBy { it.id }
            val projectMap = projects.associateBy { it.id }
            val refsByCampaign = refs.groupBy { it.campaignId }
            val contentByCampaign = contentItems.groupBy { it.item.campaignId }

            campaigns.map { campaign ->
                val linkedProjects = refsByCampaign[campaign.id].orEmpty()
                    .mapNotNull { projectMap[it.projectId] }
                val linkedContent: List<ContentItemWithDetails> = contentByCampaign[campaign.id].orEmpty()
                CampaignWithDetails(
                    campaign = campaign,
                    occasion = campaign.occasionId?.let(occasionMap::get),
                    projects = linkedProjects,
                    contentItems = linkedContent
                )
            }
        }
    }

    suspend fun createOrUpdateCampaign(
        editingId: String?,
        occasionId: String?,
        title: String,
        description: String,
        targetDateEpochMillis: Long,
        status: CampaignStatus,
        projectIds: List<String>,
        notes: String
    ): CampaignEntity {
        val now = System.currentTimeMillis()
        val existing = editingId?.let { campaignDao.getCampaignById(it) }
        val campaign = CampaignEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            occasionId = occasionId,
            title = title.trim(),
            description = description.trim(),
            targetDateEpochMillis = targetDateEpochMillis,
            targetDateJalali = JalaliDateUtil.formatJalali(targetDateEpochMillis, false),
            status = status,
            notes = notes.trim(),
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now
        )
        database.withTransaction {
            if (existing == null) {
                campaignDao.insertCampaign(campaign)
            } else {
                campaignDao.updateCampaign(campaign)
            }
            campaignDao.clearProjectsForCampaign(campaign.id)
            if (projectIds.isNotEmpty()) {
                campaignDao.upsertCampaignProjects(
                    projectIds.distinct().map { pid ->
                        CampaignProjectCrossRefEntity(campaignId = campaign.id, projectId = pid)
                    }
                )
            }
        }
        return campaign
    }

    suspend fun deleteCampaign(campaignId: String) {
        campaignDao.deleteCampaign(campaignId)
    }

    suspend fun setProjectOccasionSettings(
        projectId: String,
        occasionId: String,
        isAssociated: Boolean,
        isVisibleInProject: Boolean
    ) {
        val existing = campaignDao.getLink(projectId, occasionId)
        val link = ProjectOccasionVisibilityEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            projectId = projectId,
            occasionId = occasionId,
            isAssociated = isAssociated,
            isVisibleInProject = isVisibleInProject,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        campaignDao.upsertProjectOccasionLink(link)
    }
}
