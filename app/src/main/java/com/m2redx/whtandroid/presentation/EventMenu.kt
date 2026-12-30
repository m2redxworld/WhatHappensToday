package com.m2redx.whtandroid.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.presentation.eventform.ConfirmDialog
import java.time.LocalDate

/** What can be done with an event without opening it. */
class EventMenuActions(
    val onEdit: (EventItem) -> Unit = {},
    val onMove: (List<EventItem>, LocalDate) -> Unit = { _, _ -> },
    val onDelete: (EventItem) -> Unit = {},
    val onHabit: (EventItem) -> Unit = {},
)

/** @param content gets what opens the menu, or null for a meeting, which can only be changed in its own calendar. */
@Composable
internal fun EventMenuBox(
    item: EventItem,
    today: LocalDate,
    actions: EventMenuActions,
    modifier: Modifier = Modifier,
    content: @Composable (openMenu: (() -> Unit)?) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var isConfirmingDelete by remember { mutableStateOf(false) }
    val isRepeating = item.event.recurrence != null

    @Composable
    fun Entry(text: String, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(text) },
        onClick = {
            isOpen = false
            onClick()
        },
    )

    Box(modifier = modifier) {
        content(if (item.meeting == null) ({ isOpen = true }) else null)
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (!isRepeating && !item.isCompleted) {
                if (item.scheduledDate != today) {
                    Entry(stringResource(R.string.event_move_today)) { actions.onMove(listOf(item), today) }
                }
                val tomorrow = today.plusDays(1)
                if (item.scheduledDate != tomorrow) {
                    Entry(stringResource(R.string.event_move_tomorrow)) { actions.onMove(listOf(item), tomorrow) }
                }
            }
            if (isRepeating && item.event.type.isCompletable) {
                Entry(stringResource(R.string.habit_open)) { actions.onHabit(item) }
            }
            Entry(stringResource(R.string.action_edit)) { actions.onEdit(item) }
            // Can be taken back, so only what reaches further than this one day is worth a question.
            Entry(stringResource(R.string.action_delete)) {
                if (isRepeating) isConfirmingDelete = true else actions.onDelete(item)
            }
        }
    }
    if (isConfirmingDelete) {
        ConfirmDialog(
            title = stringResource(R.string.form_delete_title),
            text = stringResource(R.string.form_delete_body_repeating),
            confirm = stringResource(R.string.action_delete),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = {
                isConfirmingDelete = false
                actions.onDelete(item)
            },
            onDismiss = { isConfirmingDelete = false },
        )
    }
}
