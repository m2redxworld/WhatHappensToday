package com.m2redx.whtandroid.presentation.notice

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.repository.Undo
import dagger.hilt.android.lifecycle.HiltViewModel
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

    data class Deleted(val undo: Undo) : Notice

    data object Failed : Notice
}

/** Outlives the screens the notices come from, so that a deleted event can still be put back. */
@HiltViewModel
class NoticeViewModel @Inject constructor() : ViewModel() {

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    /** Replaces the one on screen. */
    fun show(notice: Notice) {
        _notice.value = notice
    }

    /** Does nothing when another one has taken its place. */
    fun dismiss(notice: Notice) = _notice.update { if (it === notice) null else it }

    fun undo(deleted: Notice.Deleted) {
        dismiss(deleted)
        viewModelScope.launch {
            try {
                deleted.undo()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NoticeViewModel", "Could not restore the event", e)
                show(Notice.Failed)
            }
        }
    }
}
