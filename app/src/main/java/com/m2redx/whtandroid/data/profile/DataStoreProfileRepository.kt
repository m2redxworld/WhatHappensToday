package com.m2redx.whtandroid.data.profile

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.BloodType
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.HealthInfo
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.WeightAim
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.WeightRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DataStoreProfileRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @param:ApplicationContext private val context: Context,
    private val photoSource: PhotoSource,
    private val weightRepository: WeightRepository,
    private val clock: Clock,
) : ProfileRepository {

    private val photoDirectory get() = accountPhotoDirectory(context)
    private val ownPhotoDirectory get() = ownPhotoDirectory(context)

    private val saved: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            Log.e(TAG, "Could not read the profile", error)
            emit(emptyPreferences())
        }

    override val profile: Flow<Profile?> = saved
        .map { preferences ->
            val email = preferences[EMAIL]
            val ownName = preferences[OWN_NAME]
            val ownPhoto = preferences[OWN_PHOTO]?.let { File(ownPhotoDirectory, it).path }
            if (email == null && ownName == null && ownPhoto == null) return@map null
            Profile(
                name = ownName ?: preferences[NAME] ?: email,
                firstName = ownName?.substringBefore(' ') ?: preferences[FIRST_NAME],
                email = email,
                photoPath = ownPhoto ?: preferences[PHOTO]?.let { File(photoDirectory, it).path },
                isOwnPhoto = ownPhoto != null,
            )
        }
        .distinctUntilChanged()

    override suspend fun connect(account: GoogleAccount) {
        disconnect()
        dataStore.edit {
            it[EMAIL] = account.email
            account.name?.ifBlank { null }?.let { name -> it[NAME] = name }
            account.firstName?.ifBlank { null }?.let { name -> it[FIRST_NAME] = name }
        }
        if (account.photoUrl != null) savePhoto(account.email, account.photoUrl)
    }

    private suspend fun savePhoto(email: String, url: String) {
        try {
            val bytes = photoSource.load(url.replace(PHOTO_SIZE, "=s$PHOTO_PIXELS-c"))
            // A new name each time, so that a new photo is noticed.
            val file = File(photoDirectory, UUID.randomUUID().toString())
            withContext(Dispatchers.IO) {
                photoDirectory.mkdirs()
                file.writeBytes(bytes)
            }
            dataStore.edit {
                // The user may have disconnected meanwhile.
                if (it[EMAIL] == email) it[PHOTO] = file.name else file.delete()
            }
        } catch (e: IOException) {
            Log.w(TAG, "Continuing without a profile photo", e)
        }
    }

    override suspend fun disconnect() {
        dataStore.edit { preferences -> listOf(EMAIL, NAME, FIRST_NAME, PHOTO).forEach { preferences.remove(it) } }
        withContext(Dispatchers.IO) {
            if (!photoDirectory.deleteRecursively()) throw IOException("Could not delete the profile photo")
        }
    }

    override suspend fun setOwnName(name: String?) {
        dataStore.edit { if (name == null) it.remove(OWN_NAME) else it[OWN_NAME] = name }
    }

    override suspend fun setOwnPhoto(uri: String?) = withContext(Dispatchers.IO) {
        val file = uri?.let {
            val bytes = context.contentResolver.readSquarePhoto(it.toUri(), PHOTO_PIXELS)
            ownPhotoDirectory.mkdirs()
            // A new name each time, so that a new photo is noticed.
            File(ownPhotoDirectory, UUID.randomUUID().toString()).apply { writeBytes(bytes) }
        }
        dataStore.edit { if (file == null) it.remove(OWN_PHOTO) else it[OWN_PHOTO] = file.name }
        ownPhotoDirectory.listFiles().orEmpty().filter { it != file }.forEach { old ->
            if (!old.delete()) throw IOException("Could not delete the previous photo")
        }
    }

    override val body: Flow<BodyInfo> =
        combine(saved, weightRepository.observeWeights()) { preferences, weights ->
            BodyInfo(
                gender = preferences[GENDER]?.let { name -> Gender.entries.find { it.name == name } },
                birthDate = preferences[BIRTH_DAY]?.let(LocalDate::ofEpochDay),
                heightCm = preferences[HEIGHT],
                weightKg = weights.lastOrNull()?.kilograms,
            )
        }.distinctUntilChanged()

    override suspend fun setBody(body: BodyInfo) {
        dataStore.edit {
            it.setOrRemove(GENDER, body.gender?.name)
            it.setOrRemove(BIRTH_DAY, body.birthDate?.toEpochDay())
            it.setOrRemove(HEIGHT, body.heightCm)
        }
        val latest = weightRepository.observeWeights().first().lastOrNull()?.kilograms
        if (body.weightKg != null && body.weightKg != latest) {
            val today = clock.instant().atZone(ZoneId.systemDefault()).toLocalDate()
            weightRepository.setWeight(today, body.weightKg)
        }
    }

    override val details: Flow<PersonalDetails> = saved
        .map { preferences ->
            PersonalDetails(
                goal = BodyGoal(
                    activity = preferences[ACTIVITY].toEnum<Activity>(),
                    aim = preferences[AIM].toEnum<WeightAim>(),
                    targetWeightKg = preferences[TARGET_GRAMS]?.let { it / 1_000.0 },
                ),
                eating = EatingHabits(
                    diet = preferences[DIET].toEnum<Diet>(),
                    allergens = preferences[ALLERGENS].orEmpty().mapNotNull { it.toEnum<Allergen>() }.toSet(),
                    avoided = preferences[AVOIDED]?.lines().orEmpty(),
                ),
                health = HealthInfo(
                    bloodType = preferences[BLOOD_TYPE].toEnum<BloodType>(),
                    conditions = preferences[CONDITIONS],
                    allergies = preferences[ALLERGIES],
                    contactName = preferences[CONTACT_NAME],
                    contactPhone = preferences[CONTACT_PHONE],
                ),
            )
        }
        .distinctUntilChanged()

    override suspend fun setDetails(details: PersonalDetails) {
        dataStore.edit {
            it.setOrRemove(ACTIVITY, details.goal.activity?.name)
            it.setOrRemove(AIM, details.goal.aim?.name)
            it.setOrRemove(TARGET_GRAMS, details.goal.targetWeightKg?.let { kg -> (kg * 1_000).roundToInt() })
            it.setOrRemove(DIET, details.eating.diet?.name)
            it.setOrRemove(ALLERGENS, details.eating.allergens.map { allergen -> allergen.name }.toSet().ifEmpty { null })
            it.setOrRemove(AVOIDED, details.eating.avoided.ifEmpty { null }?.joinToString("\n"))
            it.setOrRemove(BLOOD_TYPE, details.health.bloodType?.name)
            it.setOrRemove(CONDITIONS, details.health.conditions)
            it.setOrRemove(ALLERGIES, details.health.allergies)
            it.setOrRemove(CONTACT_NAME, details.health.contactName)
            it.setOrRemove(CONTACT_PHONE, details.health.contactPhone)
        }
    }

    /** Null also for a name that only a newer version knows. */
    private inline fun <reified T : Enum<T>> String?.toEnum(): T? = enumValues<T>().find { it.name == this }

    private fun <T : Any> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    override val isWelcomed: Flow<Boolean> = saved.map { it[WELCOMED] == true }.distinctUntilChanged()

    override suspend fun setWelcomed() {
        dataStore.edit { it[WELCOMED] = true }
    }

    companion object {
        /** Backups include the photo that the user picked. */
        internal val OWN_PHOTO = stringPreferencesKey("profile_own_photo")

        internal fun ownPhotoDirectory(context: Context) = File(context.filesDir, "own-photo")

        private fun accountPhotoDirectory(context: Context) = File(context.filesDir, "profile")

        /** Every place with photos of the user. */
        internal fun photoDirectories(context: Context) = listOf(ownPhotoDirectory(context), accountPhotoDirectory(context))

        private const val TAG = "ProfileRepository"

        /** Enough for the largest place it is shown in, on the sharpest screens. */
        private const val PHOTO_PIXELS = 256

        /** Google's photo addresses end in the size, 96 pixels unless changed. */
        private val PHOTO_SIZE = Regex("=s\\d+-c$")
        internal val EMAIL = stringPreferencesKey("profile_email")
        private val NAME = stringPreferencesKey("profile_name")
        private val FIRST_NAME = stringPreferencesKey("profile_first_name")
        private val PHOTO = stringPreferencesKey("profile_photo")
        private val OWN_NAME = stringPreferencesKey("profile_own_name")
        private val GENDER = stringPreferencesKey("body_gender")
        private val BIRTH_DAY = longPreferencesKey("body_birth_day")
        private val HEIGHT = intPreferencesKey("body_height_cm")
        private val ACTIVITY = stringPreferencesKey("body_activity")
        private val AIM = stringPreferencesKey("body_aim")
        private val TARGET_GRAMS = intPreferencesKey("body_target_grams")
        private val DIET = stringPreferencesKey("eating_diet")
        private val ALLERGENS = stringSetPreferencesKey("eating_allergens")
        private val AVOIDED = stringPreferencesKey("eating_avoided")
        private val BLOOD_TYPE = stringPreferencesKey("health_blood_type")
        private val CONDITIONS = stringPreferencesKey("health_conditions")
        private val ALLERGIES = stringPreferencesKey("health_allergies")
        private val CONTACT_NAME = stringPreferencesKey("health_contact_name")
        private val CONTACT_PHONE = stringPreferencesKey("health_contact_phone")
        private val WELCOMED = booleanPreferencesKey("welcomed")
    }
}
