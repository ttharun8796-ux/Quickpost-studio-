package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SettingsState
import com.example.model.ThemePreference
import com.example.ui.components.StudioSectionCard

@Composable
fun SettingsScreen(
  state: SettingsState,
  onThemeChange: (ThemePreference) -> Unit,
  onFeedbackChange: (String) -> Unit,
  onSaveFeedbackLocal: () -> Unit,
  onSendFeedbackEmail: () -> Unit,
  onShareFeedback: () -> Unit,
  onClearAllLocalData: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showClearConfirm by remember { mutableStateOf(false) }

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Theme & Appearance
    StudioSectionCard(
      title = "Appearance",
      subtitle = "Clean light & dark modes built for outdoor farm & studio lighting",
      icon = Icons.Filled.Palette,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ThemePreference.entries.forEach { pref ->
          FilterChip(
            selected = state.themePreference == pref,
            onClick = { onThemeChange(pref) },
            modifier = Modifier.weight(1f).testTag("settings_theme_${pref.name.lowercase()}"),
            label = { Text(pref.label) },
          )
        }
      }
    }

    // 2. Feedback Box
    StudioSectionCard(
      title = "Creator Feedback",
      subtitle = "Save suggestions locally or send via Email / WhatsApp",
      icon = Icons.Filled.Feedback,
    ) {
      OutlinedTextField(
        value = state.feedbackDraft,
        onValueChange = onFeedbackChange,
        label = { Text("Your feedback or feature request (Telugu / हिन्दी / EN)") },
        placeholder = { Text("Tell us what template, language, or export feature helps you most...") },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("settings_feedback_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onSaveFeedbackLocal,
          modifier = Modifier.weight(1f).testTag("settings_feedback_save_button"),
        ) {
          Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save")
        }

        OutlinedButton(
          onClick = onSendFeedbackEmail,
          modifier = Modifier.weight(1f).testTag("settings_feedback_email_button"),
        ) {
          Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Email")
        }

        OutlinedButton(
          onClick = onShareFeedback,
          modifier = Modifier.weight(1f).testTag("settings_feedback_share_button"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Share")
        }
      }

      if (state.savedFeedbackHistory.isNotEmpty()) {
        Text(
          text = "Saved Feedback Notes (${state.savedFeedbackHistory.size})",
          style = MaterialTheme.typography.labelLarge,
        )
        state.savedFeedbackHistory.take(4).forEach { note ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = note,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }

    // 3. Privacy & Clear Local Data
    StudioSectionCard(
      title = "Privacy & Local Storage",
      subtitle = "All drafts stay strictly on your device • Zero tracking • Zero ads",
      icon = Icons.Filled.Security,
    ) {
      val formattedSize = formatBytes(state.localCacheBytes)
      Text(
        text = "Cached scenes, preview artwork & temp exports: $formattedSize",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text =
          "Only your sanitized image prompts are sent over HTTPS to Pollinations.ai when you tap Generate. No personal keys, accounts, or analytics leave your phone.",
        style = MaterialTheme.typography.bodyMedium,
      )

      Button(
        onClick = { showClearConfirm = true },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        modifier = Modifier.fillMaxWidth().testTag("settings_clear_data_button"),
      ) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Clear All Local Data")
      }
    }

    // 4. Uninstall App Info Card
    StudioSectionCard(
      title = "Uninstall & Removal Guide",
      subtitle = "How to remove QuickPost Studio anytime",
      icon = Icons.Filled.PhoneAndroid,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "From Android Home Screen or App Drawer:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text =
              "1. Touch and hold the QuickPost Studio icon on your Home Screen or App Drawer.\n" +
                "2. Tap 'App info' (or drag to 'Uninstall' at the top).\n" +
                "3. Tap 'Uninstall' and confirm.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "From Android System Settings:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text =
              "Open Settings → Apps → See all apps → QuickPost Studio → Tap 'Uninstall'. (Saved photos in Pictures/QuickPost Studio and videos in Movies/QuickPost Studio remain safe in your Gallery.)",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear All Local Data?") },
      text = {
        Text(
          "This resets all Photo, Video, and Creator Kit drafts, deletes cached scene images and feedback notes, and restores default settings. Exported gallery photos/videos will not be deleted."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showClearConfirm = false
            onClearAllLocalData()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("settings_confirm_clear_button"),
        ) {
          Text("Clear Everything")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

private fun formatBytes(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format("%.1f KB", kb)
  val mb = kb / 1024.0
  return String.format("%.2f MB", mb)
}
