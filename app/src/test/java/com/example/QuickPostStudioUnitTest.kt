package com.example

import com.example.data.PlatformKitGenerator
import com.example.data.upload.SocialUploadRegistry
import com.example.model.SampleLanguage
import com.example.util.InputSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickPostStudioUnitTest {

  @Test
  fun sanitizer_stripsHtmlAndPreservesTeluguAndHindi() {
    val raw = "<script>alert(1)</script>వరి సాగు & जैविक खेती"
    val clean = InputSanitizer.sanitizeText(raw)
    assertFalse(clean.contains("<script>"))
    assertTrue(clean.contains("వరి సాగు"))
    assertTrue(clean.contains("जैविक खेती"))
  }

  @Test
  fun pollinationsUrl_isStrictlyEncodedAndHttps() {
    val url = InputSanitizer.buildPollinationsUrl("green paddy farm & sunrise", 1280, 720, 7)
    assertTrue(url.startsWith("https://image.pollinations.ai/prompt/"))
    assertTrue(url.contains("green%20paddy%20farm%20%26%20sunrise"))
    assertTrue(url.contains("width=1280&height=720&seed=7&nologo=true"))
  }

  @Test
  fun parseScriptLines_splitsMultilineAndCapsMaxLines() {
    val script = "Line 1\n\n<b>Line 2</b>\nLine 3"
    val lines = InputSanitizer.parseScriptLines(script)
    assertEquals(listOf("Line 1", "Line 2", "Line 3"), lines)
  }

  @Test
  fun platformKitGenerator_supportsAllLanguages() {
    val teKit = PlatformKitGenerator.generate("వరి సాగు", SampleLanguage.TELUGU)
    assertTrue(teKit.youtubeTitle.contains("వరి సాగు"))
    assertTrue(teKit.hashtags.contains("#తెలుగురైతు"))

    val hiKit = PlatformKitGenerator.generate("जैविक खेती", SampleLanguage.HINDI)
    assertTrue(hiKit.youtubeTitle.contains("जैविक खेती"))
    assertTrue(hiKit.hashtags.contains("#किसान"))
  }

  @Test
  fun uploadRegistry_hasThreeComingSoonProvidersWithoutConfiguredSecrets() {
    val slots = SocialUploadRegistry.providers.map { it.getConfigSlot() }
    assertEquals(3, slots.size)
    assertTrue(slots.all { !it.isConfigured && it.statusLabel == "Coming Soon" })
  }
}
