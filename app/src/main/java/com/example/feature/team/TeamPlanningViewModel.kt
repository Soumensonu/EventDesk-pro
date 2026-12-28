package com.example.feature.team

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewMemberEntity
import com.example.core.database.team.CrewRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TeamPlanningViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CrewRepository(application.applicationContext)
    private val ready = MutableStateFlow(false)

    val state: StateFlow<TeamPlanningDataState> = combine(
        ready,
        repository.activeCrew,
        repository.allAssignments
    ) { isReady, crew, shifts ->
        TeamPlanningDataState(
            isReady = isReady,
            crewMembers = crew,
            assignments = shifts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TeamPlanningDataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            ready.value = true
        }
    }

    fun saveCrewMember(
        member: CrewMemberEntity,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.saveCrewMember(member, actor)
            onDone?.invoke()
        }
    }

    fun deleteCrewMember(
        crewId: String,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.deleteCrewMember(crewId, actor)
            onDone?.invoke()
        }
    }

    fun saveAssignment(
        assignment: CrewAssignmentEntity,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.saveAssignment(assignment, actor)
            onDone?.invoke()
        }
    }

    fun updateAssignmentStatus(
        assignmentId: String,
        status: String,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.updateAssignmentStatus(assignmentId, status, actor)
            onDone?.invoke()
        }
    }

    fun deleteAssignment(
        assignmentId: String,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.deleteAssignment(assignmentId, actor)
            onDone?.invoke()
        }
    }
}
