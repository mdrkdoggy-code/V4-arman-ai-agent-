package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.StageTemplateEntity
import com.example.data.model.ContentStatus
import com.example.data.model.ProductionStageStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentProductionDao {
    @Query("SELECT * FROM content_items ORDER BY createdAtEpochMillis DESC")
    fun observeAllContentItems(): Flow<List<ContentItemEntity>>

    @Query("SELECT * FROM content_items ORDER BY createdAtEpochMillis DESC")
    suspend fun getAllContentItemsOnce(): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE projectId = :projectId ORDER BY createdAtEpochMillis DESC")
    fun observeContentForProject(projectId: String): Flow<List<ContentItemEntity>>

    @Query("SELECT * FROM content_items WHERE id = :contentId")
    fun observeContentById(contentId: String): Flow<ContentItemEntity?>

    @Query("SELECT * FROM content_items WHERE id = :contentId")
    suspend fun getContentById(contentId: String): ContentItemEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertContentItem(item: ContentItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllContentItems(items: List<ContentItemEntity>)

    @Update
    suspend fun updateContentItem(item: ContentItemEntity)

    @Query("UPDATE content_items SET currentStage = :currentStage, updatedAtEpochMillis = :updatedAt WHERE id = :contentId")
    suspend fun updateCurrentStageLabel(contentId: String, currentStage: String, updatedAt: Long)

    @Query("UPDATE content_items SET status = :status, updatedAtEpochMillis = :updatedAt WHERE id = :contentId")
    suspend fun updateContentStatus(contentId: String, status: ContentStatus, updatedAt: Long)

    @Query("DELETE FROM content_items WHERE id = :contentId")
    suspend fun deleteContentItem(contentId: String)

    @Query("DELETE FROM content_items")
    suspend fun deleteAllContentItems()

    // Production Stages
    @Query("SELECT * FROM production_stages ORDER BY sequenceOrder ASC")
    fun observeAllStages(): Flow<List<ProductionStageRecordEntity>>

    @Query("SELECT * FROM production_stages ORDER BY sequenceOrder ASC")
    suspend fun getAllStagesOnce(): List<ProductionStageRecordEntity>

    @Query("SELECT * FROM production_stages WHERE contentItemId = :contentId ORDER BY sequenceOrder ASC")
    fun observeStagesForContent(contentId: String): Flow<List<ProductionStageRecordEntity>>

    @Query("SELECT * FROM production_stages WHERE contentItemId = :contentId ORDER BY sequenceOrder ASC")
    suspend fun getStagesForContentOnce(contentId: String): List<ProductionStageRecordEntity>

    @Query("SELECT * FROM production_stages WHERE assignedMemberId = :memberId ORDER BY sequenceOrder ASC")
    fun observeStagesForMember(memberId: String): Flow<List<ProductionStageRecordEntity>>

    @Query("SELECT * FROM production_stages WHERE id = :stageId")
    suspend fun getStageById(stageId: String): ProductionStageRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStage(stage: ProductionStageRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllStages(stages: List<ProductionStageRecordEntity>)

    @Query("UPDATE production_stages SET status = :status, updatedAtEpochMillis = :updatedAt WHERE id = :stageId")
    suspend fun updateStageStatus(stageId: String, status: ProductionStageStatus, updatedAt: Long)

    @Query("DELETE FROM production_stages WHERE id = :stageId")
    suspend fun deleteStage(stageId: String)

    @Query("DELETE FROM production_stages")
    suspend fun deleteAllStages()

    // Custom Content Types
    @Query("SELECT * FROM custom_content_types ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC")
    fun observeAllContentTypes(): Flow<List<CustomContentTypeEntity>>

    @Query("SELECT * FROM custom_content_types ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC")
    suspend fun getAllContentTypesOnce(): List<CustomContentTypeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentType(type: CustomContentTypeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllContentTypes(types: List<CustomContentTypeEntity>)

    @Query("DELETE FROM custom_content_types")
    suspend fun deleteAllContentTypes()

    // Stage Templates
    @Query("SELECT * FROM stage_templates ORDER BY sortOrder ASC")
    fun observeStageTemplates(): Flow<List<StageTemplateEntity>>

    @Query("SELECT * FROM stage_templates ORDER BY sortOrder ASC")
    suspend fun getStageTemplatesOnce(): List<StageTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStageTemplate(template: StageTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllStageTemplates(templates: List<StageTemplateEntity>)

    @Query("DELETE FROM stage_templates")
    suspend fun deleteAllStageTemplates()
}
