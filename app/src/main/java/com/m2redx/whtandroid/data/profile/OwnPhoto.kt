package com.m2redx.whtandroid.data.profile

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * A small, square, upright JPEG of the picture the user picked. Nothing else of the original is kept, such as where
 * it was taken.
 *
 * @throws IOException if the picture cannot be read.
 */
internal fun ContentResolver.readSquarePhoto(uri: Uri, pixels: Int): ByteArray {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open(uri) { BitmapFactory.decodeStream(it, null, bounds) }
    val shortSide = minOf(bounds.outWidth, bounds.outHeight)
    if (shortSide <= 0) throw IOException("Not a picture that can be read")

    // Photos are far larger than needed, and may not even fit in memory.
    val options = BitmapFactory.Options().apply { inSampleSize = maxOf(1, shortSide / pixels) }
    val picture = open(uri) { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Not a picture that can be read")

    val side = minOf(picture.width, picture.height)
    val scale = minOf(1f, pixels.toFloat() / side)
    val upright = Matrix().apply {
        postScale(scale, scale)
        postRotate(open(uri) { rotation(it) }.toFloat())
    }
    val square = Bitmap.createBitmap(
        picture,
        (picture.width - side) / 2,
        (picture.height - side) / 2,
        side,
        side,
        upright,
        true,
    )
    return ByteArrayOutputStream().also { square.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
}

/** Cameras save the picture as the sensor saw it, and note how to turn it. */
private fun rotation(input: InputStream): Int = try {
    when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }
} catch (_: IOException) {
    // Not every kind of picture has such a note.
    0
}

private fun <T> ContentResolver.open(uri: Uri, read: (InputStream) -> T): T {
    val input = try {
        openInputStream(uri)
    } catch (e: SecurityException) {
        throw IOException("The picture may not be read any more", e)
    }
    return (input ?: throw IOException("The picture is gone")).use(read)
}
