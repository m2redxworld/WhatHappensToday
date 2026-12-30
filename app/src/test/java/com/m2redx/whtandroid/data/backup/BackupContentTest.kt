package com.m2redx.whtandroid.data.backup

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.m2redx.whtandroid.data.local.WaterEntity
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.repository.NewerBackupException
import com.m2redx.whtandroid.domain.repository.NotABackupException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupContentTest {

    /** Users have files like this one. Never change it: new versions have to keep reading it. */
    private val firstFormat = """
        {"app":"What Happens Today?","format":1,"content":{"createdAt":1798156800000,"tables":{
        "events":[{"id":"e1","title":"Spor","description":null,"type":"ROUTINE","startAt":1798218000000,"endAt":null,
        "isAllDay":false,"timezone":"Europe/Istanbul","recurrenceRule":"FREQ=DAILY","reminderMinutesBefore":15,
        "isCompleted":false,"createdAt":1,"updatedAt":2,"category":"WORKOUT"}],
        "completions":[{"eventId":"e1","scheduledEpochDay":20811}],
        "shoppingItems":[{"id":"i1","eventId":"e1","epochDay":20811,"name":"Süt","quantity":"2","isChecked":true,"createdAt":3}],
        "shoppingProducts":[{"key":"sut","name":"Süt","timesAdded":4,"lastAddedAt":5}],
        "exercises":[{"id":7,"eventId":"e1","epochDay":20811,"name":"Bench press","key":"bench press","kind":"STRENGTH"}],
        "sets":[{"id":9,"exerciseId":7,"reps":10,"weightGrams":100000,"seconds":null,"meters":null}],
        "foods":[{"id":3,"epochDay":20811,"meal":"BREAKFAST","name":"Simit","key":"simit","portion":null,"calories":280,"halfPortions":2}],
        "pets":[{"id":"p1","name":"Boncuk","kind":"CAT","createdAt":6}],
        "weights":[{"epochDay":20811,"kilograms":71.5}],
        "periods":[{"startDay":20800,"endDay":null}]},
        "settings":{"strings":{"theme":"DARK"}}}}
    """.trimIndent()

    @Test
    fun `the first format can still be read`() {
        val content = readBackup(zipped(firstFormat))

        val event = content.tables.events.single()
        assertEquals("Spor", event.title)
        assertEquals(EventType.ROUTINE, event.type)
        assertEquals(EventCategory.WORKOUT, event.category)
        assertNull(event.petId)
        assertEquals(100_000, content.tables.sets.single().weightGrams)
        assertEquals("Süt", content.tables.shoppingItems.single().name)
        assertEquals(mapOf("theme" to "DARK"), content.settings.strings)
        assertNull(content.ownPhoto)
        assertEquals(emptyList<WaterEntity>(), content.tables.water)
    }

    @Test
    fun `what is written is read back the same`() {
        val content = readBackup(zipped(firstFormat)).copy(ownPhoto = "AQID")
        val file = ByteArrayOutputStream().also(content::writeTo).toByteArray()

        assertEquals(content, readBackup(file.inputStream()))
    }

    @Test
    fun `other and damaged files are refused`() {
        val file = zipped(firstFormat).readBytes()
        val damaged = file.copyOf().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
        val files = listOf(
            "not a backup".byteInputStream(),
            ByteArray(0).inputStream(),
            zipped("{}"),
            zipped(firstFormat.replace("What Happens Today?", "Something else")),
            zipped(firstFormat.replace("ROUTINE", "PARTY")),
            zipped(firstFormat.replace("Europe/Istanbul", "Nowhere")),
            file.copyOf(file.size - 20).inputStream(),
            damaged.inputStream(),
        )

        files.forEach { assertThrows(NotABackupException::class.java) { readBackup(it) } }
    }

    @Test
    fun `a file of a later version is told apart, whatever is in it`() {
        val later = """{"app":"What Happens Today?","format":5,"content":[]}"""

        assertThrows(NewerBackupException::class.java) { readBackup(zipped(later)) }
    }

    @Test
    fun `failing to read is not taken for a damaged file`() {
        val error = IOException("Gone")
        val broken = object : InputStream() {
            override fun read(): Int = throw error
        }

        assertSame(error, assertThrows(IOException::class.java) { readBackup(broken) })
    }

    @Test
    fun `settings come back, and what belongs to the phone stays`() {
        val old = mutablePreferencesOf(
            booleanPreferencesKey("welcomed") to true,
            intPreferencesKey("body_height_cm") to 170,
            longPreferencesKey("body_birth_day") to 7_000L,
            stringPreferencesKey("theme") to "DARK",
            stringSetPreferencesKey("suggestions_accepted") to setOf("water"),
            stringPreferencesKey("profile_email") to "old@example.com",
        )
        val new = mutablePreferencesOf(
            stringPreferencesKey("theme") to "LIGHT",
            booleanPreferencesKey("cycle_is_on") to true,
            stringPreferencesKey("profile_email") to "new@example.com",
        )

        BackupSettings.from(old).writeTo(new)

        val expected = old.toMutablePreferences()
            .apply { set(stringPreferencesKey("profile_email"), "new@example.com") }
        assertEquals(expected.asMap(), new.asMap())
    }

    @Test
    fun `an account smuggled into a file is ignored`() {
        val preferences = mutablePreferencesOf()

        BackupSettings(strings = mapOf("profile_email" to "other@example.com")).writeTo(preferences)

        assertEquals(emptyMap<Any, Any>(), preferences.asMap())
    }

    private fun zipped(text: String): InputStream {
        val bytes = ByteArrayOutputStream()
        GZIPOutputStream(bytes).use { it.write(text.encodeToByteArray()) }
        return bytes.toByteArray().inputStream()
    }
}
