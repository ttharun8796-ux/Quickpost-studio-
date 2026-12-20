package com.example.data.upload

import java.io.File

/**
 * Modular interface hooks for future OAuth2 direct auto-upload integrations.
 * No API keys, client secrets, or tokens are embedded in this client build.
 */
enum class SocialPlatform(
  val displayName: String,
  val apiName: String,
  val requiredScopes: List<String>,
) {
  YOUTUBE(
    displayName = "YouTube",
    apiName = "YouTube Data API v3",
    requiredScopes = listOf("https://www.googleapis.com/auth/youtube.upload"),
  ),
  INSTAGRAM(
    displayName = "Instagram",
    apiName = "Instagram Graph API",
    requiredScopes = listOf("instagram_basic", "instagram_content_publish"),
  ),
  FACEBOOK(
    displayName = "Facebook",
    apiName = "Facebook Pages API",
    requiredScopes = listOf("pages_manage_posts", "pages_read_engagement"),
  ),
}

data class UploadPayload(
  val title: String,
  val description: String,
  val hashtags: String,
  val mediaFile: File?,
)

data class OAuthConfigSlot(
  val platform: SocialPlatform,
  val isConfigured: Boolean = false,
  val statusLabel: String = "Coming Soon",
  val integrationNote: String,
)

interface SocialUploadProvider {
  val platform: SocialPlatform
  fun getConfigSlot(): OAuthConfigSlot
  suspend fun publish(payload: UploadPayload): Result<String>
}

class ComingSoonUploadProvider(
  override val platform: SocialPlatform,
  private val note: String,
) : SocialUploadProvider {
  override fun getConfigSlot(): OAuthConfigSlot =
    OAuthConfigSlot(
      platform = platform,
      isConfigured = false,
      statusLabel = "Coming Soon",
      integrationNote = note,
    )

  override suspend fun publish(payload: UploadPayload): Result<String> =
    Result.failure(
      IllegalStateException(
        "${platform.displayName} Direct Auto-Upload is coming soon. Export media & copy your Creator Kit to post now."
      )
    )
}

object SocialUploadRegistry {
  val providers: List<SocialUploadProvider> =
    listOf(
      ComingSoonUploadProvider(
        platform = SocialPlatform.YOUTUBE,
        note = "Connect OAuth Client ID via YouTube Data API v3 for 1-tap Shorts & Thumbnail upload.",
      ),
      ComingSoonUploadProvider(
        platform = SocialPlatform.INSTAGRAM,
        note = "Connect Meta Business OAuth token via Instagram Graph API for Reels & Post publishing.",
      ),
      ComingSoonUploadProvider(
        platform = SocialPlatform.FACEBOOK,
        note = "Connect Facebook Pages API OAuth token for Page Reels & Photo scheduling.",
      ),
    )
}
