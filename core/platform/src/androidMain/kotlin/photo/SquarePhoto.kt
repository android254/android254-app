package ke.kotlinke.android254.core.platform.photo

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import ke.kotlinke.android254.core.domain.result.DomainResult
import java.io.ByteArrayOutputStream
import java.io.IOException

// Faces are usually nearer the top of a tall picture.
private const val SPACE_ABOVE_DIVISOR = 3
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val THREE_QUARTER_TURN = 270f

internal fun squarePhoto(
    resolver: ContentResolver,
    uri: Uri,
): DomainResult<ByteArray> =
    try {
        resolver
            .decodeSmall(uri)
            ?.turned(resolver.orientationOf(uri))
            ?.toSquareJpeg()
            ?.let { DomainResult.Success(it) } ?: unreadablePhoto()
    } catch (_: IOException) {
        unreadablePhoto()
    } catch (_: SecurityException) {
        unreadablePhoto()
    }

private fun ContentResolver.decodeSmall(uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val sample = (minOf(bounds.outWidth, bounds.outHeight) / PHOTO_PIXELS).coerceAtLeast(1)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun ContentResolver.orientationOf(uri: Uri): Int =
    try {
        openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    }

private fun Bitmap.turned(orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> matrix.setRotate(QUARTER_TURN)
        ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setRotate(HALF_TURN)
        ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> matrix.setRotate(THREE_QUARTER_TURN)
    }
    if (orientation in MIRRORED) {
        matrix.postScale(-1f, 1f)
    }
    return when {
        matrix.isIdentity -> this
        else -> Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }
}

private val MIRRORED =
    setOf(
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
        ExifInterface.ORIENTATION_FLIP_VERTICAL,
        ExifInterface.ORIENTATION_TRANSPOSE,
        ExifInterface.ORIENTATION_TRANSVERSE,
    )

private fun Bitmap.toSquareJpeg(): ByteArray {
    val side = minOf(width, height)
    val left = (width - side) / 2
    val top = (height - side) / SPACE_ABOVE_DIVISOR
    val square = Bitmap.createBitmap(PHOTO_PIXELS, PHOTO_PIXELS, Bitmap.Config.ARGB_8888)
    Canvas(square).apply {
        drawColor(Color.WHITE)
        drawBitmap(
            this@toSquareJpeg,
            Rect(left, top, left + side, top + side),
            Rect(0, 0, PHOTO_PIXELS, PHOTO_PIXELS),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
    }
    return ByteArrayOutputStream().use { bytes ->
        square.compress(Bitmap.CompressFormat.JPEG, PHOTO_QUALITY_PERCENT, bytes)
        bytes.toByteArray()
    }
}
