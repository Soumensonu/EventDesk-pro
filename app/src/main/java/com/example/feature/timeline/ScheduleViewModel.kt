package com.example.feature.timeline

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.events.CueStatus
import com.example.core.database.events.ScheduleRepository
import com.example.core.database.events.SubEventEntity
import com.example.core.database.events.TimelineCueEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScheduleDataState(
    val isReady: Boolean = false,
    val subEvents: List<SubEventEntity> = emptyList(),
    val cues: List<TimelineCueEntity> = emptyList()
) {
    fun subEventsForEvent(eventId: String): List<SubEventEntity> =
        subEvents
            .filter { it.parentEventId == eventId }
            .sortedWith(compareBy({ it.eventDate }, { it.sortOrder }, { it.startTime }))

    fun cuesForEvent(eventId: String): List<TimelineCueEntity> =
        cues
            .filter { it.eventId == eventId }
            .sortedWith(compareBy({ it.startTimeMinutes }, { it.sortOrder }))

    fun subEventById(subEventId: String?): SubEventEntity? =
        if (subEventId == null) null else subEvents.firstOrNull { it.id == subEventId }

    fun subEventSubtotal(eventId: String): Long =
        subEventsForEvent(eventId).sumOf { (it.packageAmount ?: 0.0).toLong() }

    fun delayedCuesCount(eventId: String? = null): Int =
        cues.count { (eventId == null || it.eventId == eventId) && it.status == CueStatus.DELAYED }
}

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ScheduleRepository(application.applicationContext)
    private val ready = MutableStateFlow(false)

    val state: StateFlow<ScheduleDataState> = combine(
        ready,
        repository.allSubEvents,
        repository.allCues
    ) { isReady, subs, cueList ->
        ScheduleDataState(
            isReady = isReady,
            subEvents = subs,
            cues = cueList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScheduleDataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            ready.value = true
        }
    }

    fun saveSubEvent(
        subEvent: SubEventEntity,
        actor: String,
        onDone: ((SubEventEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val saved = repository.saveSubEvent(subEvent, actor)
            onDone?.invoke(saved)
        }
    }

    fun deleteSubEvent(subEventId: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteSubEvent(subEventId, actor)
            onDone?.invoke()
        }
    }

    fun saveCue(
        cue: TimelineCueEntity,
        actor: String,
        onDone: ((TimelineCueEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val saved = repository.saveCue(cue, actor)
            onDone?.invoke(saved)
        }
    }

    fun updateCueStatus(cueId: String, status: String, actor: String) {
        viewModelScope.launch {
            repository.updateCueStatus(cueId, status, actor)
        }
    }

    fun deleteCue(cueId: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteCue(cueId, actor)
            onDone?.invoke()
        }
    }

    fun shiftCue(
        eventId: String,
        cueId: String,
        deltaMinutes: Int,
        actor: String,
        onDone: (Int) -> Unit
    ) {
        viewModelScope.launch {
            val shiftedFollowing = repository.shiftCueAndFollowing(eventId, cueId, deltaMinutes, actor)
            onDone(shiftedFollowing)
        }
    }
}
