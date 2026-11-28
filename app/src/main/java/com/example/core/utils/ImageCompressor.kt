package com.example.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class CompressedImagePayload(
    val base64: String,
    val mimeType: String = "image/jpeg"
)

object ImageCompressor {
    private const val MAX_DIMENSION = 1280
    private const val JPEG_QUALITY = 80

    suspend fun compressUriToBase64(context: Context, uri: Uri): CompressedImagePayload =
        withContext(Dispatchers.IO) {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Gagal membuka gambar dari perangkat.")
            val originalBitmap = inputStream.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalArgumentException("Format gambar tidak dapat dibaca.")

            val resized = resizeBitmapIfNeeded(originalBitmap, MAX_DIMENSION)
            val outputStream = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
            if (resized !== originalBitmap) {
                resized.recycle()
            }
            originalBitmap.recycle()

            val base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
            CompressedImagePayload(base64 = base64, mimeType = "image/jpeg")
        }

    private fun resizeBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = max(width, height)
        if (largest <= maxDim) return bitmap
        val scale = maxDim.toFloat() / largest.toFloat()
        val newWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val newHeight = (height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    suspend fun createDemoFridgePhotoUri(context: Context): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "demo_kulkas_${System.currentTimeMillis()}.jpg")
        val bitmap = Bitmap.createBitmap(960, 1280, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Cool fridge interior gradient-like background
        canvas.drawColor(Color.parseColor("#EBF7F0"))
        val shelfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBEAD7")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E9E5B")
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        canvas.drawRoundRect(RectF(60f, 80f, 900f, 1200f), 48f, 48f, shelfPaint)
        canvas.drawRoundRect(RectF(60f, 80f, 900f, 1200f), 48f, 48f, borderPaint)

        // Shelves
        val rackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 14f
        }
        canvas.drawLine(90f, 440f, 870f, 440f, rackPaint)
        canvas.drawLine(90f, 820f, 870f, 820f, rackPaint)

        // Eggs, tempe, greens, tomato illustrations on shelves
        val eggPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5D0A9") }
        for (i in 0..3) {
            canvas.drawOval(RectF(150f + i * 95f, 290f, 225f + i * 95f, 405f), eggPaint)
        }

        val tempePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E3C598") }
        canvas.drawRoundRect(RectF(560f, 300f, 810f, 410f), 18f, 18f, tempePaint)

        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2E9E5B") }
        canvas.drawOval(RectF(150f, 640f, 420f, 795f), leafPaint)

        val tomatoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5484D") }
        canvas.drawCircle(560f, 725f, 62f, tomatoPaint)
        canvas.drawCircle(695f, 725f, 62f, tomatoPaint)

        val bottlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF8A3D") }
        canvas.drawRoundRect(RectF(180f, 930f, 290f, 1140f), 24f, 24f, bottlePaint)

        val ricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(420f, 950f, 780f, 1140f), 28f, 28f, ricePaint)

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        bitmap.recycle()
        Uri.fromFile(file)
    }
}
