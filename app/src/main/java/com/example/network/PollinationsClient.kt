package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import com.example.util.InputSanitizer
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class PollinationsClient(private val context: Context) {

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  suspend fun generateAndSaveBitmap(
    prompt: String,
    width: Int,
    height: Int,
    seed: Int,
    targetFile: File,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val url = InputSanitizer.buildPollinationsUrl(prompt, width, height, seed)
        val request =
          Request.Builder()
            .url(url)
            .header("Accept", "image/*")
            .header("User-Agent", "QuickPostStudio-Android/1.0")
            .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("Image server returned HTTP ${response.code}. Please try again.")
          }
          val bytes = response.body?.bytes() ?: error("Empty image response from server.")
          if (bytes.isEmpty()) error("Received empty image bytes.")

          val decoded =
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
              ?: error("Unable to decode generated image.")

          val normalized = centerCropToSize(decoded, width, height)
          if (normalized !== decoded) {
            decoded.recycle()
          }

          targetFile.parentFile?.mkdirs()
          FileOutputStream(targetFile).use { out ->
            normalized.compress(Bitmap.CompressFormat.PNG, 95, out)
          }
          normalized.recycle()
          targetFile.absolutePath
        }
      }
    }

  private fun centerCropToSize(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
    if (source.width == targetWidth && source.height == targetHeight) return source
    val result = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val scale =
      maxOf(
        targetWidth.toFloat() / source.width.toFloat(),
        targetHeight.toFloat() / source.height.toFloat(),
      )
    val dx = (targetWidth - source.width * scale) / 2f
    val dy = (targetHeight - source.height * scale) / 2f
    val matrix = Matrix().apply {
      setScale(scale, scale)
      postTranslate(dx, dy)
    }
    canvas.drawBitmap(source, matrix, null)
    return result
  }

  fun photoBackgroundFile(): File = File(context.filesDir, "photo_bg.png")

  fun sceneImageFile(index: Int, seed: Int): File {
    val dir = File(context.filesDir, "video_scenes").apply { mkdirs() }
    return File(dir, "scene_${index}_$seed.png")
  }
}
