package com.example.media

import android.content.Context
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
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Surface
import com.example.model.VideoAspectRatio
import com.example.model.VideoScene
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VideoRenderer {

  private const val FPS = 20
  private const val BIT_RATE = 3_500_000
  private const val I_FRAME_INTERVAL = 1

  suspend fun exportSlideshowMp4(
    context: Context,
    scenes: List<VideoScene>,
    aspectRatio: VideoAspectRatio,
    secondsPerScene: Float,
    onProgress: (Float) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.Default) {
      runCatching {
        require(scenes.isNotEmpty()) { "Add at least one script line before exporting." }

        val width = aspectRatio.width
        val height = aspectRatio.height
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outputFile = File(exportDir, "quickpost_video_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val loadedBitmaps =
          scenes.mapIndexed { index, scene ->
            loadOrCreateSceneBitmap(scene, index, width, height)
          }

        val framesPerScene = (secondsPerScene.coerceIn(2f, 8f) * FPS).roundToInt().coerceAtLeast(24)
        val totalFrames = loadedBitmaps.size * framesPerScene

        val format =
          MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(
              MediaFormat.KEY_COLOR_FORMAT,
              MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface,
            )
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
          }

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: CodecInputSurface? = null
        var muxerStarted = false

        try {
          encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
          encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
          val surface = encoder.createInputSurface()
          inputSurface = CodecInputSurface(surface, width, height)
          encoder.start()

          muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
          var trackIndex = -1
          val bufferInfo = MediaCodec.BufferInfo()

          inputSurface.makeCurrent()
          val frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
          val frameCanvas = Canvas(frameBitmap)

          var globalFrame = 0
          for (sceneIndex in scenes.indices) {
            val scene = scenes[sceneIndex]
            val sceneBitmap = loadedBitmaps[sceneIndex]

            for (localFrame in 0 until framesPerScene) {
              val progressInScene = localFrame.toFloat() / framesPerScene.toFloat()
              drawVideoFrame(
                canvas = frameCanvas,
                bgBitmap = sceneBitmap,
                caption = scene.lineText,
                sceneIndex = sceneIndex,
                progressInScene = progressInScene,
                width = width,
                height = height,
              )

              inputSurface.drawBitmap(frameBitmap)
              val ptsNs = globalFrame * 1_000_000_000L / FPS
              inputSurface.setPresentationTime(ptsNs)
              inputSurface.swapBuffers()

              val drainedTrack =
                drainEncoder(
                  encoder = encoder,
                  muxer = muxer,
                  bufferInfo = bufferInfo,
                  trackIndex = trackIndex,
                  muxerStarted = muxerStarted,
                  endOfStream = false,
                )
              trackIndex = drainedTrack.first
              muxerStarted = drainedTrack.second

              globalFrame++
              if (globalFrame % 5 == 0 || globalFrame == totalFrames) {
                onProgress(globalFrame.toFloat() / totalFrames.toFloat())
              }
            }
          }

          encoder.signalEndOfInputStream()
          drainEncoder(
            encoder = encoder,
            muxer = muxer,
            bufferInfo = bufferInfo,
            trackIndex = trackIndex,
            muxerStarted = muxerStarted,
            endOfStream = true,
          )

          frameBitmap.recycle()
        } finally {
          loadedBitmaps.forEach { if (!it.isRecycled) it.recycle() }
          runCatching { inputSurface?.release() }
          runCatching { encoder?.stop() }
          runCatching { encoder?.release() }
          runCatching {
            if (muxerStarted) muxer?.stop()
            muxer?.release()
          }
        }

        require(outputFile.exists() && outputFile.length() > 0) {
          "Video export produced an empty file."
        }
        outputFile
      }
    }

  private fun drainEncoder(
    encoder: MediaCodec,
    muxer: MediaMuxer,
    bufferInfo: MediaCodec.BufferInfo,
    trackIndex: Int,
    muxerStarted: Boolean,
    endOfStream: Boolean,
  ): Pair<Int, Boolean> {
    var currentTrack = trackIndex
    var started = muxerStarted
    val timeoutUs = if (endOfStream) 10_000L else 0L

    while (true) {
      val status = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
      if (status == MediaCodec.INFO_TRY_AGAIN_LATER) {
        if (!endOfStream) break
      } else if (status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        if (!started) {
          currentTrack = muxer.addTrack(encoder.outputFormat)
          muxer.start()
          started = true
        }
      } else if (status >= 0) {
        val encodedData = encoder.getOutputBuffer(status)
        if (encodedData != null) {
          if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
            bufferInfo.size = 0
          }
          if (bufferInfo.size > 0 && started) {
            encodedData.position(bufferInfo.offset)
            encodedData.limit(bufferInfo.offset + bufferInfo.size)
            muxer.writeSampleData(currentTrack, encodedData, bufferInfo)
          }
          encoder.releaseOutputBuffer(status, false)
        }
        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
          break
        }
      }
    }
    return currentTrack to started
  }

  private fun loadOrCreateSceneBitmap(
    scene: VideoScene,
    index: Int,
    width: Int,
    height: Int,
  ): Bitmap {
    val path = scene.imagePath
    if (!path.isNullOrBlank()) {
      val file = File(path)
      if (file.exists()) {
        val decoded = BitmapFactory.decodeFile(file.absolutePath)
        if (decoded != null) {
          return decoded
        }
      }
    }

    val palettes =
      listOf(
        intArrayOf(0xFF0E3D2E.toInt(), 0xFF1F6E52.toInt()),
        intArrayOf(0xFF1D3557.toInt(), 0xFF457B9D.toInt()),
        intArrayOf(0xFF5F2C1D.toInt(), 0xFFB85C28.toInt()),
        intArrayOf(0xFF283618.toInt(), 0xFF606C38.toInt()),
      )
    val colors = palettes[index % palettes.size]
    val fallback = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(fallback)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        LinearGradient(
          0f,
          0f,
          width.toFloat(),
          height.toFloat(),
          colors,
          null,
          Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    return fallback
  }

  fun drawVideoFrame(
    canvas: Canvas,
    bgBitmap: Bitmap,
    caption: String,
    sceneIndex: Int,
    progressInScene: Float,
    width: Int,
    height: Int,
  ) {
    canvas.drawColor(Color.BLACK)

    // Subtle Ken Burns zoom (1.0 -> 1.09)
    val baseScale =
      maxOf(
        width.toFloat() / bgBitmap.width.toFloat(),
        height.toFloat() / bgBitmap.height.toFloat(),
      )
    val kenBurns = 1.0f + (0.09f * progressInScene)
    val scale = baseScale * kenBurns
    val panDirection = if (sceneIndex % 2 == 0) 1f else -1f
    val panOffset = width * 0.015f * progressInScene * panDirection
    val dx = (width - bgBitmap.width * scale) / 2f + panOffset
    val dy = (height - bgBitmap.height * scale) / 2f

    val matrix = Matrix().apply {
      setScale(scale, scale)
      postTranslate(dx, dy)
    }
    canvas.drawBitmap(bgBitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG))

    // Bottom gradient scrim for caption contrast
    val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        LinearGradient(
          0f,
          height * 0.55f,
          0f,
          height.toFloat(),
          intArrayOf(Color.TRANSPARENT, 0xCC060A08.toInt()),
          null,
          Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, height * 0.55f, width.toFloat(), height.toFloat(), scrimPaint)

    // Burned-in multilingual caption (zero watermarks)
    val cleanCaption = caption.trim()
    if (cleanCaption.isNotEmpty()) {
      val sidePad = width * 0.08f
      val maxTextWidth = (width - sidePad * 2).roundToInt().coerceAtLeast(100)
      val scaleFactor = width / 720f
      val textPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 36f * scaleFactor
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          setShadowLayer(8f * scaleFactor, 0f, 3f * scaleFactor, 0xDD000000.toInt())
        }

      val layout =
        StaticLayout.Builder.obtain(cleanCaption, 0, cleanCaption.length, textPaint, maxTextWidth)
          .setAlignment(Layout.Alignment.ALIGN_CENTER)
          .setLineSpacing(0f, 1.15f)
          .build()

      val boxPadH = 26f * scaleFactor
      val boxPadV = 18f * scaleFactor
      val boxTop = height * 0.82f - layout.height / 2f - boxPadV
      val boxBottom = (boxTop + layout.height + boxPadV * 2).coerceAtMost(height * 0.94f)
      val pillRect = RectF(sidePad * 0.7f, boxTop, width - sidePad * 0.7f, boxBottom)

      val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAA0C1712.toInt() }
      canvas.drawRoundRect(pillRect, 20f * scaleFactor, 20f * scaleFactor, pillPaint)

      canvas.save()
      canvas.translate(sidePad, boxTop + boxPadV)
      layout.draw(canvas)
      canvas.restore()
    }
  }

  private class CodecInputSurface(
    private val surface: Surface,
    private val width: Int,
    private val height: Int,
  ) {
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var textureId = 0
    private var posHandle = 0
    private var texHandle = 0
    private var samplerHandle = 0

    private val vertexCoords =
      floatArrayOf(
        -1f, -1f, 0f, 1f,
        1f, -1f, 1f, 1f,
        -1f, 1f, 0f, 0f,
        1f, 1f, 1f, 0f,
      )
    private val vertexBuffer: FloatBuffer =
      ByteBuffer.allocateDirect(vertexCoords.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(vertexCoords)
        .apply { position(0) }

    init {
      eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
      val version = IntArray(2)
      EGL14.eglInitialize(eglDisplay, version, 0, version, 1)

      val attribList =
        intArrayOf(
          EGL14.EGL_RED_SIZE, 8,
          EGL14.EGL_GREEN_SIZE, 8,
          EGL14.EGL_BLUE_SIZE, 8,
          EGL14.EGL_ALPHA_SIZE, 8,
          EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
          0x3142, 1, // EGL_RECORDABLE_ANDROID
          EGL14.EGL_NONE,
        )
      val configs = arrayOfNulls<EGLConfig>(1)
      val numConfigs = IntArray(1)
      if (!EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0) ||
        configs[0] == null
      ) {
        val fallbackAttrib =
          intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_NONE,
          )
        EGL14.eglChooseConfig(eglDisplay, fallbackAttrib, 0, configs, 0, 1, numConfigs, 0)
      }

      val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
      eglContext =
        EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, contextAttribs, 0)

      val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
      eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], surface, surfaceAttribs, 0)
    }

    fun makeCurrent() {
      EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
      if (program == 0) {
        initGl()
      }
      GLES20.glViewport(0, 0, width, height)
    }

    private fun initGl() {
      val vShader =
        """
        attribute vec2 aPos;
        attribute vec2 aTex;
        varying vec2 vTex;
        void main() {
          gl_Position = vec4(aPos, 0.0, 1.0);
          vTex = aTex;
        }
        """.trimIndent()
      val fShader =
        """
        precision mediump float;
        uniform sampler2D uTex;
        varying vec2 vTex;
        void main() {
          gl_FragColor = texture2D(uTex, vTex);
        }
        """.trimIndent()

      val vs = compileShader(GLES20.GL_VERTEX_SHADER, vShader)
      val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fShader)
      program = GLES20.glCreateProgram()
      GLES20.glAttachShader(program, vs)
      GLES20.glAttachShader(program, fs)
      GLES20.glLinkProgram(program)

      posHandle = GLES20.glGetAttribLocation(program, "aPos")
      texHandle = GLES20.glGetAttribLocation(program, "aTex")
      samplerHandle = GLES20.glGetUniformLocation(program, "uTex")

      val texIds = IntArray(1)
      GLES20.glGenTextures(1, texIds, 0)
      textureId = texIds[0]
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
      GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
      GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
      GLES20.glTexParameteri(
        GLES20.GL_TEXTURE_2D,
        GLES20.GL_TEXTURE_WRAP_S,
        GLES20.GL_CLAMP_TO_EDGE,
      )
      GLES20.glTexParameteri(
        GLES20.GL_TEXTURE_2D,
        GLES20.GL_TEXTURE_WRAP_T,
        GLES20.GL_CLAMP_TO_EDGE,
      )
    }

    private fun compileShader(type: Int, code: String): Int {
      val shader = GLES20.glCreateShader(type)
      GLES20.glShaderSource(shader, code)
      GLES20.glCompileShader(shader)
      return shader
    }

    fun drawBitmap(bitmap: Bitmap) {
      GLES20.glUseProgram(program)
      GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
      GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
      GLES20.glUniform1i(samplerHandle, 0)

      vertexBuffer.position(0)
      GLES20.glEnableVertexAttribArray(posHandle)
      GLES20.glVertexAttribPointer(posHandle, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

      vertexBuffer.position(2)
      GLES20.glEnableVertexAttribArray(texHandle)
      GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

      GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun setPresentationTime(nsecs: Long) {
      EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, nsecs)
    }

    fun swapBuffers() {
      EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    fun release() {
      if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
        EGL14.eglMakeCurrent(
          eglDisplay,
          EGL14.EGL_NO_SURFACE,
          EGL14.EGL_NO_SURFACE,
          EGL14.EGL_NO_CONTEXT,
        )
        EGL14.eglDestroySurface(eglDisplay, eglSurface)
        EGL14.eglDestroyContext(eglDisplay, eglContext)
        EGL14.eglReleaseThread()
        EGL14.eglTerminate(eglDisplay)
      }
      surface.release()
      eglDisplay = EGL14.EGL_NO_DISPLAY
      eglContext = EGL14.EGL_NO_CONTEXT
      eglSurface = EGL14.EGL_NO_SURFACE
    }
  }
}
