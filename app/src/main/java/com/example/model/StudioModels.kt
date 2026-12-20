package com.example.model

enum class StudioTab(val label: String) {
  PHOTO("Photo"),
  VIDEO("Video"),
  KIT("Kit"),
  SETTINGS("Settings"),
}

enum class SampleLanguage(
  val displayName: String,
  val nativeLabel: String,
  val localeTag: String,
) {
  ENGLISH("English", "English", "en-IN"),
  TELUGU("Telugu", "తెలుగు", "te-IN"),
  HINDI("Hindi", "हिन्दी", "hi-IN"),
}

enum class PhotoAspectRatio(
  val label: String,
  val platformHint: String,
  val width: Int,
  val height: Int,
) {
  YOUTUBE_16_9("16:9", "YouTube Thumbnail", 1280, 720),
  INSTAGRAM_1_1("1:1", "Instagram Post", 1080, 1080),
  STORY_9_16("9:16", "WhatsApp Status / Story", 1080, 1920),
}

enum class VideoAspectRatio(
  val label: String,
  val platformHint: String,
  val width: Int,
  val height: Int,
) {
  SHORTS_9_16("9:16", "Shorts / Reels", 720, 1280),
  YOUTUBE_16_9("16:9", "YouTube Long", 1280, 720),
}

enum class OverlayPosition(val label: String, val yFraction: Float) {
  TOP("Top", 0.22f),
  CENTER("Center", 0.50f),
  BOTTOM("Bottom", 0.78f),
}

enum class ExportImageFormat(
  val label: String,
  val extension: String,
  val mimeType: String,
) {
  PNG("PNG", "png", "image/png"),
  JPG("JPG", "jpg", "image/jpeg"),
}

enum class ThemePreference(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

data class PhotoStudioState(
  val prompt: String = "Lush green rice paddy farm at golden sunrise in India, cinematic photography",
  val mainTitle: String = "ORGANIC FARMING GUIDE",
  val subtitle: String = "Higher Yield • Lower Cost",
  val channelBadge: String = "@QuickPostCreator",
  val aspectRatio: PhotoAspectRatio = PhotoAspectRatio.YOUTUBE_16_9,
  val fontSizeSp: Float = 56f,
  val textColorArgb: Long = 0xFFFFFFFF,
  val shadowEnabled: Boolean = true,
  val scrimStrength: Float = 0.45f,
  val overlayPosition: OverlayPosition = OverlayPosition.BOTTOM,
  val customYFraction: Float = OverlayPosition.BOTTOM.yFraction,
  val seed: Int = 42,
  val isGeneratingImage: Boolean = false,
  val isExporting: Boolean = false,
  val backgroundImagePath: String? = null,
  val errorMessage: String? = null,
)

data class VideoScene(
  val id: Int,
  val lineText: String,
  val imagePath: String? = null,
  val isGenerating: Boolean = false,
  val errorMessage: String? = null,
)

data class VideoStudioState(
  val scriptText: String =
    "Fresh green paddy field at sunrise in rural India\n" +
      "Farmer inspecting healthy organic rice crops closely\n" +
      "Natural compost fertilizer enriching dark fertile soil\n" +
      "Abundant golden harvest ready for market",
  val scenes: List<VideoScene> = emptyList(),
  val aspectRatio: VideoAspectRatio = VideoAspectRatio.SHORTS_9_16,
  val voiceLanguage: SampleLanguage = SampleLanguage.ENGLISH,
  val secondsPerScene: Float = 3.5f,
  val speechRate: Float = 1.0f,
  val isGeneratingScenes: Boolean = false,
  val generationProgressText: String? = null,
  val isPlayingPreview: Boolean = false,
  val currentPreviewSceneIndex: Int = 0,
  val isExportingVideo: Boolean = false,
  val exportProgress: Float = 0f,
  val lastExportedVideoPath: String? = null,
  val errorMessage: String? = null,
)

data class CreatorKitState(
  val topic: String = "Organic Paddy Farming Tips for Higher Yield",
  val language: SampleLanguage = SampleLanguage.ENGLISH,
  val youtubeTitle: String = "",
  val youtubeDescription: String = "",
  val instagramCaption: String = "",
  val hashtags: String = "",
)

data class SettingsState(
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
  val feedbackDraft: String = "",
  val savedFeedbackHistory: List<String> = emptyList(),
  val localCacheBytes: Long = 0L,
)
