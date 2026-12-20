package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SampleLanguage
import com.example.model.VideoAspectRatio
import com.example.model.VideoScene
import com.example.model.VideoStudioState
import com.example.ui.components.SampleLanguageChips
import com.example.ui.components.StudioSectionCard
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoStudioScreen(
  state: VideoStudioState,
  onSelectSample: (SampleLanguage) -> Unit,
  onScriptChange: (String) -> Unit,
  onAspectRatioChange: (VideoAspectRatio) -> Unit,
  onVoiceLanguageChange: (SampleLanguage) -> Unit,
  onSecondsPerSceneChange: (Float) -> Unit,
  onSpeechRateChange: (Float) -> Unit,
  onGenerateAllScenes: () -> Unit,
  onRegenerateScene: (Int) -> Unit,
  onTogglePreview: () -> Unit,
  onExportMp4: (saveToGallery: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeScene = state.scenes.getOrNull(state.currentPreviewSceneIndex)
  val activeBitmap =
    remember(activeScene?.imagePath) {
      activeScene?.imagePath?.let { path ->
        val file = File(path)
        if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
      }
    }

  val zoomScale by
    animateFloatAsState(
      targetValue = if (state.isPlayingPreview) 1.07f else 1.0f,
      animationSpec = tween(durationMillis = 2500),
      label = "kenBurnsPreview",
    )

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Slideshow + Voiceover Preview Stage
    StudioSectionCard(
      title = "Video Preview & Voiceover",
      subtitle = "${state.aspectRatio.label} ${state.aspectRatio.platformHint} • ${state.scenes.size} scenes",
      icon = Icons.Filled.Movie,
    ) {
      val ratio = state.aspectRatio.width.toFloat() / state.aspectRatio.height.toFloat()
      val stageHeight = if (state.aspectRatio == VideoAspectRatio.SHORTS_9_16) 320.dp else 210.dp

      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
          modifier =
            Modifier.height(stageHeight)
              .aspectRatio(ratio)
              .clip(RoundedCornerShape(16.dp))
              .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
              .background(
                Brush.linearGradient(
                  listOf(Color(0xFF0E3D2E), Color(0xFF1F6E52), Color(0xFF7B3E17))
                )
              )
              .testTag("video_preview_stage"),
          contentAlignment = Alignment.Center,
        ) {
          if (activeBitmap != null) {
            Image(
              bitmap = activeBitmap.asImageBitmap(),
              contentDescription = "Current video scene preview",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxSize().graphicsLayer {
                  scaleX = zoomScale
                  scaleY = zoomScale
                },
            )
          }

          // Top scene badge
          if (state.scenes.isNotEmpty()) {
            Surface(
              color = Color.Black.copy(alpha = 0.6f),
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            ) {
              Text(
                text = "Scene ${state.currentPreviewSceneIndex + 1}/${state.scenes.size}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          // Burned-in caption preview banner
          if (activeScene != null) {
            Surface(
              color = Color(0xCC0A1611),
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
              Text(
                text = activeScene.lineText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
      }

      // Format Toggle + Voiceover Play Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        VideoAspectRatio.entries.forEach { aspect ->
          FilterChip(
            selected = state.aspectRatio == aspect,
            onClick = { onAspectRatioChange(aspect) },
            modifier = Modifier.testTag("video_ratio_${aspect.label.replace(":", "_")}"),
            label = { Text("${aspect.label} ${aspect.platformHint}") },
          )
        }
      }

      Button(
        onClick = onTogglePreview,
        enabled = state.scenes.isNotEmpty() && !state.isExportingVideo,
        modifier = Modifier.fillMaxWidth().testTag("video_preview_play_button"),
      ) {
        Icon(
          imageVector = if (state.isPlayingPreview) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          if (state.isPlayingPreview) "Stop Voiceover Preview"
          else "Play Slideshow + Voiceover"
        )
      }
    }

    // 2. Multi-Line Script Input
    StudioSectionCard(
      title = "Multi-Line Video Script",
      subtitle = "Each line becomes a scene image + burned-in caption (max 8 lines)",
      icon = Icons.Filled.AutoAwesome,
    ) {
      SampleLanguageChips(
        label = "One-tap sample script:",
        selectedLanguage = state.voiceLanguage,
        onSelectLanguage = onSelectSample,
        tagPrefix = "video",
      )

      OutlinedTextField(
        value = state.scriptText,
        onValueChange = onScriptChange,
        label = { Text("Type or paste script lines (Telugu / हिन्दी / English)") },
        placeholder = { Text("Line 1: Scene description...\nLine 2: Next scene...") },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth().testTag("video_script_input"),
      )

      if (!state.errorMessage.isNullOrBlank()) {
        Text(
          text = state.errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = onGenerateAllScenes,
        enabled = !state.isGeneratingScenes && state.scenes.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().testTag("video_generate_scenes_button"),
      ) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          state.generationProgressText ?: "Generate All Scene Images (${state.scenes.size})"
        )
      }

      if (state.isGeneratingScenes) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }
    }

    // 3. Scene Cards Breakdown
    if (state.scenes.isNotEmpty()) {
      StudioSectionCard(
        title = "Scene Breakdown (${state.scenes.size})",
        icon = Icons.Filled.VideoFile,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          state.scenes.forEach { scene ->
            SceneCardItem(scene = scene, onRegenerate = { onRegenerateScene(scene.id) })
          }
        }
      }
    }

    // 4. Voiceover & Timing Controls
    StudioSectionCard(
      title = "Voiceover & Pacing",
      icon = Icons.Filled.RecordVoiceOver,
    ) {
      Text(text = "Voiceover Language", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SampleLanguage.entries.forEach { lang ->
          FilterChip(
            selected = state.voiceLanguage == lang,
            onClick = { onVoiceLanguageChange(lang) },
            modifier = Modifier.testTag("video_voice_${lang.name.lowercase()}"),
            label = { Text(lang.nativeLabel) },
          )
        }
      }

      Column {
        Text(
          text = "Duration per scene: ${String.format("%.1f", state.secondsPerScene)} sec",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = state.secondsPerScene,
          onValueChange = onSecondsPerSceneChange,
          valueRange = 2.0f..6.5f,
          modifier = Modifier.testTag("video_duration_slider"),
        )
      }

      Column {
        Text(
          text = "Speech Speed: ${(state.speechRate * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = state.speechRate,
          onValueChange = onSpeechRateChange,
          valueRange = 0.75f..1.35f,
          modifier = Modifier.testTag("video_speed_slider"),
        )
      }
    }

    // 5. Export MP4 Section
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Render MP4 Video (Zero Watermark)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "Renders H.264 MP4 slideshow with Ken Burns zoom and burned-in captions on your device.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.isExportingVideo) {
          LinearProgressIndicator(
            progress = { state.exportProgress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
          )
          Text(
            text = "Rendering MP4: ${(state.exportProgress * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { onExportMp4(true) },
            enabled = !state.isExportingVideo && state.scenes.isNotEmpty(),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              ),
            modifier = Modifier.weight(1f).testTag("video_export_save_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save MP4")
          }

          OutlinedButton(
            onClick = { onExportMp4(false) },
            enabled = !state.isExportingVideo && state.scenes.isNotEmpty(),
            modifier = Modifier.weight(1f).testTag("video_export_share_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share MP4")
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun SceneCardItem(
  scene: VideoScene,
  onRegenerate: () -> Unit,
) {
  val thumb =
    remember(scene.imagePath) {
      scene.imagePath?.let { path ->
        val f = File(path)
        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
      }
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        if (thumb != null) {
          Image(
            bitmap = thumb.asImageBitmap(),
            contentDescription = "Scene ${scene.id + 1} thumbnail",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = "#${scene.id + 1}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        if (scene.isGenerating) {
          Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              strokeWidth = 2.dp,
              color = Color.White,
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Scene ${scene.id + 1}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = scene.lineText,
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (!scene.errorMessage.isNullOrBlank()) {
          Text(
            text = scene.errorMessage,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }

      IconButton(
        onClick = onRegenerate,
        enabled = !scene.isGenerating,
        modifier = Modifier.testTag("video_scene_regen_${scene.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = "Regenerate scene ${scene.id + 1}",
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
