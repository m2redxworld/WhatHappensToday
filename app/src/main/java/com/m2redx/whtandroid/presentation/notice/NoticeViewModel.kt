package com.m2redx.whtandroid.presentation.notice

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.Undo
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the app briefly tells after a screen has closed. */
sealed interface Notice {

    /** @property canShow the event is on a day that is not on screen. */
    data class Saved(val event: Event, val isNew: Boolean, val canShow: Boolean) : Notice

    /** Something that can be taken back. */
    sealed interface Undoable : Notice {
        val undo: Undo
    }

    data class Deleted(override val undo: Undo) : Undoable

    /** @property events as they are now, all on the same day. */
    data class Moved(val events: List<Event>, override val undo: Undo) : Undoable

    data object Failed : Notice
}

/**
 * What was changed from a list, and what the app tells about it. Outlives the screens this comes from, so that it can still
 * be taken back.
 */
@HiltViewModel
class NoticeViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    /** Replaces the one on screen. */
    fun show(notice: Notice) {
        _notice.value = notice
    }

    /** Does nothing when another one has taken its place. */
    fun dismiss(notice: Notice) = _notice.update { if (it === notice) null else it }

    fun undo(notice: Notice.Undoable) {
        dismiss(notice)
        launchReportingFailure { notice.undo() }
    }

    /** @param events one-off events. */
    fun move(events: List<Event>, date: LocalDate) = launchReportingFailure {
        val moved = events.map { it.movedTo(date).copy(updatedAt = clock.millis()) }
        moved.forEach { eventRepository.saveEvent(it) }
        show(Notice.Moved(moved) { events.forEach { eventRepository.saveEvent(it) } })
    }

    fun delete(event: Event) = launchReportingFailure {
        show(Notice.Deleted(eventRepository.deleteEvent(event.id)))
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NoticeViewModel", "Could not change the plan", e)
                show(Notice.Failed)
            }
        }
    }
}
