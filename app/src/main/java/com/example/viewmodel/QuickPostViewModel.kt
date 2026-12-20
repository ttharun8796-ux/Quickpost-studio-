package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlatformKitGenerator
import com.example.data.StudioPreferencesRepository
import com.example.media.PhotoCanvasRenderer
import com.example.media.TtsManager
import com.example.media.VideoRenderer
import com.example.model.CreatorKitState
import com.example.model.ExportImageFormat
import com.example.model.OverlayPosition
import com.example.model.PhotoAspectRatio
import com.example.model.PhotoStudioState
import com.example.model.SampleLanguage
import com.example.model.SettingsState
import com.example.model.StudioTab
import com.example.model.ThemePreference
import com.example.model.VideoAspectRatio
import com.example.model.VideoScene
import com.example.model.VideoStudioState
import com.example.network.PollinationsClient
import com.example.util.InputSanitizer
import com.example.util.MediaExporter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class QuickPostViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = StudioPreferencesRepository(application)
  private val pollinations = PollinationsClient(application)
  private val ttsManager = TtsManager(application)

  private val _selectedTab = MutableStateFlow(StudioTab.PHOTO)
  val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

  private val _photoState = MutableStateFlow(PhotoStudioState())
  val photoState: StateFlow<PhotoStudioState> = _photoState.asStateFlow()

  private val _photoBgBitmap = MutableStateFlow<Bitmap?>(null)
  val photoBgBitmap: StateFlow<Bitmap?> = _photoBgBitmap.asStateFlow()

  private val _videoState = MutableStateFlow(VideoStudioState())
  val videoState: StateFlow<VideoStudioState> = _videoState.asStateFlow()

  private val _kitState =
    MutableStateFlow(PlatformKitGenerator.generate("Organic Paddy Farming Tips for Higher Yield", SampleLanguage.ENGLISH))
  val kitState: StateFlow<CreatorKitState> = _kitState.asStateFlow()

  private val _settingsState = MutableStateFlow(SettingsState())
  val settingsState: StateFlow<SettingsState> = _settingsState.asStateFlow()

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  private var playbackJob: Job? = null

  init {
    viewModelScope.launch {
      val snapshot = prefsRepo.snapshotFlow.first()
      _settingsState.update {
        it.copy(
          themePreference = snapshot.themePreference,
          savedFeedbackHistory = snapshot.feedbackHistory,
          localCacheBytes = prefsRepo.calculateLocalStorageBytes(),
        )
      }
      _photoState.value = snapshot.photoState
      snapshot.photoState.backgroundImagePath?.let { path ->
        _photoBgBitmap.value = PhotoCanvasRenderer.loadBackgroundBitmap(path)
      }
      _videoState.value = syncScenesWithScript(snapshot.videoState)
      _kitState.value = snapshot.kitState
    }
  }

  fun selectTab(tab: StudioTab) {
    if (tab != StudioTab.VIDEO && _videoState.value.isPlayingPreview) {
      stopVideoPreview()
    }
    _selectedTab.value = tab
    if (tab == StudioTab.SETTINGS) {
      refreshCacheStats()
    }
  }

  // -------------------- Photo Studio --------------------

  fun applyPhotoSample(language: SampleLanguage) {
    val updated =
      when (language) {
        SampleLanguage.TELUGU ->
          _photoState.value.copy(
            prompt = "Fresh green paddy field at golden sunrise in Andhra Pradesh, realistic photography",
            mainTitle = "వరి సాగులో అధిక దిగుబడి",
            subtitle = "సేంద్రీయ ఎరువులతో 30% ఎక్కువ లాభం",
            channelBadge = "రైతు మిత్ర TV",
          )
        SampleLanguage.HINDI ->
          _photoState.value.copy(
            prompt = "Indian farmer smiling in lush green wheat farm during sunny morning, cinematic",
            mainTitle = "जैविक खेती के 5 आसान तरीके",
            subtitle = "कम लागत में दोगुनी कमाई",
            channelBadge = "किसान मित्र",
          )
        SampleLanguage.ENGLISH ->
          _photoState.value.copy(
            prompt = "Lush green rice paddy farm at golden sunrise in India, cinematic photography",
            mainTitle = "ORGANIC FARMING GUIDE",
            subtitle = "Higher Yield • Lower Cost",
            channelBadge = "@QuickPostCreator",
          )
      }
    _photoState.value = updated
    persistPhoto()
  }

  fun updatePhotoPrompt(value: String) {
    _photoState.update { it.copy(prompt = value, errorMessage = null) }
    persistPhoto()
  }

  fun updatePhotoMainTitle(value: String) {
    _photoState.update { it.copy(mainTitle = value) }
    persistPhoto()
  }

  fun updatePhotoSubtitle(value: String) {
    _photoState.update { it.copy(subtitle = value) }
    persistPhoto()
  }

  fun updatePhotoChannelBadge(value: String) {
    _photoState.update { it.copy(channelBadge = value) }
    persistPhoto()
  }

  fun updatePhotoAspectRatio(ratio: PhotoAspectRatio) {
    _photoState.update { it.copy(aspectRatio = ratio) }
    persistPhoto()
  }

  fun updatePhotoFontSize(sizeSp: Float) {
    _photoState.update { it.copy(fontSizeSp = sizeSp.coerceIn(24f, 88f)) }
    persistPhoto()
  }

  fun updatePhotoColor(colorArgb: Long) {
    _photoState.update { it.copy(textColorArgb = colorArgb) }
    persistPhoto()
  }

  fun togglePhotoShadow(enabled: Boolean) {
    _photoState.update { it.copy(shadowEnabled = enabled) }
    persistPhoto()
  }

  fun updatePhotoScrim(strength: Float) {
    _photoState.update { it.copy(scrimStrength = strength.coerceIn(0f, 0.9f)) }
    persistPhoto()
  }

  fun selectPhotoPosition(position: OverlayPosition) {
    _photoState.update {
      it.copy(overlayPosition = position, customYFraction = position.yFraction)
    }
    persistPhoto()
  }

  fun dragPhotoYPosition(deltaFraction: Float) {
    _photoState.update { state ->
      val nextY = (state.customYFraction + deltaFraction).coerceIn(0.14f, 0.86f)
      val nearest =
        when {
          nextY < 0.35f -> OverlayPosition.TOP
          nextY > 0.65f -> OverlayPosition.BOTTOM
          else -> OverlayPosition.CENTER
        }
      state.copy(overlayPosition = nearest, customYFraction = nextY)
    }
  }

  fun commitPhotoDragPosition() {
    persistPhoto()
  }

  fun generatePhotoBackground(newVariation: Boolean = false) {
    val current = _photoState.value
    if (current.isGeneratingImage) return
    val nextSeed = if (newVariation) (current.seed + 17) % 99999 + 1 else current.seed
    val sanitizedPrompt =
      InputSanitizer.sanitizeText(current.prompt, maxLength = 350, singleLine = true)

    if (sanitizedPrompt.isBlank()) {
      _photoState.update { it.copy(errorMessage = "Please enter an image prompt first.") }
      return
    }

    viewModelScope.launch {
      _photoState.update {
        it.copy(isGeneratingImage = true, seed = nextSeed, errorMessage = null)
      }
      val target = pollinations.photoBackgroundFile()
      val result =
        pollinations.generateAndSaveBitmap(
          prompt = sanitizedPrompt,
          width = current.aspectRatio.width,
          height = current.aspectRatio.height,
          seed = nextSeed,
          targetFile = target,
        )
      result.fold(
        onSuccess = { path ->
          val bmp = PhotoCanvasRenderer.loadBackgroundBitmap(path)
          _photoBgBitmap.value = bmp
          _photoState.update {
            it.copy(isGeneratingImage = false, backgroundImagePath = path, errorMessage = null)
          }
          persistPhoto()
          refreshCacheStats()
          _snackbarEvents.tryEmit("Background generated!")
        },
        onFailure = { err ->
          _photoState.update {
            it.copy(
              isGeneratingImage = false,
              errorMessage = err.message ?: "Could not generate image. Check internet connection.",
            )
          }
        },
      )
    }
  }

  fun exportPhotoToGallery(format: ExportImageFormat) {
    val state = _photoState.value
    if (state.isExporting) return
    viewModelScope.launch {
      _photoState.update { it.copy(isExporting = true) }
      val rendered =
        PhotoCanvasRenderer.renderCompositeBitmap(
          state = state.copy(
            mainTitle = InputSanitizer.sanitizeText(state.mainTitle, 200),
            subtitle = InputSanitizer.sanitizeText(state.subtitle, 200),
            channelBadge = InputSanitizer.sanitizeText(state.channelBadge, 60, singleLine = true),
          ),
          backgroundBitmap = _photoBgBitmap.value,
        )
      val res = MediaExporter.saveImageToGallery(getApplication(), rendered, format)
      rendered.recycle()
      _photoState.update { it.copy(isExporting = false) }
      res.fold(
        onSuccess = { _snackbarEvents.tryEmit("Saved ${format.label} to Pictures/QuickPost Studio!") },
        onFailure = { _snackbarEvents.tryEmit("Save failed: ${it.message}") },
      )
    }
  }

  fun sharePhoto(format: ExportImageFormat) {
    val state = _photoState.value
    if (state.isExporting) return
    viewModelScope.launch {
      _photoState.update { it.copy(isExporting = true) }
      val rendered =
        PhotoCanvasRenderer.renderCompositeBitmap(
          state = state.copy(
            mainTitle = InputSanitizer.sanitizeText(state.mainTitle, 200),
            subtitle = InputSanitizer.sanitizeText(state.subtitle, 200),
            channelBadge = InputSanitizer.sanitizeText(state.channelBadge, 60, singleLine = true),
          ),
          backgroundBitmap = _photoBgBitmap.value,
        )
      val res = MediaExporter.shareImage(getApplication(), rendered, format)
      rendered.recycle()
      _photoState.update { it.copy(isExporting = false) }
      res.onFailure { _snackbarEvents.tryEmit("Unable to open share sheet: ${it.message}") }
    }
  }

  private fun persistPhoto() {
    val snapshot = _photoState.value
    viewModelScope.launch { prefsRepo.savePhotoDraft(snapshot) }
  }

  // -------------------- Video Studio --------------------

  fun applyVideoSample(language: SampleLanguage) {
    val sampleScript =
      when (language) {
        SampleLanguage.TELUGU ->
          "తెలుగు రైతుల కోసం ఉదయాన్నే పచ్చని వరి పొలం\n" +
            "సేంద్రీయ ఎరువులతో ఆరోగ్యకరమైన పంట పెరుగుదల\n" +
            "తక్కువ ఖర్చుతో అధిక దిగుబడి మరియు లాభం\n" +
            "నేటి నుండే సహజ వ్యవసాయం ప్రారంభించండి"
        SampleLanguage.HINDI ->
          "सुबह के समय हरा-भरा भारतीय किसान का खेत\n" +
            "जैविक खाद से फसल की स्वस्थ और तेज़ बढ़त\n" +
            "कम लागत में किसानों के लिए दोगुना मुनाफा\n" +
            "आज ही प्राकृतिक खेती की शुरुआत करें"
        SampleLanguage.ENGLISH ->
          "Fresh green paddy field at sunrise in rural India\n" +
            "Farmer inspecting healthy organic rice crops closely\n" +
            "Natural compost fertilizer enriching dark fertile soil\n" +
            "Abundant golden harvest ready for market"
      }
    _videoState.update { state ->
      syncScenesWithScript(
        state.copy(
          scriptText = sampleScript,
          voiceLanguage = language,
          errorMessage = null,
        )
      )
    }
    persistVideo()
  }

  fun updateVideoScript(text: String) {
    _videoState.update { state ->
      syncScenesWithScript(state.copy(scriptText = text, errorMessage = null))
    }
    persistVideo()
  }

  fun updateVideoAspectRatio(ratio: VideoAspectRatio) {
    _videoState.update { it.copy(aspectRatio = ratio) }
    persistVideo()
  }

  fun updateVideoLanguage(language: SampleLanguage) {
    _videoState.update { it.copy(voiceLanguage = language) }
    persistVideo()
  }

  fun updateVideoSecondsPerScene(seconds: Float) {
    _videoState.update { it.copy(secondsPerScene = seconds.coerceIn(2f, 7f)) }
    persistVideo()
  }

  fun updateVideoSpeechRate(rate: Float) {
    _videoState.update { it.copy(speechRate = rate.coerceIn(0.75f, 1.35f)) }
    persistVideo()
  }

  private fun syncScenesWithScript(state: VideoStudioState): VideoStudioState {
    val lines = InputSanitizer.parseScriptLines(state.scriptText, maxLines = 8)
    val existingByLine = state.scenes.associateBy { it.lineText }
    val updatedScenes =
      lines.mapIndexed { idx, line ->
        val prev = existingByLine[line]
        VideoScene(
          id = idx,
          lineText = line,
          imagePath = prev?.imagePath?.takeIf { File(it).exists() },
          isGenerating = prev?.isGenerating ?: false,
        )
      }
    return state.copy(
      scenes = updatedScenes,
      currentPreviewSceneIndex =
        state.currentPreviewSceneIndex.coerceIn(0, (updatedScenes.size - 1).coerceAtLeast(0)),
    )
  }

  fun generateAllVideoScenes() {
    val current = _videoState.value
    if (current.isGeneratingScenes) return
    val scenes = current.scenes
    if (scenes.isEmpty()) {
      _videoState.update { it.copy(errorMessage = "Type at least one script line first.") }
      return
    }

    viewModelScope.launch {
      _videoState.update {
        it.copy(
          isGeneratingScenes = true,
          generationProgressText = "Generating scene 1 of ${scenes.size}...",
          errorMessage = null,
        )
      }

      var failures = 0
      scenes.forEachIndexed { index, scene ->
        _videoState.update { state ->
          state.copy(
            generationProgressText = "Generating scene ${index + 1} of ${scenes.size}...",
            scenes =
              state.scenes.map {
                if (it.id == scene.id) it.copy(isGenerating = true, errorMessage = null) else it
              },
          )
        }
        val seed = 100 + index * 31
        val target = pollinations.sceneImageFile(index, seed)
        val result =
          pollinations.generateAndSaveBitmap(
            prompt = scene.lineText,
            width = current.aspectRatio.width,
            height = current.aspectRatio.height,
            seed = seed,
            targetFile = target,
          )
        result.fold(
          onSuccess = { path ->
            _videoState.update { state ->
              state.copy(
                scenes =
                  state.scenes.map {
                    if (it.id == scene.id) it.copy(imagePath = path, isGenerating = false) else it
                  }
              )
            }
          },
          onFailure = { err ->
            failures++
            _videoState.update { state ->
              state.copy(
                scenes =
                  state.scenes.map {
                    if (it.id == scene.id) {
                      it.copy(isGenerating = false, errorMessage = err.message ?: "Failed")
                    } else {
                      it
                    }
                  }
              )
            }
          },
        )
      }

      _videoState.update {
        it.copy(
          isGeneratingScenes = false,
          generationProgressText = null,
        )
      }
      refreshCacheStats()
      if (failures == 0) {
        _snackbarEvents.tryEmit("All ${scenes.size} scene images generated!")
      } else {
        _snackbarEvents.tryEmit("$failures scene(s) could not load; fallback frames ready.")
      }
    }
  }

  fun regenerateSingleScene(sceneId: Int) {
    val state = _videoState.value
    val scene = state.scenes.find { it.id == sceneId } ?: return
    if (scene.isGenerating) return

    viewModelScope.launch {
      _videoState.update { s ->
        s.copy(
          scenes =
            s.scenes.map {
              if (it.id == sceneId) it.copy(isGenerating = true, errorMessage = null) else it
            }
        )
      }
      val seed = (System.currentTimeMillis() % 90000).toInt() + 10
      val target = pollinations.sceneImageFile(sceneId, seed)
      val result =
        pollinations.generateAndSaveBitmap(
          prompt = scene.lineText,
          width = state.aspectRatio.width,
          height = state.aspectRatio.height,
          seed = seed,
          targetFile = target,
        )
      result.fold(
        onSuccess = { path ->
          _videoState.update { s ->
            s.copy(
              scenes =
                s.scenes.map {
                  if (it.id == sceneId) it.copy(imagePath = path, isGenerating = false) else it
                }
            )
          }
          refreshCacheStats()
        },
        onFailure = { err ->
          _videoState.update { s ->
            s.copy(
              scenes =
                s.scenes.map {
                  if (it.id == sceneId) {
                    it.copy(isGenerating = false, errorMessage = err.message ?: "Failed")
                  } else {
                    it
                  }
                }
            )
          }
        },
      )
    }
  }

  fun toggleVideoPreviewPlayback() {
    if (_videoState.value.isPlayingPreview) {
      stopVideoPreview()
      return
    }
    val scenes = _videoState.value.scenes
    if (scenes.isEmpty()) {
      _snackbarEvents.tryEmit("Add script lines to preview voiceover slideshow.")
      return
    }

    playbackJob?.cancel()
    playbackJob =
      viewModelScope.launch {
        _videoState.update { it.copy(isPlayingPreview = true, currentPreviewSceneIndex = 0) }
        for (index in scenes.indices) {
          if (!isActive) break
          val stateSnapshot = _videoState.value
          _videoState.update { it.copy(currentPreviewSceneIndex = index) }

          var speechFinished = false
          ttsManager.speak(
            text = scenes[index].lineText,
            localeTag = stateSnapshot.voiceLanguage.localeTag,
            rate = stateSnapshot.speechRate,
            onDone = { speechFinished = true },
          )

          val minDurationMs = (stateSnapshot.secondsPerScene * 1000L).toLong()
          var elapsed = 0L
          while (isActive && (elapsed < minDurationMs || (!speechFinished && elapsed < 9000L))) {
            delay(150L)
            elapsed += 150L
          }
        }
        _videoState.update { it.copy(isPlayingPreview = false) }
      }
  }

  fun stopVideoPreview() {
    playbackJob?.cancel()
    playbackJob = null
    ttsManager.stop()
    _videoState.update { it.copy(isPlayingPreview = false) }
  }

  fun exportVideoMp4(saveToGallery: Boolean) {
    val state = _videoState.value
    if (state.isExportingVideo) return
    if (state.scenes.isEmpty()) {
      _snackbarEvents.tryEmit("Please enter at least one script line.")
      return
    }
    stopVideoPreview()

    viewModelScope.launch {
      _videoState.update { it.copy(isExportingVideo = true, exportProgress = 0f, errorMessage = null) }
      val exportRes =
        VideoRenderer.exportSlideshowMp4(
          context = getApplication(),
          scenes = state.scenes,
          aspectRatio = state.aspectRatio,
          secondsPerScene = state.secondsPerScene,
          onProgress = { progress ->
            _videoState.update { it.copy(exportProgress = progress) }
          },
        )
      exportRes.fold(
        onSuccess = { mp4File ->
          _videoState.update {
            it.copy(
              isExportingVideo = false,
              exportProgress = 1f,
              lastExportedVideoPath = mp4File.absolutePath,
            )
          }
          refreshCacheStats()
          if (saveToGallery) {
            val saved = MediaExporter.saveVideoToGallery(getApplication(), mp4File)
            saved.fold(
              onSuccess = {
                _snackbarEvents.tryEmit("MP4 saved to Movies/QuickPost Studio (zero watermark)!")
              },
              onFailure = { err ->
                _snackbarEvents.tryEmit("Video rendered, gallery save failed: ${err.message}")
              },
            )
          } else {
            val shareRes = MediaExporter.shareVideo(getApplication(), mp4File)
            shareRes.onFailure { _snackbarEvents.tryEmit("Share failed: ${it.message}") }
          }
        },
        onFailure = { err ->
          _videoState.update {
            it.copy(
              isExportingVideo = false,
              exportProgress = 0f,
              errorMessage = err.message ?: "Video encoding failed on this device.",
            )
          }
        },
      )
    }
  }

  private fun persistVideo() {
    val snapshot = _videoState.value
    viewModelScope.launch { prefsRepo.saveVideoDraft(snapshot) }
  }

  // -------------------- Creator Kit --------------------

  fun applyKitSample(language: SampleLanguage) {
    val topic = PlatformKitGenerator.defaultTopicFor(language)
    val generated = PlatformKitGenerator.generate(topic, language)
    _kitState.value = generated
    persistKit()
  }

  fun updateKitTopic(topic: String) {
    _kitState.update { it.copy(topic = topic) }
    persistKit()
  }

  fun updateKitLanguage(language: SampleLanguage) {
    _kitState.update { it.copy(language = language) }
    persistKit()
  }

  fun regenerateCreatorKit() {
    val current = _kitState.value
    _kitState.value = PlatformKitGenerator.generate(current.topic, current.language)
    persistKit()
    _snackbarEvents.tryEmit("Creator Kit updated!")
  }

  fun updateKitYoutubeTitle(value: String) {
    _kitState.update { it.copy(youtubeTitle = value) }
    persistKit()
  }

  fun updateKitYoutubeDescription(value: String) {
    _kitState.update { it.copy(youtubeDescription = value) }
    persistKit()
  }

  fun updateKitInstagramCaption(value: String) {
    _kitState.update { it.copy(instagramCaption = value) }
    persistKit()
  }

  fun updateKitHashtags(value: String) {
    _kitState.update { it.copy(hashtags = value) }
    persistKit()
  }

  private fun persistKit() {
    val snapshot = _kitState.value
    viewModelScope.launch { prefsRepo.saveKitDraft(snapshot) }
  }

  // -------------------- Settings & Privacy --------------------

  fun setThemePreference(theme: ThemePreference) {
    _settingsState.update { it.copy(themePreference = theme) }
    viewModelScope.launch { prefsRepo.saveTheme(theme) }
  }

  fun updateFeedbackDraft(text: String) {
    _settingsState.update { it.copy(feedbackDraft = text) }
  }

  fun saveFeedbackLocally() {
    val clean = InputSanitizer.sanitizeText(_settingsState.value.feedbackDraft, maxLength = 600)
    if (clean.isBlank()) {
      _snackbarEvents.tryEmit("Write a short note before saving feedback.")
      return
    }
    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    val entry = "[$stamp] $clean"
    viewModelScope.launch {
      prefsRepo.addFeedbackEntry(entry)
      val updatedList = (listOf(entry) + _settingsState.value.savedFeedbackHistory).distinct()
      _settingsState.update {
        it.copy(feedbackDraft = "", savedFeedbackHistory = updatedList)
      }
      _snackbarEvents.tryEmit("Feedback saved locally on your device.")
    }
  }

  fun sendFeedbackViaEmail() {
    val clean = InputSanitizer.sanitizeText(_settingsState.value.feedbackDraft, maxLength = 600)
    val body =
      clean.ifBlank { "Feedback for QuickPost Studio:" }
    val intent =
      Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_SUBJECT, "QuickPost Studio Feedback")
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching {
      getApplication<Application>().startActivity(intent)
    }.onFailure {
      _snackbarEvents.tryEmit("No email app found. You can save feedback locally instead.")
    }
  }

  fun shareFeedbackViaApps() {
    val clean = InputSanitizer.sanitizeText(_settingsState.value.feedbackDraft, maxLength = 600)
    if (clean.isBlank()) {
      _snackbarEvents.tryEmit("Write your feedback first to share.")
      return
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "QuickPost Studio Feedback:\n$clean")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val chooser =
      Intent.createChooser(intent, "Send Feedback").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { getApplication<Application>().startActivity(chooser) }
  }

  fun clearAllLocalData() {
    stopVideoPreview()
    viewModelScope.launch {
      prefsRepo.clearAllLocalData()
      _photoBgBitmap.value?.recycle()
      _photoBgBitmap.value = null
      _photoState.value = PhotoStudioState()
      _videoState.value = syncScenesWithScript(VideoStudioState())
      _kitState.value =
        PlatformKitGenerator.generate(
          PlatformKitGenerator.defaultTopicFor(SampleLanguage.ENGLISH),
          SampleLanguage.ENGLISH,
        )
      _settingsState.update {
        it.copy(
          themePreference = ThemePreference.SYSTEM,
          feedbackDraft = "",
          savedFeedbackHistory = emptyList(),
          localCacheBytes = 0L,
        )
      }
      _snackbarEvents.tryEmit("All local drafts, cached media, and settings cleared.")
    }
  }

  fun notifyMessage(msg: String) {
    _snackbarEvents.tryEmit(msg)
  }

  private fun refreshCacheStats() {
    viewModelScope.launch {
      val bytes = prefsRepo.calculateLocalStorageBytes()
      _settingsState.update { it.copy(localCacheBytes = bytes) }
    }
  }

  override fun onCleared() {
    super.onCleared()
    playbackJob?.cancel()
    ttsManager.shutdown()
  }
}
