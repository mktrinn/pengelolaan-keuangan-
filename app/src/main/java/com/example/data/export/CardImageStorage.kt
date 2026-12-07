package com.example.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class CardImageStorage(private val context: Context) {

    private val imagesDir: File
        get() = File(context.filesDir, "card_images").apply {
            if (!exists()) mkdirs()
        }

    private val bgDir: File
        get() = File(context.filesDir, "bg_images").apply {
            if (!exists()) mkdirs()
        }

    suspend fun saveCardPhoto(sourceUri: Uri): Pair<String, String> = withContext(Dispatchers.IO) {
        val fileName = "card_${UUID.randomUUID()}.jpg"
        val destFile = File(imagesDir, fileName)
        saveScaledBitmap(sourceUri, destFile, maxDim = 1080, quality = 85)
        destFile.absolutePath to fileName
    }

    suspend fun saveBackgroundPhoto(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val fileName = "bg_${UUID.randomUUID()}.jpg"
        val destFile = File(bgDir, fileName)
        saveScaledBitmap(sourceUri, destFile, maxDim = 1440, quality = 86)
        destFile.absolutePath
    }

    private fun saveScaledBitmap(sourceUri: Uri, destFile: File, maxDim: Int, quality: Int) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        }

        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: throw IllegalStateException("Gagal membaca gambar yang dipilih.")

        try {
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun deleteCardPhoto(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }
}
