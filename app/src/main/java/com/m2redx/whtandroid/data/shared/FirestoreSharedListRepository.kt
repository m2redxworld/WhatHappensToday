package com.m2redx.whtandroid.data.shared

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import com.m2redx.whtandroid.domain.model.ListInvite
import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.domain.repository.NoConnectionException
import com.m2redx.whtandroid.domain.repository.SharedListRepository
import com.m2redx.whtandroid.domain.shopping.InviteCode
import com.m2redx.whtandroid.domain.shopping.productKey
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import kotlin.random.asKotlinRandom
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Who may do what is decided by `firebase/firestore.rules`, not here.
 *
 * Changes to who is on the list are transactions, because those fail without a connection instead of happening some time later.
 */
class FirestoreSharedListRepository @Inject constructor(
    private val connection: FirebaseConnection,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) : SharedListRepository {

    private val random = SecureRandom().asKotlinRandom()

    override val isAvailable get() = connection.isAvailable

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(): Flow<SharedListState> = dataStore.data
        // The time is there for whoever joins the same list again.
        .map { it[LIST_ID] to it[JOINED] }
        .distinctUntilChanged()
        .flatMapLatest { (id) -> if (id == null || !isAvailable) flowOf(SharedListState.None()) else observeList(list(id)) }
        .distinctUntilChanged()

    private fun observeList(list: DocumentReference): Flow<SharedListState> {
        val myId = connection.auth.currentUser?.uid
        return combine(list.snapshots(), list.members.snapshots(), list.items.snapshots()) { info, members, items ->
            val owner = info.getString(OWNER)
            SharedListState.Joined(
                items = items.documents.sortedWith(compareBy({ it.isChecked }, { it.getLong(CREATED_AT) }, { it.id })).map { it.toItem() },
                members = members.documents.sortedBy { it.getLong(JOINED_AT) }
                    .map { ListMember(it.id, it.getString(NAME).orEmpty(), isMe = it.id == myId, isOwner = it.id == owner) },
            ) as SharedListState
        }.catch { error ->
            // The list is remembered all the same: should this be a mistake of the server, it comes back by itself.
            if ((error as? FirebaseFirestoreException)?.code != Code.PERMISSION_DENIED) throw error
            Log.w(TAG, "No longer on the list")
            emit(SharedListState.None(wasRemoved = true))
        }
    }

    override suspend fun create(name: String) = online {
        val myId = signIn()
        val list = connection.firestore.collection("lists").document()
        transaction {
            it.set(list, mapOf(OWNER to myId, CREATED_AT to clock.millis()))
            it.set(list.members.document(myId), member(name))
        }
        remember(list.id)
    }

    override suspend fun join(code: String, name: String): Boolean = online {
        val myId = signIn()
        val invite = invites.document(code)
        val listId = transaction { transaction ->
            val found = transaction.get(invite)
            val isValid = found.getTimestamp(EXPIRES_AT)?.toInstant()?.isAfter(clock.instant()) == true
            found.getString("listId")?.takeIf { isValid }?.also {
                transaction.set(list(it).members.document(myId), member(name) + (CODE to code))
            }.orEmpty()
        }
        if (listId.isNotEmpty()) remember(listId)
        listId.isNotEmpty()
    }

    override suspend fun createInvite(): ListInvite = online {
        val listId = checkNotNull(savedListId()) { "Not on a list" }
        val invite = ListInvite(InviteCode.create(random), clock.instant() + InviteDuration)
        val reference = invites.document(invite.code)
        transaction { it.set(reference, mapOf("listId" to listId, EXPIRES_AT to Timestamp(invite.expiresAt))) }
        invite
    }

    override suspend fun removeMember(id: String) = online {
        val list = list(checkNotNull(savedListId()) { "Not on a list" })
        val member = list.members.document(id)
        transaction { transaction ->
            // The code they came with, so that they cannot come back with it.
            val invite = transaction.get(member).getString(CODE)?.let { invites.document(it) }
            if (invite != null && transaction.get(invite).exists()) transaction.delete(invite)
            transaction.delete(member)
        }
        Unit
    }

    override suspend fun leave() = online {
        val listId = savedListId() ?: return@online
        val myId = connection.auth.currentUser?.uid
        if (myId != null) {
            try {
                leave(list(listId), myId)
            } catch (e: FirebaseFirestoreException) {
                // Someone else was faster.
                if (e.code != Code.PERMISSION_DENIED) throw e
                Log.w(TAG, "Not on the list any more", e)
            }
        }
        dataStore.edit {
            it.remove(LIST_ID)
            it.remove(JOINED)
        }
    }

    private suspend fun leave(list: DocumentReference, myId: String) {
        val others = list.members.get(Source.SERVER).await().documents.filter { it.id != myId }
        val isOwner = list.get(Source.SERVER).await().getString(OWNER) == myId
        if (others.isNotEmpty()) {
            transaction {
                if (isOwner) it.update(list, OWNER, others.minBy { other -> other.getLong(JOINED_AT) ?: 0 }.id)
                it.delete(list.members.document(myId))
            }
        } else {
            list.items.get(Source.SERVER).await().documents.chunked(MAX_WRITES).forEach { items ->
                transaction { items.forEach { item -> it.delete(item.reference) } }
            }
            transaction {
                it.delete(list.members.document(myId))
                it.delete(list)
            }
        }
    }

    override suspend fun forgetUser() {
        if (!isAvailable) return
        leave()
        val user = connection.auth.currentUser ?: return
        try {
            online { user.delete().await() }
        } catch (e: FirebaseAuthException) {
            // Only a number that belongs to nothing any more is left there.
            Log.w(TAG, "Could not delete the user", e)
            connection.auth.signOut()
        }
        connection.clearCopy()
    }

    override suspend fun addItem(name: String, quantity: String?) {
        val items = list(savedListId() ?: return).items
        // Those on the phone, which are as good as it gets without a connection.
        val existing = items.get(Source.CACHE).await().documents.find { productKey(it.getString(NAME).orEmpty()) == productKey(name) }
        val item = ShoppingItem(existing?.id.orEmpty(), name, quantity ?: existing?.getString(QUANTITY), isChecked = false)
        if (existing != null) {
            updateItem(item.copy(name = existing.getString(NAME).orEmpty()))
        } else {
            items.document().set(item.toFields() + (CREATED_AT to clock.millis())).logFailure()
        }
    }

    override suspend fun updateItem(item: ShoppingItem) {
        list(savedListId() ?: return).items.document(item.id).update(item.toFields()).logFailure()
    }

    override suspend fun removeItems(ids: List<String>) {
        val items = list(savedListId() ?: return).items
        ids.forEach { items.document(it).delete().logFailure() }
    }

    /** These wait for a connection as long as it takes, so nobody can wait for them. The list shows them at once. */
    private fun Task<Void>.logFailure() = addOnFailureListener { Log.e(TAG, "The list did not take a change", it) }.let {}

    private suspend fun signIn(): String {
        val auth = connection.auth
        return checkNotNull(auth.currentUser ?: auth.signInAnonymously().await().user).uid
    }

    private suspend fun savedListId() = dataStore.data.first()[LIST_ID]

    private suspend fun remember(listId: String) {
        dataStore.edit {
            it[LIST_ID] = listId
            it[JOINED] = clock.millis()
        }
    }

    private suspend fun <T> transaction(block: (Transaction) -> T): T = connection.firestore.runTransaction { block(it) }.await()

    private suspend fun <T> online(block: suspend () -> T): T = try {
        withTimeout(TIMEOUT_MILLIS) { block() }
    } catch (e: TimeoutCancellationException) {
        throw NoConnectionException(e)
    } catch (e: FirebaseNetworkException) {
        throw NoConnectionException(e)
    } catch (e: FirebaseFirestoreException) {
        throw if (e.code == Code.UNAVAILABLE) NoConnectionException(e) else e
    }

    // Unlike the ones that come with Firestore, these pass errors on. Those only end, as if there were nothing more to come.
    private fun DocumentReference.snapshots(): Flow<DocumentSnapshot> = callbackFlow {
        val registration = addSnapshotListener { snapshot, error -> sendOrClose(snapshot, error) }
        awaitClose { registration.remove() }
    }

    private fun Query.snapshots(): Flow<QuerySnapshot> = callbackFlow {
        val registration = addSnapshotListener { snapshot, error -> sendOrClose(snapshot, error) }
        awaitClose { registration.remove() }
    }

    private fun <T : Any> ProducerScope<T>.sendOrClose(value: T?, error: Throwable?) {
        if (value != null) trySend(value) else close(error)
    }

    private val invites get() = connection.firestore.collection("invites")

    private fun list(id: String) = connection.firestore.collection("lists").document(id)

    private val DocumentReference.members get() = collection("members")
    private val DocumentReference.items get() = collection("items")

    private fun member(name: String) = mapOf(NAME to name.trim().take(MAX_MEMBER_NAME), JOINED_AT to clock.millis())

    private fun ShoppingItem.toFields() =
        mapOf(NAME to name.take(MAX_NAME), QUANTITY to quantity?.take(MAX_QUANTITY), IS_CHECKED to isChecked)

    private fun DocumentSnapshot.toItem() = ShoppingItem(id, getString(NAME).orEmpty(), getString(QUANTITY), isChecked)

    private val DocumentSnapshot.isChecked get() = getBoolean(IS_CHECKED) == true

    private companion object {
        const val TAG = "SharedListRepository"
        const val TIMEOUT_MILLIS = 15_000L
        const val MAX_WRITES = 400
        const val MAX_MEMBER_NAME = 40
        const val MAX_NAME = 100
        const val MAX_QUANTITY = 40
        const val OWNER = "owner"
        const val NAME = "name"
        const val CODE = "code"
        const val QUANTITY = "quantity"
        const val IS_CHECKED = "isChecked"
        const val CREATED_AT = "createdAt"
        const val JOINED_AT = "joinedAt"
        const val EXPIRES_AT = "expiresAt"
        val InviteDuration: Duration = Duration.ofDays(1)
        val LIST_ID = stringPreferencesKey("shared_list_id")
        val JOINED = longPreferencesKey("shared_list_joined")
    }
}
