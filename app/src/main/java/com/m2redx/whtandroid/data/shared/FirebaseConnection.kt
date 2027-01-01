package com.m2redx.whtandroid.data.shared

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.m2redx.whtandroid.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

/** The server of the shared list. Nothing is sent, and nobody signed in, before one is made or joined. */
@Singleton
class FirebaseConnection internal constructor(private val context: Context, private val appName: String) {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context, APP_NAME)

    private val usesEmulator = BuildConfig.FIREBASE_EMULATOR.isNotEmpty()

    val isAvailable = usesEmulator || BuildConfig.FIREBASE_PROJECT_ID.isNotEmpty()

    private val app by lazy {
        val options = if (usesEmulator) {
            FirebaseOptions.Builder().setProjectId("demo-wht").setApplicationId("1:1:android:1").setApiKey("demo")
        } else {
            FirebaseOptions.Builder()
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setApplicationId(BuildConfig.FIREBASE_APPLICATION_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
        }
        FirebaseApp.initializeApp(context, options.build(), appName)
    }

    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance(app).apply { if (usesEmulator) useEmulator(BuildConfig.FIREBASE_EMULATOR, 9099) }
    }

    private var current: FirebaseFirestore? = null

    /** Keeps a copy on the phone, so the list is there without a connection. */
    val firestore: FirebaseFirestore
        @Synchronized get() = current ?: FirebaseFirestore.getInstance(app).also {
            if (usesEmulator) it.useEmulator(BuildConfig.FIREBASE_EMULATOR, 8080)
            current = it
        }

    /** Deletes the copy on the phone. */
    suspend fun clearCopy() {
        val closing = firestore
        synchronized(this) { current = null }
        closing.terminate().await()
        closing.clearPersistence().await()
    }

    private companion object {
        const val APP_NAME = "shared-list"
    }
}
