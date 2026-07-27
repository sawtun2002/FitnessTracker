package com.example.fitnesstracker.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import java.io.File
import java.io.FileOutputStream

object ImageUtil {

    private const val MAX_AVATAR_DIMENSION_PX = 512

    /** Downsamples the picked image and writes it into app-private storage, overwriting any previous photo for this user. */
    fun savePickedImage(context: Context, userId: String, source: Uri): String? {
        val bitmap = decodeDownsampled(context, source) ?: return null
        val file = File(context.filesDir, "profile_photo_$userId.jpg")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
        return file.absolutePath
    }

    fun loadCircularAvatar(imageView: ImageView, photoPath: String?, @DrawableRes fallback: Int) {
        val bitmap = photoPath?.let { BitmapFactory.decodeFile(it) }
        if (bitmap != null) {
            // Crop to a square first - RoundedBitmapDrawable's circle is inscribed in the
            // bitmap's bounds, so a non-square source would render as an oval, not a circle.
            val side = minOf(bitmap.width, bitmap.height)
            val square = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
            imageView.setImageDrawable(RoundedBitmapDrawableFactory.create(imageView.resources, square).apply { isCircular = true })
        } else {
            imageView.setImageResource(fallback)
        }
    }

    private fun decodeDownsampled(context: Context, source: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= MAX_AVATAR_DIMENSION_PX &&
            bounds.outHeight / (sampleSize * 2) >= MAX_AVATAR_DIMENSION_PX
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
