package com.m2redx.whtandroid.presentation.sharedlist

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.ListInvite
import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.domain.repository.NoConnectionException
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SharedListRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.shopping.InviteCode
import com.m2redx.whtandroid.domain.shopping.ProductSuggestions
import com.m2redx.whtandroid.domain.shopping.ShoppingEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SharedListProblem { WRONG_CODE, NO_CONNECTION, FAILED }

data class SharedListUiState(
    val list: SharedListState,
    /** What the user is called in the app, to start from. */
    val name: String = "",
    val suggestions: List<String> = emptyList(),
    val isWorking: Boolean = false,
    val problem: SharedListProblem? = null,
    val invite: ListInvite? = null,
)

@HiltViewModel
class SharedListViewModel @Inject constructor(
    private val sharedListRepository: SharedListRepository,
    shoppingRepository: ShoppingRepository,
    profileRepository: ProfileRepository,
) : ViewModel() {

    private data class Progress(
        val isWorking: Boolean = false,
        val problem: SharedListProblem? = null,
        val invite: ListInvite? = null,
    )

    private val progress = MutableStateFlow(Progress())

    /** Keeps products in the order they were added. */
    private val writes = Mutex()

    /** What is being typed. Compose state, because a text field must see its own changes at once. */
    var input by mutableStateOf("")
        private set

    /** Null while loading. */
    val uiState: StateFlow<SharedListUiState?> = combine(
        sharedListRepository.observe(),
        shoppingRepository.observeFrequentProducts(),
        profileRepository.profile,
        snapshotFlow { input },
        progress,
    ) { list, frequent, profile, input, progress ->
        SharedListUiState(
            list = list,
            name = profile?.name.orEmpty(),
            suggestions = if (list is SharedListState.Joined) {
                ProductSuggestions.suggest(ShoppingEntry.parseLast(input).name, frequent, onList = list.items.map { it.name })
            } else {
                emptyList()
            },
            isWorking = progress.isWorking,
            problem = progress.problem,
            invite = progress.invite,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun create(name: String) {
        if (name.isNotBlank()) work { sharedListRepository.create(name.trim()) }
    }

    fun join(code: String, name: String) {
        if (name.isBlank()) return
        work {
            val parsed = InviteCode.parse(code)
            if (parsed == null || !sharedListRepository.join(parsed, name.trim())) {
                progress.update { it.copy(problem = SharedListProblem.WRONG_CODE) }
            }
        }
    }

    fun invite() = work {
        val invite = sharedListRepository.createInvite()
        progress.update { it.copy(invite = invite) }
    }

    fun onInviteClosed() = progress.update { it.copy(invite = null) }

    fun removeMember(member: ListMember) = work { sharedListRepository.removeMember(member.id) }

    fun leave() = work { sharedListRepository.leave() }

    fun onProblemShown() = progress.update { it.copy(problem = null) }

    fun onInputChange(text: String) {
        input = text
    }

    /** Adds everything typed so far. */
    fun addInput() = add(ShoppingEntry.parseAll(input))

    /** Adds what is typed, with the unfinished last product replaced by [product]. */
    fun addSuggestion(product: String) {
        val quantity = ShoppingEntry.parseLast(input).quantity
        add(ShoppingEntry.parseFinished(input) + ShoppingEntry(product, quantity))
    }

    fun setChecked(item: ShoppingItem, isChecked: Boolean) = change { sharedListRepository.updateItem(item.copy(isChecked = isChecked)) }

    fun edit(item: ShoppingItem, name: String, quantity: String) {
        if (name.isBlank()) return
        change { sharedListRepository.updateItem(item.copy(name = name.toName(), quantity = quantity.trim().ifEmpty { null })) }
    }

    fun remove(item: ShoppingItem) = change { sharedListRepository.removeItems(listOf(item.id)) }

    fun removeChecked() {
        val items = (uiState.value?.list as? SharedListState.Joined)?.items.orEmpty()
        change { sharedListRepository.removeItems(items.filter { it.isChecked }.map { it.id }) }
    }

    private fun add(entries: List<ShoppingEntry>) {
        if (entries.isEmpty()) return
        input = ""
        change { entries.forEach { sharedListRepository.addItem(it.name.toName(), it.quantity) } }
    }

    private fun String.toName() = trim().replaceFirstChar { it.titlecase(TurkishLocale) }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch { writes.withLock { reportingProblems(block) } }
    }

    /** One at a time, because each needs the server. */
    private fun work(block: suspend () -> Unit) {
        if (progress.value.isWorking) return
        progress.update { it.copy(isWorking = true, problem = null) }
        viewModelScope.launch {
            reportingProblems(block)
            progress.update { it.copy(isWorking = false) }
        }
    }

    private suspend fun reportingProblems(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoConnectionException) {
            Log.w(TAG, "No connection", e)
            progress.update { it.copy(problem = SharedListProblem.NO_CONNECTION) }
        } catch (e: Exception) {
            Log.e(TAG, "Could not change the shared list", e)
            progress.update { it.copy(problem = SharedListProblem.FAILED) }
        }
    }

    private companion object {
        const val TAG = "SharedListViewModel"
    }
}
