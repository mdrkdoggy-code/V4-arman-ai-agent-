package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.MemberStatus
import com.example.data.model.MemberWithAssignments
import com.example.data.repository.TeamRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MembersUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val statusFilter: MemberStatus? = null,
    val allMembersCount: Int = 0,
    val filteredMembers: List<MemberWithAssignments> = emptyList()
)

class MembersViewModel(
    private val teamRepository: TeamRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow<MemberStatus?>(null)

    private val _messageEvent = MutableStateFlow<MemberMessage?>(null)
    val messageEvent: StateFlow<MemberMessage?> = _messageEvent.asStateFlow()

    val uiState: StateFlow<MembersUiState> = combine(
        teamRepository.observeMembersWithAssignments(),
        searchQuery,
        statusFilter
    ) { members, query, filter ->
        val trimmed = query.trim().lowercase()
        val filtered = members.filter { item ->
            val matchesStatus = filter == null || item.member.status == filter
            val matchesQuery = trimmed.isEmpty() ||
                item.member.fullName.lowercase().contains(trimmed) ||
                item.member.email.lowercase().contains(trimmed) ||
                item.member.phone.lowercase().contains(trimmed) ||
                item.member.contactInfo.lowercase().contains(trimmed) ||
                item.assignments.any { it.assignment.role.lowercase().contains(trimmed) }
            matchesStatus && matchesQuery
        }
        MembersUiState(
            isLoading = false,
            searchQuery = query,
            statusFilter = filter,
            allMembersCount = members.size,
            filteredMembers = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MembersUiState(isLoading = true)
    )

    fun observeMemberDetail(memberId: String): Flow<MemberWithAssignments?> =
        teamRepository.observeMemberDetail(memberId)

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterChanged(filter: MemberStatus?) {
        statusFilter.value = filter
    }

    fun saveMember(
        editingMemberId: String?,
        fullName: String,
        avatarUri: String?,
        email: String,
        phone: String,
        contactInfo: String,
        internalNotes: String
    ) {
        viewModelScope.launch {
            if (editingMemberId == null) {
                teamRepository.createMember(
                    fullName = fullName,
                    avatarUri = avatarUri,
                    email = email,
                    phone = phone,
                    contactInfo = contactInfo,
                    internalNotes = internalNotes
                )
            } else {
                teamRepository.updateMember(
                    memberId = editingMemberId,
                    fullName = fullName,
                    avatarUri = avatarUri,
                    email = email,
                    phone = phone,
                    contactInfo = contactInfo,
                    internalNotes = internalNotes
                )
            }
            _messageEvent.value = MemberMessage.SAVED
        }
    }

    fun changeMemberStatus(memberId: String, status: MemberStatus) {
        viewModelScope.launch {
            teamRepository.setMemberStatus(memberId, status)
            _messageEvent.value = MemberMessage.STATUS_UPDATED
        }
    }

    fun consumeMessage() {
        _messageEvent.value = null
    }

    class Factory(private val teamRepository: TeamRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MembersViewModel(teamRepository) as T
        }
    }
}

enum class MemberMessage {
    SAVED,
    STATUS_UPDATED
}
