package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.upload.OAuthConfigSlot
import com.example.data.upload.SocialUploadRegistry
import com.example.model.CreatorKitState
import com.example.model.SampleLanguage
import com.example.ui.components.SampleLanguageChips
import com.example.ui.components.StudioSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorKitScreen(
  state: CreatorKitState,
  onSelectSample: (SampleLanguage) -> Unit,
  onTopicChange: (String) -> Unit,
  onLanguageChange: (SampleLanguage) -> Unit,
  onGenerateKit: () -> Unit,
  onYoutubeTitleChange: (String) -> Unit,
  onYoutubeDescChange: (String) -> Unit,
  onIgCaptionChange: (String) -> Unit,
  onHashtagsChange: (String) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  var selectedSlotForInfo by remember { mutableStateOf<OAuthConfigSlot?>(null) }

  fun copyText(label: String, text: String) {
    clipboard.setText(AnnotatedString(text))
    onNotify("$label copied to clipboard!")
  }

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Topic Input & Generator
    StudioSectionCard(
      title = "Platform Ready Kit",
      subtitle = "Generate editable Titles, Descriptions, Captions & Hashtags",
      icon = Icons.Filled.AutoAwesome,
    ) {
      SampleLanguageChips(
        label = "One-tap sample topic:",
        selectedLanguage = state.language,
        onSelectLanguage = onSelectSample,
        tagPrefix = "kit",
      )

      OutlinedTextField(
        value = state.topic,
        onValueChange = onTopicChange,
        label = { Text("Video or Post Topic (Telugu / हिन्दी / English)") },
        placeholder = { Text("Enter your video or farming topic...") },
        minLines = 2,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("kit_topic_input"),
      )

      Text(text = "Output Language", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SampleLanguage.entries.forEach { lang ->
          FilterChip(
            selected = state.language == lang,
            onClick = { onLanguageChange(lang) },
            modifier = Modifier.testTag("kit_lang_${lang.name.lowercase()}"),
            label = { Text(lang.nativeLabel) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onGenerateKit,
          modifier = Modifier.weight(1f).testTag("kit_generate_button"),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Generate Kit")
        }

        OutlinedButton(
          onClick = {
            val all =
              buildString {
                appendLine(state.youtubeTitle)
                appendLine()
                appendLine(state.youtubeDescription)
                appendLine()
                appendLine(state.instagramCaption)
                appendLine()
                appendLine(state.hashtags)
              }
            copyText("Complete Creator Kit", all)
          },
          modifier = Modifier.testTag("kit_copy_all_button"),
        ) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Copy All")
        }
      }
    }

    // 2. Editable Platform Copy Fields
    StudioSectionCard(
      title = "YouTube Title & Description",
      icon = Icons.Filled.VideoLibrary,
    ) {
      OutlinedTextField(
        value = state.youtubeTitle,
        onValueChange = onYoutubeTitleChange,
        label = { Text("YouTube Title") },
        minLines = 1,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("kit_yt_title_input"),
      )
      OutlinedButton(
        onClick = { copyText("YouTube Title", state.youtubeTitle) },
        modifier = Modifier.align(Alignment.End).testTag("kit_copy_yt_title_button"),
      ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Title")
      }

      OutlinedTextField(
        value = state.youtubeDescription,
        onValueChange = onYoutubeDescChange,
        label = { Text("YouTube Description") },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth().testTag("kit_yt_desc_input"),
      )
      OutlinedButton(
        onClick = { copyText("YouTube Description", state.youtubeDescription) },
        modifier = Modifier.align(Alignment.End).testTag("kit_copy_yt_desc_button"),
      ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Description")
      }
    }

    StudioSectionCard(
      title = "Instagram / Facebook Caption & Tags",
      icon = Icons.Filled.Tag,
    ) {
      OutlinedTextField(
        value = state.instagramCaption,
        onValueChange = onIgCaptionChange,
        label = { Text("Instagram / Facebook Caption") },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth().testTag("kit_ig_caption_input"),
      )
      OutlinedButton(
        onClick = { copyText("Instagram Caption", state.instagramCaption) },
        modifier = Modifier.align(Alignment.End).testTag("kit_copy_ig_caption_button"),
      ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Caption")
      }

      OutlinedTextField(
        value = state.hashtags,
        onValueChange = onHashtagsChange,
        label = { Text("Telugu / Hindi / English Hashtags") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("kit_hashtags_input"),
      )
      OutlinedButton(
        onClick = { copyText("Hashtags", state.hashtags) },
        modifier = Modifier.align(Alignment.End).testTag("kit_copy_hashtags_button"),
      ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Hashtags")
      }
    }

    // 3. Direct Auto-Upload Ready Hooks (Coming Soon)
    StudioSectionCard(
      title = "Direct Auto-Upload",
      subtitle = "Modular OAuth2 hooks ready for future API connection",
      icon = Icons.Filled.CloudUpload,
    ) {
      SocialUploadRegistry.providers.forEach { provider ->
        val slot = provider.getConfigSlot()
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = slot.platform.displayName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(20.dp),
                ) {
                  Text(
                    text = slot.statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = slot.integrationNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            TextButton(
              onClick = { selectedSlotForInfo = slot },
              modifier = Modifier.testTag("kit_oauth_info_${slot.platform.name.lowercase()}"),
            ) {
              Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Specs")
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }

  selectedSlotForInfo?.let { slot ->
    AlertDialog(
      onDismissRequest = { selectedSlotForInfo = null },
      title = { Text("${slot.platform.displayName} Auto-Upload Hook") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Status: ${slot.statusLabel}",
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text("Target API: ${slot.platform.apiName}")
          Text("Required OAuth Scopes:\n• ${slot.platform.requiredScopes.joinToString("\n• ")}")
          Text(
            text =
              "No API keys or OAuth secrets are stored in this free client app. You can export your media and copy your Creator Kit to post immediately.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedSlotForInfo = null }) {
          Text("Got it")
        }
      },
    )
  }
}
