package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.media.PhotoCanvasRenderer
import com.example.model.ExportImageFormat
import com.example.model.OverlayPosition
import com.example.model.PhotoAspectRatio
import com.example.model.PhotoStudioState
import com.example.model.SampleLanguage
import com.example.ui.components.SampleLanguageChips
import com.example.ui.components.StudioSectionCard
import kotlin.math.roundToInt

private val TextColorPalette =
  listOf(
    0xFFFFFFFFL to "White",
    0xFFFFD54FL to "Warm Gold",
    0xFF64FFDAL to "Mint",
    0xFF40C4FFL to "Sky Blue",
    0xFFFF8A65L to "Coral",
    0xFF1A1F1CL to "Dark Charcoal",
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoStudioScreen(
  state: PhotoStudioState,
  backgroundBitmap: Bitmap?,
  onSelectSample: (SampleLanguage) -> Unit,
  onPromptChange: (String) -> Unit,
  onMainTitleChange: (String) -> Unit,
  onSubtitleChange: (String) -> Unit,
  onBadgeChange: (String) -> Unit,
  onAspectRatioChange: (PhotoAspectRatio) -> Unit,
  onFontSizeChange: (Float) -> Unit,
  onTextColorChange: (Long) -> Unit,
  onShadowToggle: (Boolean) -> Unit,
  onScrimChange: (Float) -> Unit,
  onPositionSelect: (OverlayPosition) -> Unit,
  onDragY: (Float) -> Unit,
  onDragEnd: () -> Unit,
  onGenerateBackground: (Boolean) -> Unit,
  onSaveToGallery: (ExportImageFormat) -> Unit,
  onShare: (ExportImageFormat) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedExportFormat by remember { mutableStateOf(ExportImageFormat.PNG) }

  val previewBitmap =
    remember(
      backgroundBitmap,
      state.mainTitle,
      state.subtitle,
      state.channelBadge,
      state.aspectRatio,
      state.fontSizeSp,
      state.textColorArgb,
      state.shadowEnabled,
      state.scrimStrength,
      state.customYFraction,
    ) {
      PhotoCanvasRenderer.renderCompositeBitmap(
        state = state,
        backgroundBitmap = backgroundBitmap,
        scaleDownFactor = 0.55f,
      )
    }

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Live Interactive Canvas Preview
    StudioSectionCard(
      title = "Live Canvas Preview",
      subtitle = "Drag up/down on preview to adjust text placement • ${state.aspectRatio.platformHint}",
      icon = Icons.Filled.Image,
    ) {
      BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        val ratio = state.aspectRatio.width.toFloat() / state.aspectRatio.height.toFloat()
        val maxPreviewHeight = if (state.aspectRatio == PhotoAspectRatio.STORY_9_16) 360.dp else 260.dp

        Box(
          modifier =
            Modifier.then(
                if (state.aspectRatio == PhotoAspectRatio.STORY_9_16) {
                  Modifier.height(maxPreviewHeight).aspectRatio(ratio)
                } else {
                  Modifier.fillMaxWidth().aspectRatio(ratio)
                }
              )
              .clip(RoundedCornerShape(14.dp))
              .border(
                1.5.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(14.dp),
              )
              .pointerInput(state.aspectRatio) {
                detectVerticalDragGestures(
                  onDragEnd = { onDragEnd() },
                  onDragCancel = { onDragEnd() },
                ) { change, dragAmount ->
                  change.consume()
                  val heightPx = size.height.toFloat().coerceAtLeast(1f)
                  onDragY(dragAmount / heightPx)
                }
              }
              .testTag("photo_live_canvas"),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = previewBitmap.asImageBitmap(),
            contentDescription = "Rendered photo studio preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )

          if (state.isGeneratingImage) {
            Box(
              modifier =
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                Text(
                  text = "Generating AI artwork...",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                )
              }
            }
          }
        }
      }

      // Aspect Ratio Chips
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PhotoAspectRatio.entries.forEach { ratio ->
          FilterChip(
            selected = state.aspectRatio == ratio,
            onClick = { onAspectRatioChange(ratio) },
            modifier = Modifier.testTag("photo_ratio_${ratio.label.replace(":", "_")}"),
            label = { Text("${ratio.label} • ${ratio.platformHint}") },
          )
        }
      }
    }

    // 2. Multilingual Sample Tap + Prompt + AI Generation
    StudioSectionCard(
      title = "AI Background & Multilingual Text",
      subtitle = "Supports Telugu, Hindi, and English keyboards & copy-paste",
      icon = Icons.Filled.AutoAwesome,
    ) {
      SampleLanguageChips(
        label = "One-tap sample creator text:",
        onSelectLanguage = onSelectSample,
        tagPrefix = "photo",
      )

      OutlinedTextField(
        value = state.prompt,
        onValueChange = onPromptChange,
        label = { Text("AI Background Image Prompt") },
        placeholder = { Text("Describe the scene (e.g., sunny green farm, studio desk)...") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("photo_prompt_input"),
      )

      if (!state.errorMessage.isNullOrBlank()) {
        Text(
          text = state.errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { onGenerateBackground(false) },
          enabled = !state.isGeneratingImage,
          modifier = Modifier.weight(1f).testTag("photo_generate_button"),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (state.isGeneratingImage) "Generating..." else "Generate Photo")
        }

        FilledTonalButton(
          onClick = { onGenerateBackground(true) },
          enabled = !state.isGeneratingImage,
          modifier = Modifier.testTag("photo_variation_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = "New variation", modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Remix")
        }
      }
    }

    // 3. Overlay Text Fields
    StudioSectionCard(
      title = "Thumbnail & Post Titles",
      icon = Icons.Filled.TextFields,
    ) {
      OutlinedTextField(
        value = state.mainTitle,
        onValueChange = onMainTitleChange,
        label = { Text("Main Title (Telugu / हिन्दी / English)") },
        minLines = 1,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("photo_title_input"),
      )

      OutlinedTextField(
        value = state.subtitle,
        onValueChange = onSubtitleChange,
        label = { Text("Subtitle") },
        minLines = 1,
        maxLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("photo_subtitle_input"),
      )

      OutlinedTextField(
        value = state.channelBadge,
        onValueChange = onBadgeChange,
        label = { Text("Optional Channel / Farmer Name Badge") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("photo_badge_input"),
      )
    }

    // 4. Typography, Color & Position Controls
    StudioSectionCard(
      title = "Text Style & Position",
      icon = Icons.Filled.FormatSize,
    ) {
      Column {
        Text(
          text = "Font Size: ${state.fontSizeSp.roundToInt()} pt",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = state.fontSizeSp,
          onValueChange = onFontSizeChange,
          valueRange = 28f..84f,
          modifier = Modifier.testTag("photo_font_size_slider"),
        )
      }

      Column {
        Text(
          text = "Backdrop Contrast Scrim: ${(state.scrimStrength * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = state.scrimStrength,
          onValueChange = onScrimChange,
          valueRange = 0f..0.85f,
          modifier = Modifier.testTag("photo_scrim_slider"),
        )
      }

      Text(text = "Text Color", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TextColorPalette.forEach { (argb, name) ->
          val selected = state.textColorArgb == argb
          Box(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.outline,
                  shape = CircleShape,
                )
                .clickable { onTextColorChange(argb) }
                .semantics { contentDescription = "Select $name text color" }
                .testTag("photo_color_${name.lowercase().replace(" ", "_")}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Text Drop Shadow", style = MaterialTheme.typography.bodyLarge)
        Switch(
          checked = state.shadowEnabled,
          onCheckedChange = onShadowToggle,
          modifier = Modifier.testTag("photo_shadow_switch"),
        )
      }

      Text(text = "Quick Vertical Placement", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OverlayPosition.entries.forEach { pos ->
          FilterChip(
            selected = state.overlayPosition == pos,
            onClick = { onPositionSelect(pos) },
            modifier = Modifier.weight(1f).testTag("photo_pos_${pos.name.lowercase()}"),
            label = { Text(pos.label) },
          )
        }
      }
    }

    // 5. Instant Export & Web/Android Share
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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Instant Export (Zero Watermark)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExportImageFormat.entries.forEach { fmt ->
              FilterChip(
                selected = selectedExportFormat == fmt,
                onClick = { selectedExportFormat = fmt },
                modifier = Modifier.testTag("photo_format_${fmt.name.lowercase()}"),
                label = { Text(fmt.label) },
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { onSaveToGallery(selectedExportFormat) },
            enabled = !state.isExporting,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              ),
            modifier = Modifier.weight(1f).testTag("photo_save_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save ${selectedExportFormat.label}")
          }

          OutlinedButton(
            onClick = { onShare(selectedExportFormat) },
            enabled = !state.isExporting,
            modifier = Modifier.weight(1f).testTag("photo_share_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share")
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}
