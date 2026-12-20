package com.example.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.model.PhotoStudioState
import java.io.File
import kotlin.math.roundToInt

object PhotoCanvasRenderer {

  fun loadBackgroundBitmap(path: String?): Bitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return BitmapFactory.decodeFile(file.absolutePath)
  }

  fun renderCompositeBitmap(
    state: PhotoStudioState,
    backgroundBitmap: Bitmap?,
    scaleDownFactor: Float = 1f,
  ): Bitmap {
    val targetW = (state.aspectRatio.width * scaleDownFactor).roundToInt().coerceAtLeast(320)
    val targetH = (state.aspectRatio.height * scaleDownFactor).roundToInt().coerceAtLeast(320)

    val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    // 1. Background photo or organic studio gradient backdrop
    if (backgroundBitmap != null) {
      drawCenterCroppedBitmap(canvas, backgroundBitmap, targetW, targetH)
    } else {
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
      bgPaint.shader =
        LinearGradient(
          0f,
          0f,
          targetW.toFloat(),
          targetH.toFloat(),
          intArrayOf(0xFF0E3B2C.toInt(), 0xFF175943.toInt(), 0xFF8C4516.toInt()),
          floatArrayOf(0f, 0.58f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), bgPaint)

      // Subtle decorative studio arcs
      val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x22FFB74D
      }
      canvas.drawCircle(targetW * 0.82f, targetH * 0.22f, targetW * 0.28f, glowPaint)
    }

    val yCenter = (state.customYFraction.coerceIn(0.12f, 0.88f)) * targetH

    // 2. Scrim gradient behind text area for guaranteed legibility
    if (state.scrimStrength > 0.01f) {
      val alpha = (state.scrimStrength.coerceIn(0f, 0.9f) * 235).roundToInt()
      val scrimColor = Color.argb(alpha, 8, 12, 10)
      val scrimBandHalf = targetH * 0.34f
      val top = (yCenter - scrimBandHalf).coerceAtLeast(0f)
      val bottom = (yCenter + scrimBandHalf).coerceAtMost(targetH.toFloat())
      val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            0f,
            top,
            0f,
            bottom,
            intArrayOf(Color.TRANSPARENT, scrimColor, scrimColor, Color.TRANSPARENT),
            floatArrayOf(0f, 0.28f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
      canvas.drawRect(0f, top, targetW.toFloat(), bottom, scrimPaint)
    }

    // 3. Optional Channel / Name Badge pill
    val sidePadding = (targetW * 0.075f)
    val maxTextWidth = (targetW - sidePadding * 2).roundToInt().coerceAtLeast(100)
    val badgeText = state.channelBadge.trim()
    val scaleFactor = (targetW / 1080f).coerceIn(0.45f, 1.4f)

    if (badgeText.isNotEmpty()) {
      val badgePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = 0xFF102119.toInt()
          textSize = 28f * scaleFactor
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val textW = badgePaint.measureText(badgeText)
      val pillPadH = 24f * scaleFactor
      val pillPadV = 12f * scaleFactor
      val pillW = (textW + pillPadH * 2).coerceAtMost(targetW - sidePadding * 2)
      val pillH = badgePaint.textSize + pillPadV * 2
      val pillLeft = sidePadding
      val pillTop = sidePadding * 0.75f
      val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)

      val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF4A24B.toInt()
        if (state.shadowEnabled) {
          setShadowLayer(8f * scaleFactor, 0f, 3f * scaleFactor, 0x66000000)
        }
      }
      canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillBgPaint)

      val baseline = pillRect.centerY() - (badgePaint.descent() + badgePaint.ascent()) / 2f
      canvas.drawText(badgeText, pillLeft + pillPadH, baseline, badgePaint)
    }

    // 4. Main Title + Subtitle layouts (full Telugu, Hindi, English shaping via StaticLayout)
    val titleText = state.mainTitle.trim()
    val subText = state.subtitle.trim()

    val titlePaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = state.textColorArgb.toInt()
        textSize = (state.fontSizeSp * 1.45f) * scaleFactor
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        if (state.shadowEnabled) {
          setShadowLayer(12f * scaleFactor, 0f, 4f * scaleFactor, 0xCC000000.toInt())
        }
      }

    val subtitlePaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF3F6F4.toInt()
        textSize = (state.fontSizeSp * 0.72f) * scaleFactor
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        if (state.shadowEnabled) {
          setShadowLayer(8f * scaleFactor, 0f, 3f * scaleFactor, 0xCC000000.toInt())
        }
      }

    val titleLayout =
      if (titleText.isNotEmpty()) {
        StaticLayout.Builder.obtain(titleText, 0, titleText.length, titlePaint, maxTextWidth)
          .setAlignment(Layout.Alignment.ALIGN_CENTER)
          .setLineSpacing(0f, 1.08f)
          .build()
      } else {
        null
      }

    val subLayout =
      if (subText.isNotEmpty()) {
        StaticLayout.Builder.obtain(subText, 0, subText.length, subtitlePaint, maxTextWidth)
          .setAlignment(Layout.Alignment.ALIGN_CENTER)
          .setLineSpacing(0f, 1.12f)
          .build()
      } else {
        null
      }

    val gap = if (titleLayout != null && subLayout != null) 16f * scaleFactor else 0f
    val totalTextHeight =
      (titleLayout?.height ?: 0) + (subLayout?.height ?: 0) + gap
    var drawY =
      (yCenter - totalTextHeight / 2f).coerceIn(
        sidePadding * 1.4f,
        (targetH - totalTextHeight - sidePadding * 0.6f).coerceAtLeast(sidePadding),
      )

    if (titleLayout != null) {
      canvas.save()
      canvas.translate(sidePadding, drawY)
      titleLayout.draw(canvas)
      canvas.restore()
      drawY += titleLayout.height + gap
    }

    if (subLayout != null) {
      canvas.save()
      canvas.translate(sidePadding, drawY)
      subLayout.draw(canvas)
      canvas.restore()
    }

    return output
  }

  private fun drawCenterCroppedBitmap(
    canvas: Canvas,
    source: Bitmap,
    targetWidth: Int,
    targetHeight: Int,
  ) {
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
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(source, matrix, paint)
  }
}
