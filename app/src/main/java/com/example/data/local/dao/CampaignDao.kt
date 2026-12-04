package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.CampaignProjectCrossRefEntity
import com.example.data.local.entity.ProjectOccasionVisibilityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CampaignDao {
    @Query("SELECT * FROM campaigns ORDER BY targetDateEpochMillis ASC")
    fun observeAllCampaigns(): Flow<List<CampaignEntity>>

    @Query("SELECT * FROM campaigns ORDER BY targetDateEpochMillis ASC")
    suspend fun getAllCampaignsOnce(): List<CampaignEntity>

    @Query("SELECT * FROM campaigns WHERE id = :campaignId")
    fun observeCampaignById(campaignId: String): Flow<CampaignEntity?>

    @Query("SELECT * FROM campaigns WHERE id = :campaignId")
    suspend fun getCampaignById(campaignId: String): CampaignEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCampaign(campaign: CampaignEntity)

    @Update
    suspend fun updateCampaign(campaign: CampaignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCampaigns(campaigns: List<CampaignEntity>)

    @Query("DELETE FROM campaigns WHERE id = :campaignId")
    suspend fun deleteCampaign(campaignId: String)

    @Query("DELETE FROM campaigns")
    suspend fun deleteAllCampaigns()

    @Query("SELECT * FROM campaign_projects")
    fun observeAllCampaignProjects(): Flow<List<CampaignProjectCrossRefEntity>>

    @Query("SELECT * FROM campaign_projects")
    suspend fun getAllCampaignProjectsOnce(): List<CampaignProjectCrossRefEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaignProjects(refs: List<CampaignProjectCrossRefEntity>)

    @Query("DELETE FROM campaign_projects WHERE campaignId = :campaignId")
    suspend fun clearProjectsForCampaign(campaignId: String)

    @Query("DELETE FROM campaign_projects")
    suspend fun deleteAllCampaignProjects()

    // Project-Specific Occasion Visibility & Association
    @Query("SELECT * FROM project_occasion_visibility")
    fun observeAllProjectOccasionLinks(): Flow<List<ProjectOccasionVisibilityEntity>>

    @Query("SELECT * FROM project_occasion_visibility")
    suspend fun getAllProjectOccasionLinksOnce(): List<ProjectOccasionVisibilityEntity>

    @Query("SELECT * FROM project_occasion_visibility WHERE projectId = :projectId")
    fun observeLinksForProject(projectId: String): Flow<List<ProjectOccasionVisibilityEntity>>

    @Query("SELECT * FROM project_occasion_visibility WHERE projectId = :projectId AND occasionId = :occasionId LIMIT 1")
    suspend fun getLink(projectId: String, occasionId: String): ProjectOccasionVisibilityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjectOccasionLink(link: ProjectOccasionVisibilityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllProjectOccasionLinks(links: List<ProjectOccasionVisibilityEntity>)

    @Query("DELETE FROM project_occasion_visibility")
    suspend fun deleteAllProjectOccasionLinks()
}
