package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.StudioTab
import com.example.model.ThemePreference
import com.example.ui.components.StudioTopHeader
import com.example.ui.screens.CreatorKitScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.theme.QuickPostStudioTheme
import com.example.viewmodel.QuickPostViewModel

@Composable
fun QuickPostApp(viewModel: QuickPostViewModel) {
  val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
  val photoState by viewModel.photoState.collectAsStateWithLifecycle()
  val photoBgBitmap by viewModel.photoBgBitmap.collectAsStateWithLifecycle()
  val videoState by viewModel.videoState.collectAsStateWithLifecycle()
  val kitState by viewModel.kitState.collectAsStateWithLifecycle()
  val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(viewModel) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // Handle back button from secondary tabs to return cleanly to Photo Studio
  BackHandler(enabled = selectedTab != StudioTab.PHOTO) {
    viewModel.selectTab(StudioTab.PHOTO)
  }

  val isDarkActive =
    when (settingsState.themePreference) {
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  QuickPostStudioTheme(themePreference = settingsState.themePreference) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 680.dp

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!useRail) {
            NavigationBar {
              StudioTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { viewModel.selectTab(tab) },
                  modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                  icon = {
                    Icon(
                      imageVector = iconForTab(tab, selected),
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useRail) {
            NavigationRail(modifier = Modifier.fillMaxHeight()) {
              StudioTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { viewModel.selectTab(tab) },
                  modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                  icon = {
                    Icon(
                      imageVector = iconForTab(tab, selected),
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                )
              }
            }
          }

          Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            StudioTopHeader(
              isDarkActive = isDarkActive,
              onToggleTheme = {
                viewModel.setThemePreference(
                  if (isDarkActive) ThemePreference.LIGHT else ThemePreference.DARK
                )
              },
            )

            Box(
              modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 720.dp),
              contentAlignment = Alignment.TopCenter,
            ) {
              when (selectedTab) {
                StudioTab.PHOTO ->
                  PhotoStudioScreen(
                    state = photoState,
                    backgroundBitmap = photoBgBitmap,
                    onSelectSample = viewModel::applyPhotoSample,
                    onPromptChange = viewModel::updatePhotoPrompt,
                    onMainTitleChange = viewModel::updatePhotoMainTitle,
                    onSubtitleChange = viewModel::updatePhotoSubtitle,
                    onBadgeChange = viewModel::updatePhotoChannelBadge,
                    onAspectRatioChange = viewModel::updatePhotoAspectRatio,
                    onFontSizeChange = viewModel::updatePhotoFontSize,
                    onTextColorChange = viewModel::updatePhotoColor,
                    onShadowToggle = viewModel::togglePhotoShadow,
                    onScrimChange = viewModel::updatePhotoScrim,
                    onPositionSelect = viewModel::selectPhotoPosition,
                    onDragY = viewModel::dragPhotoYPosition,
                    onDragEnd = viewModel::commitPhotoDragPosition,
                    onGenerateBackground = viewModel::generatePhotoBackground,
                    onSaveToGallery = viewModel::exportPhotoToGallery,
                    onShare = viewModel::sharePhoto,
                  )

                StudioTab.VIDEO ->
                  VideoStudioScreen(
                    state = videoState,
                    onSelectSample = viewModel::applyVideoSample,
                    onScriptChange = viewModel::updateVideoScript,
                    onAspectRatioChange = viewModel::updateVideoAspectRatio,
                    onVoiceLanguageChange = viewModel::updateVideoLanguage,
                    onSecondsPerSceneChange = viewModel::updateVideoSecondsPerScene,
                    onSpeechRateChange = viewModel::updateVideoSpeechRate,
                    onGenerateAllScenes = viewModel::generateAllVideoScenes,
                    onRegenerateScene = viewModel::regenerateSingleScene,
                    onTogglePreview = viewModel::toggleVideoPreviewPlayback,
                    onExportMp4 = viewModel::exportVideoMp4,
                  )

                StudioTab.KIT ->
                  CreatorKitScreen(
                    state = kitState,
                    onSelectSample = viewModel::applyKitSample,
                    onTopicChange = viewModel::updateKitTopic,
                    onLanguageChange = viewModel::updateKitLanguage,
                    onGenerateKit = viewModel::regenerateCreatorKit,
                    onYoutubeTitleChange = viewModel::updateKitYoutubeTitle,
                    onYoutubeDescChange = viewModel::updateKitYoutubeDescription,
                    onIgCaptionChange = viewModel::updateKitInstagramCaption,
                    onHashtagsChange = viewModel::updateKitHashtags,
                    onNotify = viewModel::notifyMessage,
                  )

                StudioTab.SETTINGS ->
                  SettingsScreen(
                    state = settingsState,
                    onThemeChange = viewModel::setThemePreference,
                    onFeedbackChange = viewModel::updateFeedbackDraft,
                    onSaveFeedbackLocal = viewModel::saveFeedbackLocally,
                    onSendFeedbackEmail = viewModel::sendFeedbackViaEmail,
                    onShareFeedback = viewModel::shareFeedbackViaApps,
                    onClearAllLocalData = viewModel::clearAllLocalData,
                  )
              }
            }
          }
        }
      }
    }
  }
}

private fun iconForTab(tab: StudioTab, selected: Boolean) =
  when (tab) {
    StudioTab.PHOTO -> if (selected) Icons.Filled.Image else Icons.Outlined.Image
    StudioTab.VIDEO -> if (selected) Icons.Filled.Movie else Icons.Outlined.Movie
    StudioTab.KIT ->
      if (selected) Icons.Filled.AutoAwesomeMosaic else Icons.Outlined.AutoAwesomeMosaic
    StudioTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
  }
