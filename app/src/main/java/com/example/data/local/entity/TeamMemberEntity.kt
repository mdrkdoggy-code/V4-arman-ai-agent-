package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.MemberStatus

@Entity(
    tableName = "team_members",
    indices = [
        Index(value = ["status"]),
        Index(value = ["fullName"])
    ]
)
data class TeamMemberEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val avatarUri: String? = null,
    val email: String = "",
    val phone: String = "",
    val contactInfo: String = "",
    val internalNotes: String = "",
    val status: MemberStatus = MemberStatus.ACTIVE,
    val createdAtEpochMillis: Long,
    val createdAtJalali: String,
    val updatedAtEpochMillis: Long
)
