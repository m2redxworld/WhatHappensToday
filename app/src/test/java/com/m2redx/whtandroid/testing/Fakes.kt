package com.m2redx.whtandroid.testing

import android.app.Activity
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.core.account.SignInResult
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.ListInvite
import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.ListProgress
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.domain.model.WorkoutSet
import com.m2redx.whtandroid.domain.model.WorkoutTemplate
import com.m2redx.whtandroid.domain.nameKey
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import com.m2redx.whtandroid.domain.reminder.MorningSummary
import com.m2redx.whtandroid.domain.reminder.ReminderNotifier
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.CycleSettings
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.FoodRepository
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import com.m2redx.whtandroid.domain.repository.PetRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.SharedListRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.repository.StepRepository
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import com.m2redx.whtandroid.domain.repository.Undo
import com.m2redx.whtandroid.domain.repository.WaterRepository
import com.m2redx.whtandroid.domain.repository.WeightRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import com.m2redx.whtandroid.domain.workout.RestAlarm
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSettingsRepository : SettingsRepository {
    override val theme = MutableStateFlow(ThemePreference.SYSTEM)
    override val reminders = MutableStateFlow(ReminderSettings())

    override suspend fun setTheme(theme: ThemePreference) {
        this.theme.value = theme
    }

    override suspend fun setReminders(settings: ReminderSettings) {
        reminders.value = settings
    }

    override val calendar = MutableStateFlow(CalendarSettings())

    override suspend fun setCalendar(settings: CalendarSettings) {
        calendar.value = settings
    }

    override val nutritionGoal = MutableStateFlow(NutritionGoal())

    override suspend fun setNutritionGoal(goal: NutritionGoal) {
        nutritionGoal.value = goal
    }

    override val restSeconds = MutableStateFlow(90)

    override suspend fun setRestSeconds(seconds: Int) {
        restSeconds.value = seconds
    }
}

/** Without the events that go with them; those are covered by the repository's own tests. */
class FakeMedicineRepository : MedicineRepository {
    val medicines = MutableStateFlow(emptyList<Medicine>())

    override fun observeMedicines() = medicines

    override suspend fun saveMedicine(
        id: String,
        name: String,
        halvesPerDose: Int,
        remainingHalves: Int?,
        times: Set<LocalTime>,
    ) = medicines.update { all ->
        all.filter { it.id != id } + Medicine(id, name, halvesPerDose, remainingHalves, times.sorted())
    }

    override suspend fun addStock(id: String, halves: Int) = medicines.update { all ->
        all.map { if (it.id == id) it.copy(remainingHalves = it.remainingHalves?.plus(halves)) else it }
    }

    override suspend fun removeMedicine(id: String) = medicines.update { all -> all.filter { it.id != id } }
}

class FakeRestAlarm : RestAlarm {
    var at: Instant? = null

    override fun set(at: Instant) {
        this.at = at
    }

    override fun cancel() {
        at = null
    }
}

class FakeProfileRepository : ProfileRepository {
    override val profile = MutableStateFlow<Profile?>(null)

    override suspend fun connect(account: GoogleAccount) {
        profile.value = Profile(account.name ?: account.email, account.firstName, account.email, photoPath = null)
    }

    override suspend fun disconnect() {
        profile.value = null
    }

    override suspend fun setOwnName(name: String?) {
        profile.value = name?.let { Profile(it, it.substringBefore(' '), email = null, photoPath = null) }
    }

    override suspend fun setOwnPhoto(uri: String?) {
        if (uri == "broken") throw IOException("Not a picture")
        profile.update { it?.copy(photoPath = uri, isOwnPhoto = uri != null) }
    }

    override val body = MutableStateFlow(BodyInfo())

    override suspend fun setBody(body: BodyInfo) {
        this.body.value = body
    }

    override val details = MutableStateFlow(PersonalDetails())

    override suspend fun setDetails(details: PersonalDetails) {
        this.details.value = details
    }

    override val isWelcomed = MutableStateFlow(false)

    override suspend fun setWelcomed() {
        isWelcomed.value = true
    }
}

class FakeDeviceCalendarRepository : DeviceCalendarRepository {
    val meetings = MutableStateFlow(emptyList<EventOccurrence>())

    override suspend fun getCalendars() = emptyList<DeviceCalendar>()

