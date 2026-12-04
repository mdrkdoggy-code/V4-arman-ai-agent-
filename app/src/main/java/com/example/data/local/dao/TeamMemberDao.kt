package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.MemberStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TeamMemberDao {
    @Query("SELECT * FROM team_members ORDER BY createdAtEpochMillis DESC")
    fun observeAllMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT * FROM team_members ORDER BY createdAtEpochMillis DESC")
    suspend fun getAllMembersOnce(): List<TeamMemberEntity>

    @Query("SELECT * FROM team_members WHERE id = :memberId")
    fun observeMemberById(memberId: String): Flow<TeamMemberEntity?>

    @Query("SELECT * FROM team_members WHERE id = :memberId")
    suspend fun getMemberById(memberId: String): TeamMemberEntity?

    @Query("SELECT COUNT(*) FROM team_members WHERE status = :status")
    fun observeCountByStatus(status: MemberStatus = MemberStatus.ACTIVE): Flow<Int>

    @Query("SELECT * FROM team_members ORDER BY createdAtEpochMillis DESC LIMIT :limit")
    fun observeRecentMembers(limit: Int = 5): Flow<List<TeamMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMember(member: TeamMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(members: List<TeamMemberEntity>)

    @Update
    suspend fun updateMember(member: TeamMemberEntity)

    @Query("UPDATE team_members SET status = :status, updatedAtEpochMillis = :updatedAt WHERE id = :memberId")
    suspend fun updateMemberStatus(memberId: String, status: MemberStatus, updatedAt: Long)

    @Query("DELETE FROM team_members")
    suspend fun deleteAll()
}
