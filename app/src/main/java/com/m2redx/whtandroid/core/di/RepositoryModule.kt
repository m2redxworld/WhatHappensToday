package com.m2redx.whtandroid.core.di

import com.m2redx.whtandroid.data.calendar.AndroidCalendarRepository
import com.m2redx.whtandroid.data.repository.FileBackupRepository
import com.m2redx.whtandroid.data.repository.LocalDataEraser
import com.m2redx.whtandroid.data.repository.OfflineCycleRepository
import com.m2redx.whtandroid.data.repository.OfflineEventRepository
import com.m2redx.whtandroid.data.repository.OfflineFoodRepository
import com.m2redx.whtandroid.data.repository.OfflineMedicineRepository
import com.m2redx.whtandroid.data.repository.OfflinePetRepository
import com.m2redx.whtandroid.data.repository.OfflineSearchRepository
import com.m2redx.whtandroid.data.repository.OfflineShoppingRepository
import com.m2redx.whtandroid.data.repository.OfflineWaterRepository
import com.m2redx.whtandroid.data.repository.OfflineWeightRepository
import com.m2redx.whtandroid.data.repository.OfflineWorkoutRepository
import com.m2redx.whtandroid.data.settings.DataStoreSettingsRepository
import com.m2redx.whtandroid.data.shared.FirestoreSharedListRepository
import com.m2redx.whtandroid.data.speech.AndroidSpeechTranscriber
import com.m2redx.whtandroid.data.steps.HealthConnectStepRepository
import com.m2redx.whtandroid.data.suggestion.DataStoreSuggestionRepository
import com.m2redx.whtandroid.domain.repository.BackupRepository
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.DataEraser
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.FoodRepository
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import com.m2redx.whtandroid.domain.repository.PetRepository
import com.m2redx.whtandroid.domain.repository.SearchRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.SharedListRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.repository.StepRepository
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import com.m2redx.whtandroid.domain.repository.WaterRepository
import com.m2redx.whtandroid.domain.repository.WeightRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import com.m2redx.whtandroid.domain.speech.SpeechTranscriber
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {

    @Binds
    fun bindEventRepository(repository: OfflineEventRepository): EventRepository

    @Binds
    fun bindShoppingRepository(repository: OfflineShoppingRepository): ShoppingRepository

    @Binds
    fun bindSharedListRepository(repository: FirestoreSharedListRepository): SharedListRepository

    @Binds
    fun bindWorkoutRepository(repository: OfflineWorkoutRepository): WorkoutRepository

    @Binds
    fun bindFoodRepository(repository: OfflineFoodRepository): FoodRepository

    @Binds
    fun bindPetRepository(repository: OfflinePetRepository): PetRepository

    @Binds
    fun bindMedicineRepository(repository: OfflineMedicineRepository): MedicineRepository

    @Binds
    fun bindWeightRepository(repository: OfflineWeightRepository): WeightRepository

    @Binds
    fun bindSearchRepository(repository: OfflineSearchRepository): SearchRepository

    @Binds
    fun bindWaterRepository(repository: OfflineWaterRepository): WaterRepository

    @Binds
    fun bindSuggestionRepository(repository: DataStoreSuggestionRepository): SuggestionRepository

    @Binds
    fun bindBackupRepository(repository: FileBackupRepository): BackupRepository

    @Binds
    fun bindDataEraser(eraser: LocalDataEraser): DataEraser

    @Binds
    fun bindCycleRepository(repository: OfflineCycleRepository): CycleRepository

    @Binds
    fun bindStepRepository(repository: HealthConnectStepRepository): StepRepository

    @Binds
    fun bindSettingsRepository(repository: DataStoreSettingsRepository): SettingsRepository

    @Binds
    fun bindDeviceCalendarRepository(repository: AndroidCalendarRepository): DeviceCalendarRepository

    @Binds
    fun bindSpeechTranscriber(transcriber: AndroidSpeechTranscriber): SpeechTranscriber
}
