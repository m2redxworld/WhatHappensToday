package com.m2redx.whtandroid.data.backup

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.m2redx.whtandroid.data.local.EventCompletionEntity
import com.m2redx.whtandroid.data.local.EventEntity
import com.m2redx.whtandroid.data.local.FoodEntryEntity
import com.m2redx.whtandroid.data.local.MedicineEntity
import com.m2redx.whtandroid.data.local.PeriodEntity
import com.m2redx.whtandroid.data.local.PetEntity
import com.m2redx.whtandroid.data.local.ShoppingItemEntity
import com.m2redx.whtandroid.data.local.ShoppingProductEntity
import com.m2redx.whtandroid.data.local.WaterEntity
import com.m2redx.whtandroid.data.local.WeightEntity
import com.m2redx.whtandroid.data.local.WorkoutExerciseEntity
import com.m2redx.whtandroid.data.local.WorkoutSetEntity
import com.m2redx.whtandroid.data.local.WorkoutTemplateEntity
import com.m2redx.whtandroid.data.local.WorkoutTemplateExerciseEntity
import com.m2redx.whtandroid.domain.repository.NewerBackupException
import com.m2redx.whtandroid.domain.repository.NotABackupException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.DateTimeException
import java.time.ZoneId
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * What is in a backup file, as compressed JSON.
 *
 * Old files have to stay readable: anything added here or to an entity needs a default value. When an older app
 * would misread or lose something, [BackupHeader.CURRENT_FORMAT] goes up, and that app then refuses the file.
 */
@Serializable
data class BackupContent(
    val createdAt: Long,
    val tables: BackupTables,
    val settings: BackupSettings,
    /** A small JPEG in Base64. */
    val ownPhoto: String? = null,
)

@Serializable
data class BackupTables(
    val events: List<EventEntity>,
    val completions: List<EventCompletionEntity>,
    val shoppingItems: List<ShoppingItemEntity>,
    val shoppingProducts: List<ShoppingProductEntity>,
    val exercises: List<WorkoutExerciseEntity>,
    val sets: List<WorkoutSetEntity>,
    val foods: List<FoodEntryEntity>,
    val pets: List<PetEntity>,
    val weights: List<WeightEntity>,
    val periods: List<PeriodEntity>,
    /** Since format 2. */
    val water: List<WaterEntity> = emptyList(),
    /** Since format 4, like the ones below. */
    val medicines: List<MedicineEntity> = emptyList(),
    val templates: List<WorkoutTemplateEntity> = emptyList(),
    val templateExercises: List<WorkoutTemplateExerciseEntity> = emptyList(),
)

/** Saved choices by name, one map for each type they can have. */
@Serializable
data class BackupSettings(
    val booleans: Map<String, Boolean> = emptyMap(),
    val ints: Map<String, Int> = emptyMap(),
    val longs: Map<String, Long> = emptyMap(),
    val strings: Map<String, String> = emptyMap(),
    val stringSets: Map<String, Set<String>> = emptyMap(),
) {
    /** Leaves alone what belongs to this phone. */
    fun writeTo(preferences: MutablePreferences) {
        preferences.asMap().keys.filter { it.name !in StaysOnPhone }.forEach { preferences.remove(it) }
        fun <T> Map<String, T>.write(key: (String) -> Preferences.Key<T>) =
            filterKeys { it !in StaysOnPhone }.forEach { (name, value) -> preferences[key(name)] = value }
        booleans.write(::booleanPreferencesKey)
        ints.write(::intPreferencesKey)
        longs.write(::longPreferencesKey)
        strings.write(::stringPreferencesKey)
        stringSets.write(::stringSetPreferencesKey)
    }

    companion object {
        /** The Google account, calendars that only this phone knows, and names of files and moments on it. */
        val StaysOnPhone = setOf(
            "profile_email",
            "profile_name",
            "profile_first_name",
            "profile_photo",
            "profile_own_photo",
            "calendar_enabled",
            "calendar_ids",
            "last_reminder_check",
            "last_summary_day",
        )

        fun from(preferences: Preferences): BackupSettings {
            val values = preferences.asMap().mapKeys { it.key.name } - StaysOnPhone
            val sets = values.filterValues { it is Set<*> }
                .mapValues { (_, value) -> (value as Set<*>).map { it as String }.toSet() }
            return BackupSettings(
                booleans = values.only(),
                ints = values.only(),
                longs = values.only(),
                strings = values.only(),
                stringSets = sets,
            ).also {
                val saved = it.booleans.size + it.ints.size + it.longs.size + it.strings.size + sets.size
                check(saved == values.size) { "A setting of a type that backups do not know" }
            }
        }

        private inline fun <reified T> Map<String, Any>.only(): Map<String, T> =
            entries.mapNotNull { (name, value) -> (value as? T)?.let { name to it } }.toMap()
    }
}

/** Read on its own first, because the rest may look different in another format. */
@Serializable
private data class BackupHeader(val app: String, val format: Int) {
    companion object {
        const val APP = "What Happens Today?"
        const val CURRENT_FORMAT = 4
    }
}

@Serializable
private data class BackupFile(val app: String, val format: Int, val content: BackupContent)

private val BackupJson = Json { ignoreUnknownKeys = true }

/** Far more than years of planning take up. Keeps a file that is not a backup from filling the memory. */
private const val MAX_BYTES = 64 * 1024 * 1024

internal fun BackupContent.writeTo(output: OutputStream) {
    val text = BackupJson.encodeToString(BackupFile(BackupHeader.APP, BackupHeader.CURRENT_FORMAT, this))
    GZIPOutputStream(output).use { it.write(text.encodeToByteArray()) }
}

/** @throws IOException as described in [com.m2redx.whtandroid.domain.repository.BackupRepository.inspect]. */
internal fun readBackup(input: InputStream): BackupContent {
    // First the bytes as they are, so that a problem with reading is not taken for a damaged file.
    val compressed = input.readLimited()
    try {
        val text = GZIPInputStream(compressed.inputStream()).use { it.readLimited() }.decodeToString()
        val header = BackupJson.decodeFromString<BackupHeader>(text)
        if (header.app != BackupHeader.APP) throw NotABackupException()
        if (header.format > BackupHeader.CURRENT_FORMAT) throw NewerBackupException()
        val content = BackupJson.decodeFromString<BackupFile>(text).content
        content.tables.events.map { it.timezone }.distinct().forEach(ZoneId::of)
        return content
    } catch (e: NotABackupException) {
        throw e
    } catch (e: NewerBackupException) {
        throw e
    } catch (e: IOException) {
        throw NotABackupException(e)
    } catch (e: SerializationException) {
        throw NotABackupException(e)
    } catch (e: DateTimeException) {
        throw NotABackupException(e)
    }
}

private fun InputStream.readLimited(): ByteArray {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val count = read(buffer)
        if (count < 0) return bytes.toByteArray()
        if (bytes.size() + count > MAX_BYTES) throw NotABackupException()
        bytes.write(buffer, 0, count)
    }
}
