package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val theme: Flow<ThemePreference>

    /** @throws java.io.IOException if the choice could not be saved. */
    suspend fun setTheme(theme: ThemePreference)

    val reminders: Flow<ReminderSettings>

    /** @throws java.io.IOException if the choice could not be saved. */
    suspend fun setReminders(settings: ReminderSettings)

    val calendar: Flow<CalendarSettings>

    /** @throws java.io.IOException if the choice could not be saved. */
    suspend fun setCalendar(settings: CalendarSettings)

    val nutritionGoal: Flow<NutritionGoal>

    /** @throws java.io.IOException if the choice could not be saved. */
    suspend fun setNutritionGoal(goal: NutritionGoal)

    /** How long to rest between two sets. */
    val restSeconds: Flow<Int>

    /** @throws java.io.IOException if the choice could not be saved. */
    suspend fun setRestSeconds(seconds: Int)
}
