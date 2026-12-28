package com.m2redx.whtandroid.domain.repository

/** Takes the app back to how it was when it was installed. */
interface DataEraser {
    /**
     * Deletes everything the user has entered or chosen, on this phone only. Backup files are left alone.
     *
     * The settings go last, and with them the app returns to the welcome. If anything before that fails, this
     * throws and can simply be called again.
     */
    suspend fun eraseEverything()
}
