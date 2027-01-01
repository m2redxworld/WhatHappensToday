package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.data.profile.DataStoreProfileRepository
import com.m2redx.whtandroid.domain.repository.DataEraser
import com.m2redx.whtandroid.domain.repository.SharedListRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class LocalDataEraser @Inject constructor(
    private val database: WhtDatabase,
    private val dataStore: DataStore<Preferences>,
    private val googleSignIn: GoogleSignIn,
    private val sharedListRepository: SharedListRepository,
    @param:ApplicationContext private val context: Context,
) : DataEraser {

    // Leaving the screen must not leave half of it behind.
    override suspend fun eraseEverything() = withContext(NonCancellable + Dispatchers.IO) {
        // First, because it can fail without a connection. Then everything is still there to try again with.
        sharedListRepository.forgetUser()
        val hadAccount = DataStoreProfileRepository.EMAIL in dataStore.data.first()
        // Also shrinks the file, so that nothing deleted stays readable in it. Reminders follow the plans.
        database.clearAllTables()
        NotificationManagerCompat.from(context).cancelAll()
        DataStoreProfileRepository.photoDirectories(context).forEach {
            if (!it.deleteRecursively()) throw IOException("Could not delete the photos")
        }
        dataStore.edit { it.clear() }
        if (hadAccount) googleSignIn.forgetAccount()
    }
}