    override fun observeMeetings(from: LocalDate, to: LocalDate, displayZone: ZoneId, settings: CalendarSettings) =
        meetings.map { all -> all.filter { it.date in from..to } }
}

class FakeCurrentTime(now: ZonedDateTime) : CurrentTime {
    override val minutes = MutableStateFlow(now)
}

/** Handles one-off events only; recurring completions are covered by the repository's own tests. */
class FakeEventRepository : EventRepository {
    val events = MutableStateFlow(emptyList<Event>())
    private val calculator = OccurrenceCalculator()

    override fun observeOccurrences(
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
    ): Flow<List<EventOccurrence>> =
        events.map { all -> all.flatMap { calculator.occurrencesBetween(it, from, to, displayZone) } }

    override fun observeUndatedEvents() = events.map { all -> all.filter { it.startAt == null } }

    override fun observeChanges() = events.map { }

    val completedDays = MutableStateFlow(emptyMap<String, Set<LocalDate>>())

    override fun observeCompletedDays() = completedDays

    override suspend fun getEvent(id: String) = events.value.find { it.id == id }

    override suspend fun saveEvent(event: Event) = events.update { all -> all.filter { it.id != event.id } + event }

    override suspend fun deleteEvent(id: String): Undo {
        val deleted = events.value.filter { it.id == id }
        events.update { it - deleted.toSet() }
        return Undo { events.update { it + deleted } }
    }

    override suspend fun setCompleted(event: Event, scheduledDate: LocalDate?, isCompleted: Boolean) =
        events.update { all -> all.map { if (it.id == event.id) it.copy(isCompleted = isCompleted) else it } }
}

/** Adds without looking for duplicates; that is covered by the repository's own tests. */
class FakeShoppingRepository : ShoppingRepository {
    val lists = MutableStateFlow(emptyMap<EventDay, List<ShoppingItem>>())
    val leftovers = MutableStateFlow(emptyList<ShoppingItem>())
    val frequent = MutableStateFlow(emptyList<String>())

    override fun observeItems(day: EventDay) = lists.map { it[day].orEmpty() }

    override fun observeLeftovers(day: EventDay) = leftovers

    override fun observeProgress() = lists.map { all ->
        all.mapValues { (_, items) -> ListProgress(items.count { it.isChecked }, items.size) }
    }

    override fun observeFrequentProducts() = frequent

    override suspend fun addItem(day: EventDay, name: String, quantity: String?) = lists.update { all ->
        val items = all[day].orEmpty()
        all + (day to items + ShoppingItem("$name-${items.size}", name, quantity, isChecked = false))
    }

    override suspend fun updateItem(item: ShoppingItem) = lists.update { all ->
        all.mapValues { (_, items) -> items.map { if (it.id == item.id) item else it } }
    }

    override suspend fun removeItem(id: String) = lists.update { all ->
        all.mapValues { (_, items) -> items.filter { it.id != id } }
    }

    override suspend fun moveItems(ids: List<String>, day: EventDay) {
        val moved = leftovers.value.filter { it.id in ids }
        leftovers.update { it - moved.toSet() }
        lists.update { it + (day to it[day].orEmpty() + moved) }
    }
}

class FakeSharedListRepository : SharedListRepository {
    val state = MutableStateFlow<SharedListState>(SharedListState.None())
    var validCode = "ABCD2345"
    var error: Exception? = null

    override val isAvailable = true

    override fun observe() = state

    override suspend fun create(name: String) = online {
        state.value = SharedListState.Joined(emptyList(), listOf(ListMember("me", name, isMe = true, isOwner = true)))
    }

    override suspend fun join(code: String, name: String): Boolean {
        online {}
        if (code != validCode) return false
        create(name)
        return true
    }

    override suspend fun createInvite(): ListInvite {
        online {}
        return ListInvite(validCode, Instant.EPOCH)
    }

    override suspend fun removeMember(id: String) = online {
        joined { it.copy(members = it.members.filter { member -> member.id != id }) }
    }

    override suspend fun leave() = online { state.value = SharedListState.None() }

    override suspend fun forgetUser() = leave()

    override suspend fun addItem(name: String, quantity: String?) = joined {
        it.copy(items = it.items + ShoppingItem("${it.items.size}", name, quantity, isChecked = false))
    }

