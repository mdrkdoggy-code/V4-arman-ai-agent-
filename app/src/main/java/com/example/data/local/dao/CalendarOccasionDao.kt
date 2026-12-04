package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.model.DataSourceType
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarOccasionDao {
    @Query("SELECT * FROM calendar_occasions ORDER BY jalaliYear ASC, jalaliMonth ASC, jalaliDay ASC")
    fun observeAllOccasions(): Flow<List<CalendarOccasionEntity>>

    @Query("SELECT * FROM calendar_occasions ORDER BY jalaliYear ASC, jalaliMonth ASC, jalaliDay ASC")
    suspend fun getAllOccasionsOnce(): List<CalendarOccasionEntity>

    @Query("SELECT * FROM calendar_occasions WHERE id = :id LIMIT 1")
    suspend fun getOccasionById(id: String): CalendarOccasionEntity?

    @Query("SELECT * FROM calendar_occasions WHERE externalKey = :externalKey LIMIT 1")
    suspend fun getByExternalKey(externalKey: String): CalendarOccasionEntity?

    @Query("SELECT COUNT(*) FROM calendar_occasions")
    fun observeOccasionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM calendar_occasions WHERE sourceType = :sourceType")
    fun observeCountBySource(sourceType: DataSourceType): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOccasion(occasion: CalendarOccasionEntity)

    @Update
    suspend fun updateOccasion(occasion: CalendarOccasionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(occasions: List<CalendarOccasionEntity>)

    @Query("UPDATE calendar_occasions SET isVisible = :isVisible, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateVisibility(id: String, isVisible: Boolean, updatedAt: Long)

    @Query("DELETE FROM calendar_occasions WHERE id = :id AND sourceType = :requiredSource")
    suspend fun deleteCustomOccasion(id: String, requiredSource: DataSourceType = DataSourceType.LOCAL_ADMIN)

    @Query("DELETE FROM calendar_occasions")
    suspend fun deleteAll()
}
