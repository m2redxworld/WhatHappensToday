package com.m2redx.whtandroid.data.repository

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.m2redx.whtandroid.data.local.PeriodDao
import com.m2redx.whtandroid.data.local.PeriodEntity
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.CycleSettings
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class OfflineCycleRepository @Inject constructor(
    private val dao: PeriodDao,
    private val dataStore: DataStore<Preferences>,
) : CycleRepository {

    override val settings: Flow<CycleSettings> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            Log.e(TAG, "Could not read the cycle settings", error)
            emit(emptyPreferences())
        }
        .map { CycleSettings(isOn = it[IS_ON] ?: false, reminds = it[REMINDS] ?: true) }
        .distinctUntilChanged()

    override suspend fun setSettings(settings: CycleSettings) {
        dataStore.edit {
            it[IS_ON] = settings.isOn
            it[REMINDS] = settings.reminds
        }
    }

    override fun observePeriods(): Flow<List<Period>> = dao.observePeriods().map { rows ->
        rows.map { Period(LocalDate.ofEpochDay(it.startDay), it.endDay?.let(LocalDate::ofEpochDay)) }
    }

    override suspend fun savePeriod(period: Period, replaced: Period?) {
        val row = PeriodEntity(period.start.toEpochDay(), period.end?.toEpochDay())
        dao.replace((replaced ?: period).start.toEpochDay(), row)
    }

    override suspend fun removePeriod(period: Period) = dao.delete(period.start.toEpochDay())

    override suspend fun removeAll() = dao.deleteAll()

    private companion object {
        const val TAG = "CycleRepository"
        val IS_ON = booleanPreferencesKey("cycle_is_on")
        val REMINDS = booleanPreferencesKey("cycle_reminds")
    }
}
