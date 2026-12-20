package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.ExportImageFormat
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaExporter {

  suspend fun saveImageToGallery(
    context: Context,
    bitmap: Bitmap,
    format: ExportImageFormat,
    baseName: String = "QuickPost_${System.currentTimeMillis()}",
  ): Result<Uri> =
    withContext(Dispatchers.IO) {
      runCatching {
        val fileName = "$baseName.${format.extension}"
        val compressFormat =
          if (format == ExportImageFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          val values =
            ContentValues().apply {
              put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
              put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
              put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/QuickPost Studio",
              )
              put(MediaStore.Images.Media.IS_PENDING, 1)
            }
          val resolver = context.contentResolver
          val uri =
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
              ?: error("Could not create MediaStore entry for image.")
          resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(compressFormat, 95, out)) {
              error("Failed to compress image.")
            }
          } ?: error("Could not open image output stream.")

          values.clear()
          values.put(MediaStore.Images.Media.IS_PENDING, 0)
          resolver.update(uri, values, null, null)
          uri
        } else {
          val dir =
            File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "QuickPost Studio",
              )
              .apply { mkdirs() }
          val outFile = File(dir, fileName)
          FileOutputStream(outFile).use { out ->
            bitmap.compress(compressFormat, 95, out)
          }
          FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
      }
    }

  suspend fun saveVideoToGallery(
    context: Context,
    sourceFile: File,
    baseName: String = "QuickPost_Video_${System.currentTimeMillis()}",
  ): Result<Uri> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(sourceFile.exists() && sourceFile.length() > 0) {
          "Exported video file was not found."
        }
        val fileName = "$baseName.mp4"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          val values =
            ContentValues().apply {
              put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
              put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
              put(
                MediaStore.Video.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_MOVIES}/QuickPost Studio",
              )
              put(MediaStore.Video.Media.IS_PENDING, 1)
            }
          val resolver = context.contentResolver
          val uri =
            resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
              ?: error("Could not create MediaStore entry for video.")
          resolver.openOutputStream(uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
          } ?: error("Could not open video output stream.")
          values.clear()
          values.put(MediaStore.Video.Media.IS_PENDING, 0)
          resolver.update(uri, values, null, null)
          uri
        } else {
          val dir =
            File(
                context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                "QuickPost Studio",
              )
              .apply { mkdirs() }
          val dest = File(dir, fileName)
          sourceFile.copyTo(dest, overwrite = true)
          FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
        }
      }
    }

  suspend fun shareImage(
    context: Context,
    bitmap: Bitmap,
    format: ExportImageFormat,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(shareDir, "quickpost_share.${format.extension}")
        val compressFormat =
          if (format == ExportImageFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        FileOutputStream(file).use { out ->
          bitmap.compress(compressFormat, 95, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        withContext(Dispatchers.Main) {
          val intent =
            Intent(Intent.ACTION_SEND).apply {
              type = format.mimeType
              putExtra(Intent.EXTRA_STREAM, uri)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
          context.startActivity(Intent.createChooser(intent, "Share Creation"))
        }
      }
    }

  fun shareVideo(context: Context, videoFile: File): Result<Unit> = runCatching {
    val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
    val shareFile = File(shareDir, "quickpost_video_share.mp4")
    videoFile.copyTo(shareFile, overwrite = true)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "Share Video"))
  }
}