    override suspend fun updateItem(item: ShoppingItem) = joined {
        it.copy(items = it.items.map { old -> if (old.id == item.id) item else old })
    }

    override suspend fun removeItems(ids: List<String>) = joined { it.copy(items = it.items.filter { item -> item.id !in ids }) }

    private fun online(block: () -> Unit) {
        error?.let { throw it }
        block()
    }

    private fun joined(change: (SharedListState.Joined) -> SharedListState) =
        state.update { if (it is SharedListState.Joined) change(it) else it }
}

class FakeWorkoutRepository : WorkoutRepository {
    val workouts = MutableStateFlow(emptyMap<EventDay, List<Exercise>>())
    private var nextId = 1L

    override fun observeExercises(day: EventDay) = workouts.map { it[day].orEmpty() }

    override fun observeExerciseCounts() = workouts.map { all -> all.mapValues { (_, exercises) -> exercises.size } }

    override fun observeUsedExercises(kind: ExerciseKind) = workouts.map { all ->
        all.values.flatten().filter { it.kind == kind }.sortedByDescending { it.id }.map { it.name }
    }

    override suspend fun addExercise(day: EventDay, name: String, kind: ExerciseKind) = workouts.update { all ->
        all + (day to all[day].orEmpty() + Exercise(nextId++, name, kind, sets = emptyList(), previousSets = emptyList()))
    }

    override suspend fun removeExercise(id: Long) = workouts.update { all ->
        all.mapValues { (_, exercises) -> exercises.filter { it.id != id } }
    }

    override suspend fun setSetCount(exerciseId: Long, count: Int) = changeSets { exercise, sets ->
        if (exercise.id == exerciseId) {
            sets.take(count) + List(maxOf(0, count - sets.size)) { WorkoutSet(nextId++, SetValues.Strength(null, null)) }
        } else {
            sets
        }
    }

    override suspend fun addSet(exerciseId: Long, values: SetValues) = changeSets { exercise, sets ->
        if (exercise.id == exerciseId) sets + WorkoutSet(nextId++, values) else sets
    }

    override suspend fun updateSet(id: Long, values: SetValues) =
        changeSets { _, sets -> sets.map { if (it.id == id) it.copy(values = values) else it } }

    override suspend fun removeSet(id: Long) = changeSets { _, sets -> sets.filter { it.id != id } }

    val templates = MutableStateFlow(emptyList<Pair<WorkoutTemplate, List<Exercise>>>())

    override fun observeTemplates() = templates.map { all -> all.map { (template, _) -> template } }

    override suspend fun saveTemplate(name: String, exercises: List<Exercise>) = templates.update { all ->
        val template = WorkoutTemplate(nextId++, name, exercises.map { it.name })
        listOf(template to exercises) + all.filter { (other, _) -> other.name != name }
    }

    override suspend fun addFromTemplate(day: EventDay, templateId: Long) {
        templates.value.first { (template, _) -> template.id == templateId }.second.forEach { exercise ->
            addExercise(day, exercise.name, exercise.kind)
            setSetCount(workouts.value.getValue(day).last().id, exercise.sets.size)
        }
    }

    override suspend fun removeTemplate(id: Long) =
        templates.update { all -> all.filter { (template, _) -> template.id != id } }

    private fun changeSets(change: (Exercise, List<WorkoutSet>) -> List<WorkoutSet>) = workouts.update { all ->
        all.mapValues { (_, exercises) -> exercises.map { it.copy(sets = change(it, it.sets)) } }
    }
}

class FakeFoodRepository : FoodRepository {
    val entries = MutableStateFlow(emptyList<FoodEntry>())
    var fails = false
    private var nextId = 1L

    override fun observeEntries(from: LocalDate, to: LocalDate) = entries.map { all -> all.filter { it.date in from..to } }

    override fun observeUsedFoods() = entries.map { all -> all.reversed().map { it.food }.distinctBy { nameKey(it.name) } }

    override suspend fun addEntry(date: LocalDate, meal: Meal, food: Food, halfPortions: Int) = change {
        it + FoodEntry(nextId++, date, meal, food, halfPortions)
    }

    override suspend fun updateEntry(id: Long, calories: Int?, macros: Macros?, halfPortions: Int) = change { all ->
        all.map {
            if (it.id != id) return@map it
            it.copy(food = it.food.copy(calories = calories, macros = macros), halfPortions = halfPortions)
        }
    }

