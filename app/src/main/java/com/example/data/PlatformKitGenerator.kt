package com.example.data

import com.example.model.CreatorKitState
import com.example.model.SampleLanguage
import com.example.util.InputSanitizer

object PlatformKitGenerator {

  fun generate(rawTopic: String, language: SampleLanguage): CreatorKitState {
    val topic =
      InputSanitizer.sanitizeText(rawTopic, maxLength = 160, singleLine = true)
        .ifBlank { defaultTopicFor(language) }

    val (ytTitle, ytDesc, igCaption, hashtags) =
      when (language) {
        SampleLanguage.TELUGU -> generateTeluguKit(topic)
        SampleLanguage.HINDI -> generateHindiKit(topic)
        SampleLanguage.ENGLISH -> generateEnglishKit(topic)
      }

    return CreatorKitState(
      topic = topic,
      language = language,
      youtubeTitle = ytTitle,
      youtubeDescription = ytDesc,
      instagramCaption = igCaption,
      hashtags = hashtags,
    )
  }

  fun defaultTopicFor(language: SampleLanguage): String =
    when (language) {
      SampleLanguage.TELUGU -> "వరి సాగులో సేంద్రీయ ఎరువులతో అధిక దిగుబడి"
      SampleLanguage.HINDI -> "जैविक खेती से कम लागत में दोगुनी कमाई"
      SampleLanguage.ENGLISH -> "Organic Paddy Farming Tips for Higher Yield"
    }

  private data class KitTuple(
    val title: String,
    val desc: String,
    val caption: String,
    val tags: String,
  )

  private fun generateEnglishKit(topic: String): KitTuple {
    val title = "$topic | Complete Step-by-Step Guide".take(98)
    val desc =
      """
      Learn everything about: $topic
      
      In this video, we break down practical, field-tested steps for creators and farmers so you can get better results without expensive tools.
      
      Chapters:
      00:00 - Introduction & Key Goal
      00:30 - Step-by-Step Preparation
      01:45 - Best Practices & Mistake Avoidance
      03:00 - Final Results & Action Checklist
      
      Subscribe & share with fellow creators and farmers!
      """.trimIndent()

    val caption =
      """
      $topic — Save this post for later!
      
      Simple, practical steps anyone can apply right from their phone or field. Drop your questions in the comments below and share with someone who needs this today.
      """.trimIndent()

    val tags =
      "#QuickPostStudio #IndianFarmers #AgricultureIndia #YouTubeCreator #ReelsIndia #OrganicFarming #Kisan #Rythu #DigitalCreator #Shorts"

    return KitTuple(title, desc, caption, tags)
  }

  private fun generateTeluguKit(topic: String): KitTuple {
    val title = "$topic | పూర్తి వివరాలు & సులభమైన చిట్కాలు".take(98)
    val desc =
      """
      ఈ వీడియోలో "$topic" గురించి పూర్తి సమాచారం మరియు ఆచరణాత్మక చిట్కాలను తెలుసుకోండి.
      
      ముఖ్యాంశాలు:
      00:00 - పరిచయం
      00:30 - ముఖ్యమైన దశలు & జాగ్రత్తలు
      02:00 - అధిక లాభం పొందే విధానం
      
      వీడియో నచ్చితే లైక్ చేయండి, షేర్ చేయండి మరియు సబ్‌స్క్రైబ్ చేసుకోండి!
      """.trimIndent()

    val caption =
      """
      $topic — తప్పకుండా సేవ్ చేసుకోండి!
      
      రైతులు మరియు క్రియేటర్ల కోసం సులభమైన, ఉపయోగకరమైన సమాచారం. మీ అభిప్రాయాన్ని కామెంట్స్‌లో తెలియజేయండి!
      """.trimIndent()

    val tags =
      "#తెలుగురైతు #వ్యవసాయం #సేంద్రీయవ్యవసాయం #RythuBharosa #TeluguCreators #AndhraPradesh #Telangana #FarmingTips #ShortsTelugu #QuickPost"

    return KitTuple(title, desc, caption, tags)
  }

  private fun generateHindiKit(topic: String): KitTuple {
    val title = "$topic | पूरी जानकारी और आसान तरीके".take(98)
    val desc =
      """
      इस वीडियो में "$topic" के बारे में पूरी जानकारी और आसान तरीके जानें।
      
      मुख्य बिंदु:
      00:00 - परिचय
      00:30 - सही तरीका और जरूरी सावधानियाँ
      02:00 - बेहतर परिणाम और बचत के टिप्स
      
      अगर वीडियो पसंद आए तो लाइक, शेयर और सब्सक्राइब जरूर करें!
      """.trimIndent()

    val caption =
      """
      $topic — इस पोस्ट को सेव जरूर करें!
      
      किसानों और क्रिएटर्स के लिए बेहद आसान और उपयोगी जानकारी। कमेंट में अपना सवाल पूछें और दोस्तों के साथ शेयर करें।
      """.trimIndent()

    val tags =
      "#किसान #जैविकखेती #भारतीयकिसान #KisanIndia #HindiCreators #FarmingTips #AgricultureHindi #ReelsHindi #YouTubeShorts #QuickPost"

    return KitTuple(title, desc, caption, tags)
  }
}
