package com.example.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class TtsManager(context: Context) : TextToSpeech.OnInitListener {

  private val appContext = context.applicationContext
  private var tts: TextToSpeech? = null
  @Volatile private var isReady = false
  private val initDeferred = CompletableDeferred<Boolean>()
  private val utteranceCallbacks = ConcurrentHashMap<String, () -> Unit>()
  private val synthesisDeferreds = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

  init {
    try {
      tts = TextToSpeech(appContext, this)
    } catch (_: Throwable) {
      initDeferred.complete(false)
    }
  }

  override fun onInit(status: Int) {
    isReady = status == TextToSpeech.SUCCESS
    if (isReady) {
      tts?.setOnUtteranceProgressListener(
        object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {}

          override fun onDone(utteranceId: String?) {
            utteranceId?.let { id ->
              utteranceCallbacks.remove(id)?.invoke()
              synthesisDeferreds.remove(id)?.complete(true)
            }
          }

          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            utteranceId?.let { id ->
              utteranceCallbacks.remove(id)?.invoke()
              synthesisDeferreds.remove(id)?.complete(false)
            }
          }

          override fun onError(utteranceId: String?, errorCode: Int) {
            utteranceId?.let { id ->
              utteranceCallbacks.remove(id)?.invoke()
              synthesisDeferreds.remove(id)?.complete(false)
            }
          }
        }
      )
    }
    if (!initDeferred.isCompleted) {
      initDeferred.complete(isReady)
    }
  }

  suspend fun ensureReady(): Boolean {
    return withTimeoutOrNull(3500L) { initDeferred.await() } ?: false
  }

  private fun configureVoice(localeTag: String, rate: Float) {
    val engine = tts ?: return
    val locale = Locale.forLanguageTag(localeTag)
    val result = engine.setLanguage(locale)
    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
      engine.setLanguage(Locale.US)
    }
    engine.setSpeechRate(rate.coerceIn(0.6f, 1.6f))
  }

  suspend fun speak(
    text: String,
    localeTag: String,
    rate: Float,
    onDone: () -> Unit,
  ) {
    val ready = ensureReady()
    if (!ready || tts == null) {
      onDone()
      return
    }
    val id = UUID.randomUUID().toString()
    utteranceCallbacks[id] = onDone
    withContext(Dispatchers.Main) {
      configureVoice(localeTag, rate)
      val params = Bundle().apply {
        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
      }
      val status = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) ?: TextToSpeech.ERROR
      if (status != TextToSpeech.SUCCESS) {
        utteranceCallbacks.remove(id)
        onDone()
      }
    }
  }

  suspend fun synthesizeToWavFile(
    text: String,
    localeTag: String,
    rate: Float,
    outFile: File,
  ): Boolean {
    val ready = ensureReady()
    val engine = tts ?: return false
    if (!ready) return false

    val id = UUID.randomUUID().toString()
    val deferred = CompletableDeferred<Boolean>()
    synthesisDeferreds[id] = deferred

    outFile.parentFile?.mkdirs()
    if (outFile.exists()) outFile.delete()

    withContext(Dispatchers.Main) {
      configureVoice(localeTag, rate)
      val params = Bundle().apply {
        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
      }
      val res = engine.synthesizeToFile(text, params, outFile, id)
      if (res != TextToSpeech.SUCCESS) {
        synthesisDeferreds.remove(id)
        deferred.complete(false)
      }
    }

    val ok = withTimeoutOrNull(8000L) { deferred.await() } ?: false
    return ok && outFile.exists() && outFile.length() > 44L
  }

  fun stop() {
    utteranceCallbacks.clear()
    tts?.stop()
  }

  fun shutdown() {
    stop()
    tts?.shutdown()
    tts = null
  }
}
