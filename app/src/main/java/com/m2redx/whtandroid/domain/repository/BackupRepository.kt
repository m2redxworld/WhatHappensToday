package com.m2redx.whtandroid.domain.repository

import java.io.IOException
import java.time.Instant

/** Keeps everything the user has entered in one file of their own. Addresses of files are content URIs. */
interface BackupRepository {
    /** @throws IOException if the file cannot be written. */
    suspend fun save(uri: String)

    /**
     * Says what is in a backup without changing anything.
     *
     * @throws NotABackupException if the file is something else, or damaged.
     * @throws NewerBackupException if a later version of the app made it.
     * @throws IOException if the file cannot be read.
     */
    suspend fun inspect(uri: String): BackupSummary

    /** Replaces everything with the backup, or changes nothing and throws the same as [inspect]. */
    suspend fun restore(uri: String)
}

data class BackupSummary(
    val createdAt: Instant,
    val events: Int,
    val workoutSets: Int,
    val foods: Int,
    val weights: Int,
    val pets: Int,
    val periods: Int,
)

class NotABackupException(cause: Throwable? = null) : IOException("Not a backup, or a damaged one", cause)

class NewerBackupException : IOException("Made by a later version of the app")
