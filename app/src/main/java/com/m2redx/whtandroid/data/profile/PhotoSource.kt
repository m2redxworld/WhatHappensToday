package com.m2redx.whtandroid.data.profile

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

fun interface PhotoSource {
    /** @throws IOException if the photo could not be fetched. */
    suspend fun load(url: String): ByteArray
}

class HttpPhotoSource @Inject constructor() : PhotoSource {

    override suspend fun load(url: String): ByteArray = runInterruptible(Dispatchers.IO) {
        val connection = URL(url).openConnection() as? HttpURLConnection ?: throw IOException("Not a web address")
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Photo request answered ${connection.responseCode}")
            }
            connection.inputStream.use { input ->
                val bytes = input.readUpTo(MAX_BYTES + 1)
                if (bytes.size > MAX_BYTES) throw IOException("Photo is too large")
                bytes
            }
        } finally {
            connection.disconnect()
        }
    }

    /** InputStream.readNBytes needs Android 13. */
    private fun InputStream.readUpTo(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (output.size() < limit) {
            val count = read(buffer, 0, minOf(buffer.size, limit - output.size()))
            if (count < 0) break
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000
        const val MAX_BYTES = 2 * 1024 * 1024
    }
}