    override suspend fun removeEntry(id: Long) = change { all -> all.filter { it.id != id } }

    private fun change(block: (List<FoodEntry>) -> List<FoodEntry>) {
        check(!fails) { "Storage is broken" }
        entries.update(block)
    }
}

class FakeStepRepository : StepRepository {
    var access = StepsAccess.ALLOWED
    var steps = emptyMap<LocalDate, Long>()
    var fails = false

    override suspend fun getAccess() = access

    override suspend fun getSteps(from: LocalDate, to: LocalDate): Map<LocalDate, Long> {
        check(!fails && access == StepsAccess.ALLOWED) { "Cannot read steps" }
        return steps.filterKeys { it in from..to }
    }
}

class FakePetRepository(private val events: FakeEventRepository) : PetRepository {
    val pets = MutableStateFlow(emptyList<Pet>())

    override fun observePets() = pets

    override fun observeCares(petId: String) = events.events.map { all -> all.filter { it.petId == petId } }

    override suspend fun savePet(pet: Pet) = pets.update { all ->
        if (all.any { it.id == pet.id }) all.map { if (it.id == pet.id) pet else it } else all + pet
    }

    override suspend fun removePet(id: String) {
        pets.update { all -> all.filter { it.id != id } }
        events.events.update { all -> all.filter { it.petId != id } }
    }
}

class FakeWeightRepository : WeightRepository {
    val weights = MutableStateFlow(emptyList<WeightEntry>())
    var fails = false

    override fun observeWeights() = weights

    override suspend fun setWeight(date: LocalDate, kilograms: Double) {
        if (fails) throw IOException("No space left")
        weights.update { all -> (all.filter { it.date != date } + WeightEntry(date, kilograms)).sortedBy { it.date } }
    }

    override suspend fun removeWeight(date: LocalDate) = weights.update { all -> all.filter { it.date != date } }
}

class FakeWaterRepository : WaterRepository {
    val glasses = MutableStateFlow(emptyMap<LocalDate, Int>())

    override fun observeGlasses(from: LocalDate, to: LocalDate) = glasses.map { all -> all.filterKeys { it in from..to } }

    override suspend fun addGlasses(date: LocalDate, glasses: Int) =
        this.glasses.update { it + (date to maxOf(0, (it[date] ?: 0) + glasses)) }
}

class FakeSuggestionRepository : SuggestionRepository {
    override val rhythm = MutableStateFlow(DayRhythm())
    override val accepted = MutableStateFlow(emptySet<String>())
    override val dismissed = MutableStateFlow(emptySet<String>())

    override suspend fun setRhythm(rhythm: DayRhythm) {
        this.rhythm.value = rhythm
    }

    override suspend fun setWaterGoal(glasses: Int?) = rhythm.update { it.copy(waterGlasses = glasses) }

    override suspend fun accept(key: String) = accepted.update { it + key }

    override suspend fun dismiss(key: String) = dismissed.update { it + key }

    override suspend fun restoreDismissed() {
        dismissed.value = emptySet()
    }
}

class FakeReminderNotifier : ReminderNotifier {
    var examples = 0

    override fun show(occurrence: EventOccurrence, isAlarm: Boolean) = Unit

    override fun showSummary(summary: MorningSummary) = Unit

    override fun showExample() {
        examples++
    }
}

class FakeCycleRepository : CycleRepository {
    override val settings = MutableStateFlow(CycleSettings())
    val periods = MutableStateFlow(emptyList<Period>())

    override suspend fun setSettings(settings: CycleSettings) {
        this.settings.value = settings
    }

    override fun observePeriods(): Flow<List<Period>> = periods

    override suspend fun savePeriod(period: Period, replaced: Period?) =
        periods.update { all -> (all - setOfNotNull(replaced) + period).sortedByDescending { it.start } }

    override suspend fun removePeriod(period: Period) = periods.update { it - period }

    override suspend fun removeAll() {
        periods.value = emptyList()
    }
}

class FakeGoogleSignIn : GoogleSignIn {
    var result = CompletableDeferred<SignInResult>()
    var isForgotten = false
    override val isAvailable = true

    override suspend fun chooseAccount(activity: Activity) = result.await()

    override suspend fun forgetAccount() {
        isForgotten = true
    }
}
