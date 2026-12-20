package com.example.util

import java.net.URLEncoder

object InputSanitizer {

  private const val POLLINATIONS_BASE = "https://image.pollinations.ai/prompt/"
  private val UNSAFE_TAG_REGEX = Regex("<[^>]*>")
  private val SCRIPT_SCHEME_REGEX = Regex("(?i)(javascript|data|vbscript)\\s*:")
  private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}&&[^\n\r\t]]")

  /**
   * Sanitizes user-entered text across English, Telugu, and Hindi scripts.
   * Strips HTML tags, dangerous URI schemes, and control characters while
   * preserving valid Unicode characters and natural punctuation.
   */
  fun sanitizeText(raw: String, maxLength: Int = 500, singleLine: Boolean = false): String {
    var cleaned = raw
      .replace(CONTROL_CHARS_REGEX, "")
      .replace(UNSAFE_TAG_REGEX, "")
      .replace(SCRIPT_SCHEME_REGEX, "")
    if (singleLine) {
      cleaned = cleaned.replace('\n', ' ').replace('\r', ' ')
    }
    cleaned = cleaned.trim()
    return if (cleaned.length > maxLength) cleaned.take(maxLength) else cleaned
  }

  /**
   * Sanitizes and URL-encodes a prompt for Pollinations.ai.
   * Enforces HTTPS and exact trusted origin prefix.
   */
  fun buildPollinationsUrl(
    rawPrompt: String,
    width: Int,
    height: Int,
    seed: Int = 42,
  ): String {
    val safePrompt =
      sanitizeText(rawPrompt, maxLength = 350, singleLine = true)
        .ifBlank { "Lush green farmland at sunrise, photorealistic" }
    val safeWidth = width.coerceIn(256, 1920)
    val safeHeight = height.coerceIn(256, 1920)
    val safeSeed = seed.coerceAtLeast(1)

    val encoded = URLEncoder.encode(safePrompt, "UTF-8").replace("+", "%20")
    val url =
      "$POLLINATIONS_BASE$encoded?width=$safeWidth&height=$safeHeight&seed=$safeSeed&nologo=true"
    require(url.startsWith(POLLINATIONS_BASE)) {
      "Blocked untrusted image URL origin."
    }
    return url
  }

  fun parseScriptLines(rawScript: String, maxLines: Int = 8): List<String> {
    return rawScript
      .lines()
      .map { sanitizeText(it, maxLength = 240, singleLine = true) }
      .filter { it.isNotBlank() }
      .take(maxLines)
  }
}
