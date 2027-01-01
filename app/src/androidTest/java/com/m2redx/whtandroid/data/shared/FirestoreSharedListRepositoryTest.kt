package com.m2redx.whtandroid.data.shared

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.BuildConfig
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.SharedListState.Joined
import com.m2redx.whtandroid.domain.model.SharedListState.None
import java.io.File
import java.time.Clock
import java.time.Duration
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * Two phones in one, against the real rules. Only runs with the Firebase emulator (`npm run emulators` in `firebase/`) and
 * `-PfirebaseEmulator=10.0.2.2`.
 */
class FirestoreSharedListRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private inner class Phone(clock: Clock = Clock.systemUTC()) {
        val connection = FirebaseConnection(context, "test-${UUID.randomUUID()}")
        val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }
        val repository = FirestoreSharedListRepository(connection, dataStore, clock)

        suspend fun waitFor(isReached: (SharedListState) -> Boolean): SharedListState =
            withTimeout(10_000) { repository.observe().first(isReached) }

        suspend fun waitForItems(vararg items: String) = waitFor { state ->
            state is Joined && state.items.map { (if (it.isChecked) "x " else "") + it.name } == items.toList()
        } as Joined
    }

    @Before
    fun setUp() = assumeTrue(BuildConfig.FIREBASE_EMULATOR.isNotEmpty())

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun twoPhonesKeepOneList() = runBlocking {
        val ayse = Phone()
        val can = Phone()
        assertEquals(None(), ayse.waitFor { true })
        ayse.repository.create("Ayşe")
        ayse.repository.addItem("Süt", "2 litre")

        assertFalse(can.repository.join("WRNG2345", "Can"))
        assertTrue(can.repository.join(ayse.repository.createInvite().code, "Can"))
        val seen = can.waitForItems("Süt")
        assertEquals("2 litre", seen.items.single().quantity)
        assertEquals(listOf("Ayşe", "Can"), seen.members.map { it.name })
        assertEquals(listOf(false, true), seen.members.map { it.isMe })
        assertFalse(seen.isOwner)

        can.repository.addItem("Ekmek", null)
        can.repository.updateItem(seen.items.single().copy(isChecked = true))
        val changed = ayse.waitForItems("Ekmek", "x Süt")

        // The same product is opened again.
        ayse.repository.addItem("süt", null)
        assertEquals(listOf("2 litre", null), can.waitForItems("Süt", "Ekmek").items.map { it.quantity })
        ayse.repository.removeItems(changed.items.map { it.id })
        can.waitForItems()
        Unit
    }

    @Test
    fun whoIsRemovedCannotComeBackWithTheSameCode() = runBlocking {
        val ayse = Phone()
        val can = Phone()
        ayse.repository.create("Ayşe")
        val code = ayse.repository.createInvite().code
        can.repository.join(code, "Can")
        can.waitForItems()

        val members = (ayse.waitFor { it is Joined && it.members.size == 2 } as Joined).members
        ayse.repository.removeMember(members.last().id)

        // What is on screen follows as well.
        val seen = Channel<SharedListState>(Channel.CONFLATED)
        val screen = scope.launch { can.repository.observe().collect { seen.send(it) } }
        withTimeout(10_000) {
            while (seen.receive() != None(wasRemoved = true)) Unit
            assertFalse(can.repository.join(code, "Can"))
            assertTrue(can.repository.join(ayse.repository.createInvite().code, "Can"))
            while (seen.receive() !is Joined) Unit
        }
        screen.cancel()
        Unit
    }

    @Test
    fun theListGoesOnWithoutItsOwner() = runBlocking {
        val ayse = Phone()
        val can = Phone()
        ayse.repository.create("Ayşe")
        ayse.repository.addItem("Süt", null)
        can.repository.join(ayse.repository.createInvite().code, "Can")
        ayse.repository.leave()

        assertEquals(None(), ayse.waitFor { true })
        val left = can.waitFor { it is Joined && it.members.size == 1 && it.isOwner && it.items.size == 1 } as Joined
        assertEquals("Can", left.members.single().name)

        // The last one takes it along, and is forgotten.
        can.repository.forgetUser()
        assertEquals(None(), can.waitFor { true })
        assertNull(can.connection.auth.currentUser)
        can.repository.forgetUser()
        // A new start works after that.
        can.repository.create("Can")
        can.waitForItems()
        Unit
    }

    @Test
    fun anOldCodeIsNotTaken() = runBlocking {
        val ayse = Phone()
        ayse.repository.create("Ayşe")
        val code = ayse.repository.createInvite().code
        val late = Phone(Clock.offset(Clock.systemUTC(), Duration.ofHours(25)))
        assertFalse(late.repository.join(code, "Can"))
    }
}
