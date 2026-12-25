package com.m2redx.whtandroid.presentation.shopping

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.shopping.ProductSuggestions
import com.m2redx.whtandroid.domain.shopping.ShoppingEntry
import com.m2redx.whtandroid.domain.shopping.productKey
import com.m2redx.whtandroid.presentation.navigation.ShoppingListRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ShoppingListUiState(
    val title: String,
    /** Null for a list without a day of its own. */
    val date: LocalDate?,
    val items: List<ShoppingItem>,
    /** Left open on the previous list and not on this one. */
    val leftovers: List<ShoppingItem> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val hasFailed: Boolean = false,
)

@HiltViewModel(assistedFactory = ShoppingListViewModel.Factory::class)
class ShoppingListViewModel @AssistedInject constructor(
    @Assisted route: ShoppingListRoute,
    eventRepository: EventRepository,
    private val shoppingRepository: ShoppingRepository,
) : ViewModel() {

    private val day = EventDay(route.eventId, route.epochDay?.let(LocalDate::ofEpochDay))
    private val hasFailed = MutableStateFlow(false)

    /** Keeps changes in order, and lets [finish] wait for them. */
    private val writes = Mutex()

    /** What is being typed. Compose state, because a text field must see its own changes at once. */
    var input by mutableStateOf("")
        private set

    private val lists = combine(
        shoppingRepository.observeItems(day),
        shoppingRepository.observeLeftovers(day),
        ::Pair,
    )

    /** Null while loading. */
    val uiState: StateFlow<ShoppingListUiState?> = combine(
        flow { emit(eventRepository.getEvent(route.eventId)) },
        lists,
        shoppingRepository.observeFrequentProducts(),
        snapshotFlow { input },
        hasFailed,
    ) { event, (items, leftovers), frequent, input, hasFailed ->
        val names = items.map { it.name }
        val keys = names.map(::productKey).toSet()
        val named = ProductSuggestions.namedIn(event?.title.orEmpty(), frequent)
        ShoppingListUiState(
            title = event?.title.orEmpty(),
            date = day.date ?: event?.firstDate,
            items = items,
            leftovers = leftovers.filter { productKey(it.name) !in keys },
            suggestions = ProductSuggestions.suggest(ShoppingEntry.parseLast(input).name, named + frequent, onList = names),
            hasFailed = hasFailed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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

    fun setChecked(item: ShoppingItem, isChecked: Boolean) =
        launchReportingFailure { shoppingRepository.updateItem(item.copy(isChecked = isChecked)) }

    fun edit(item: ShoppingItem, name: String, quantity: String) {
        if (name.isBlank()) return
        launchReportingFailure {
            shoppingRepository.updateItem(item.copy(name = name.toName(), quantity = quantity.trim().ifEmpty { null }))
        }
    }

    fun remove(item: ShoppingItem) = launchReportingFailure { shoppingRepository.removeItem(item.id) }

    fun takeLeftovers() {
        val ids = uiState.value?.leftovers.orEmpty().map { it.id }
        launchReportingFailure { shoppingRepository.moveItems(ids, day) }
    }

    /** Also adds what is still in the text field. Calls [onSaved] once all is stored, and not at all if something could not be. */
    fun finish(onSaved: () -> Unit) {
        addInput()
        viewModelScope.launch {
            writes.withLock {}
            if (!hasFailed.value) onSaved()
        }
    }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private fun add(entries: List<ShoppingEntry>) {
        if (entries.isEmpty()) return
        input = ""
        launchReportingFailure {
            entries.forEach { entry ->
                shoppingRepository.addItem(day, entry.name.toName(), entry.quantity)
            }
        }
    }

    private fun String.toName() = trim().replaceFirstChar { it.titlecase(TurkishLocale) }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                writes.withLock { block() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not change the shopping list", e)
                hasFailed.value = true
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(route: ShoppingListRoute): ShoppingListViewModel
    }

    private companion object {
        const val TAG = "ShoppingListViewModel"
    }
}
