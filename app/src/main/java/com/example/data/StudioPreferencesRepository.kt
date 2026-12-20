package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CreatorKitState
import com.example.model.OverlayPosition
import com.example.model.PhotoAspectRatio
import com.example.model.PhotoStudioState
import com.example.model.SampleLanguage
import com.example.model.ThemePreference
import com.example.model.VideoAspectRatio
import com.example.model.VideoStudioState
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "quickpost_studio_prefs")

class StudioPreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME = stringPreferencesKey("theme_preference")
    val PHOTO_PROMPT = stringPreferencesKey("photo_prompt")
    val PHOTO_TITLE = stringPreferencesKey("photo_title")
    val PHOTO_SUBTITLE = stringPreferencesKey("photo_subtitle")
    val PHOTO_BADGE = stringPreferencesKey("photo_badge")
    val PHOTO_ASPECT = stringPreferencesKey("photo_aspect")
    val PHOTO_FONT_SIZE = floatPreferencesKey("photo_font_size")
    val PHOTO_COLOR = longPreferencesKey("photo_color")
    val PHOTO_SHADOW = booleanPreferencesKey("photo_shadow")
    val PHOTO_SCRIM = floatPreferencesKey("photo_scrim")
    val PHOTO_POSITION = stringPreferencesKey("photo_position")
    val PHOTO_Y_FRACTION = floatPreferencesKey("photo_y_fraction")
    val PHOTO_SEED = intPreferencesKey("photo_seed")
    val PHOTO_BG_PATH = stringPreferencesKey("photo_bg_path")

    val VIDEO_SCRIPT = stringPreferencesKey("video_script")
    val VIDEO_ASPECT = stringPreferencesKey("video_aspect")
    val VIDEO_LANG = stringPreferencesKey("video_lang")
    val VIDEO_SECONDS = floatPreferencesKey("video_seconds")
    val VIDEO_RATE = floatPreferencesKey("video_rate")

    val KIT_TOPIC = stringPreferencesKey("kit_topic")
    val KIT_LANG = stringPreferencesKey("kit_lang")
    val KIT_YT_TITLE = stringPreferencesKey("kit_yt_title")
    val KIT_YT_DESC = stringPreferencesKey("kit_yt_desc")
    val KIT_IG_CAPTION = stringPreferencesKey("kit_ig_caption")
    val KIT_HASHTAGS = stringPreferencesKey("kit_hashtags")

    val FEEDBACK_HISTORY = stringSetPreferencesKey("feedback_history")
  }

  data class PersistedSnapshot(
    val themePreference: ThemePreference,
    val photoState: PhotoStudioState,
    val videoState: VideoStudioState,
    val kitState: CreatorKitState,
    val feedbackHistory: List<String>,
  )

  val snapshotFlow: Flow<PersistedSnapshot> =
    context.studioDataStore.data.map { prefs ->
      val theme =
        prefs[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
          ?: ThemePreference.SYSTEM

      val defaultPhoto = PhotoStudioState()
      val bgPath = prefs[Keys.PHOTO_BG_PATH]?.takeIf { File(it).exists() }
      val photoState =
        PhotoStudioState(
          prompt = prefs[Keys.PHOTO_PROMPT] ?: defaultPhoto.prompt,
          mainTitle = prefs[Keys.PHOTO_TITLE] ?: defaultPhoto.mainTitle,
          subtitle = prefs[Keys.PHOTO_SUBTITLE] ?: defaultPhoto.subtitle,
          channelBadge = prefs[Keys.PHOTO_BADGE] ?: defaultPhoto.channelBadge,
          aspectRatio =
            prefs[Keys.PHOTO_ASPECT]?.let {
              runCatching { PhotoAspectRatio.valueOf(it) }.getOrNull()
            } ?: defaultPhoto.aspectRatio,
          fontSizeSp = prefs[Keys.PHOTO_FONT_SIZE] ?: defaultPhoto.fontSizeSp,
          textColorArgb = prefs[Keys.PHOTO_COLOR] ?: defaultPhoto.textColorArgb,
          shadowEnabled = prefs[Keys.PHOTO_SHADOW] ?: defaultPhoto.shadowEnabled,
          scrimStrength = prefs[Keys.PHOTO_SCRIM] ?: defaultPhoto.scrimStrength,
          overlayPosition =
            prefs[Keys.PHOTO_POSITION]?.let {
              runCatching { OverlayPosition.valueOf(it) }.getOrNull()
            } ?: defaultPhoto.overlayPosition,
          customYFraction = prefs[Keys.PHOTO_Y_FRACTION] ?: defaultPhoto.customYFraction,
          seed = prefs[Keys.PHOTO_SEED] ?: defaultPhoto.seed,
          backgroundImagePath = bgPath,
        )

      val defaultVideo = VideoStudioState()
      val videoState =
        VideoStudioState(
          scriptText = prefs[Keys.VIDEO_SCRIPT] ?: defaultVideo.scriptText,
          aspectRatio =
            prefs[Keys.VIDEO_ASPECT]?.let {
              runCatching { VideoAspectRatio.valueOf(it) }.getOrNull()
            } ?: defaultVideo.aspectRatio,
          voiceLanguage =
            prefs[Keys.VIDEO_LANG]?.let { runCatching { SampleLanguage.valueOf(it) }.getOrNull() }
              ?: defaultVideo.voiceLanguage,
          secondsPerScene = prefs[Keys.VIDEO_SECONDS] ?: defaultVideo.secondsPerScene,
          speechRate = prefs[Keys.VIDEO_RATE] ?: defaultVideo.speechRate,
        )

      val defaultKit = CreatorKitState()
      val kitTopic = prefs[Keys.KIT_TOPIC] ?: defaultKit.topic
      val kitLang =
        prefs[Keys.KIT_LANG]?.let { runCatching { SampleLanguage.valueOf(it) }.getOrNull() }
          ?: defaultKit.language
      val generatedDefault = PlatformKitGenerator.generate(kitTopic, kitLang)

      val kitState =
        CreatorKitState(
          topic = kitTopic,
          language = kitLang,
          youtubeTitle = prefs[Keys.KIT_YT_TITLE] ?: generatedDefault.youtubeTitle,
          youtubeDescription = prefs[Keys.KIT_YT_DESC] ?: generatedDefault.youtubeDescription,
          instagramCaption = prefs[Keys.KIT_IG_CAPTION] ?: generatedDefault.instagramCaption,
          hashtags = prefs[Keys.KIT_HASHTAGS] ?: generatedDefault.hashtags,
        )

      val feedback = (prefs[Keys.FEEDBACK_HISTORY] ?: emptySet()).sortedDescending()

      PersistedSnapshot(
        themePreference = theme,
        photoState = photoState,
        videoState = videoState,
        kitState = kitState,
        feedbackHistory = feedback,
      )
    }

  suspend fun saveTheme(theme: ThemePreference) {
    context.studioDataStore.edit { it[Keys.THEME] = theme.name }
  }

  suspend fun savePhotoDraft(state: PhotoStudioState) {
    context.studioDataStore.edit { prefs ->
      prefs[Keys.PHOTO_PROMPT] = state.prompt
      prefs[Keys.PHOTO_TITLE] = state.mainTitle
      prefs[Keys.PHOTO_SUBTITLE] = state.subtitle
      prefs[Keys.PHOTO_BADGE] = state.channelBadge
      prefs[Keys.PHOTO_ASPECT] = state.aspectRatio.name
      prefs[Keys.PHOTO_FONT_SIZE] = state.fontSizeSp
      prefs[Keys.PHOTO_COLOR] = state.textColorArgb
      prefs[Keys.PHOTO_SHADOW] = state.shadowEnabled
      prefs[Keys.PHOTO_SCRIM] = state.scrimStrength
      prefs[Keys.PHOTO_POSITION] = state.overlayPosition.name
      prefs[Keys.PHOTO_Y_FRACTION] = state.customYFraction
      prefs[Keys.PHOTO_SEED] = state.seed
      if (state.backgroundImagePath != null) {
        prefs[Keys.PHOTO_BG_PATH] = state.backgroundImagePath
      } else {
        prefs.remove(Keys.PHOTO_BG_PATH)
      }
    }
  }

  suspend fun saveVideoDraft(state: VideoStudioState) {
    context.studioDataStore.edit { prefs ->
      prefs[Keys.VIDEO_SCRIPT] = state.scriptText
      prefs[Keys.VIDEO_ASPECT] = state.aspectRatio.name
      prefs[Keys.VIDEO_LANG] = state.voiceLanguage.name
      prefs[Keys.VIDEO_SECONDS] = state.secondsPerScene
      prefs[Keys.VIDEO_RATE] = state.speechRate
    }
  }

  suspend fun saveKitDraft(state: CreatorKitState) {
    context.studioDataStore.edit { prefs ->
      prefs[Keys.KIT_TOPIC] = state.topic
      prefs[Keys.KIT_LANG] = state.language.name
      prefs[Keys.KIT_YT_TITLE] = state.youtubeTitle
      prefs[Keys.KIT_YT_DESC] = state.youtubeDescription
      prefs[Keys.KIT_IG_CAPTION] = state.instagramCaption
      prefs[Keys.KIT_HASHTAGS] = state.hashtags
    }
  }

  suspend fun addFeedbackEntry(entry: String) {
    context.studioDataStore.edit { prefs ->
      val existing = prefs[Keys.FEEDBACK_HISTORY] ?: emptySet()
      prefs[Keys.FEEDBACK_HISTORY] = (existing + entry).take(15).toSet()
    }
  }

  suspend fun clearAllLocalData() {
    context.studioDataStore.edit { it.clear() }
    File(context.filesDir, "photo_bg.png").delete()
    File(context.filesDir, "video_scenes").deleteRecursively()
    File(context.filesDir, "exports").deleteRecursively()
    File(context.cacheDir, "shared").deleteRecursively()
  }

  fun calculateLocalStorageBytes(): Long {
    var total = 0L
    val targets =
      listOf(
        File(context.filesDir, "photo_bg.png"),
        File(context.filesDir, "video_scenes"),
        File(context.filesDir, "exports"),
        File(context.cacheDir, "shared"),
      )
    targets.forEach { target ->
      if (target.isFile) {
        total += target.length()
      } else if (target.isDirectory) {
        target.walkTopDown().filter { it.isFile }.forEach { total += it.length() }
      }
    }
    return total
  }
}
