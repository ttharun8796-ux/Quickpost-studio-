/* QuickPost Studio — Responsive Zero-Build React 18 PWA
 * 100% client-side, zero ads, zero hardcoded secrets, zero innerHTML/dangerouslySetInnerHTML.
 */
(function () {
  "use strict";

  const { useState, useEffect, useRef, useMemo, useCallback } = React;
  const h = React.createElement;

  const STORAGE_KEY = "quickpost_studio_v1";
  const POLLINATIONS_BASE = "https://image.pollinations.ai/prompt/";
  const MAX_SCENES = 8;

  // ---------------- Security & Sanitization ----------------
  const UNSAFE_TAG_RE = /<[^>]*>/g;
  const SCRIPT_SCHEME_RE = /(javascript|data|vbscript)\s*:/gi;
  const CTRL_CHARS_RE = /[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g;

  function sanitizeText(raw, maxLength = 500, singleLine = false) {
    let cleaned = String(raw ?? "")
      .replace(CTRL_CHARS_RE, "")
      .replace(UNSAFE_TAG_RE, "")
      .replace(SCRIPT_SCHEME_RE, "");
    if (singleLine) {
      cleaned = cleaned.replace(/[\r\n]+/g, " ");
    }
    cleaned = cleaned.trim();
    return cleaned.length > maxLength ? cleaned.slice(0, maxLength) : cleaned;
  }

  function buildPollinationsUrl(rawPrompt, width, height, seed = 42) {
    const safePrompt =
      sanitizeText(rawPrompt, 350, true) ||
      "Lush green farmland at sunrise, photorealistic";
    const safeW = Math.min(1920, Math.max(256, Math.round(Number(width) || 1080)));
    const safeH = Math.min(1920, Math.max(256, Math.round(Number(height) || 1080)));
    const safeSeed = Math.max(1, Math.round(Number(seed) || 42));
    const encoded = encodeURIComponent(safePrompt);
    const url = `${POLLINATIONS_BASE}${encoded}?width=${safeW}&height=${safeH}&seed=${safeSeed}&nologo=true`;
    if (!url.startsWith(POLLINATIONS_BASE)) {
      throw new Error("Blocked untrusted image URL origin.");
    }
    return url;
  }

  function parseScriptLines(rawScript) {
    return String(rawScript ?? "")
      .split(/\r?\n/)
      .map((line) => sanitizeText(line, 240, true))
      .filter((line) => line.length > 0)
      .slice(0, MAX_SCENES);
  }

  function formatBytes(bytes) {
    if (bytes < 1024) return `${bytes} B`;
    const kb = bytes / 1024;
    if (kb < 1024) return `${kb.toFixed(1)} KB`;
    return `${(kb / 1024).toFixed(2)} MB`;
  }

  function getStorageBytes() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY) || "";
      return new Blob([raw]).size;
    } catch (_err) {
      return 0;
    }
  }

  // ---------------- Inline SVG Icon Library ----------------
  const ICON_PATHS = {
    photo: [
      "M21 19V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2Z",
      "M8.5 10a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3Z",
      "M21 15l-5-5L5 21",
    ],
    video: [
      "M23 7l-7 5 7 5V7Z",
      "M14 5H3a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2Z",
    ],
    kit: [
      "M12 3l1.9 5.8h6.1l-4.9 3.6 1.9 5.8-5-3.6-5 3.6 1.9-5.8-4.9-3.6h6.1L12 3Z",
    ],
    settings: [
      "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z",
      "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.09a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.09a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1Z",
    ],
    sun: [
      "M12 17a5 5 0 1 0 0-10 5 5 0 0 0 0 10Z",
      "M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42",
    ],
    moon: ["M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79Z"],
    sparkles: [
      "M12 3l1.6 4.4L18 9l-4.4 1.6L12 15l-1.6-4.4L6 9l4.4-1.6L12 3Z",
      "M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15Z",
    ],
    download: [
      "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
      "M7 10l5 5 5-5",
      "M12 15V3",
    ],
    share: [
      "M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8",
      "M16 6l-4-4-4 4",
      "M12 2v13",
    ],
    refresh: [
      "M23 4v6h-6",
      "M1 20v-6h6",
      "M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15",
    ],
    copy: [
      "M20 9h-9a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h9a2 2 0 0 0 2-2v-9a2 2 0 0 0-2-2Z",
      "M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1",
    ],
    play: ["M5 3l14 9-14 9V3Z"],
    pause: ["M6 4h4v16H6z", "M14 4h4v16h-4z"],
    trash: [
      "M3 6h18",
      "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
      "M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6",
    ],
    shield: ["M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z"],
    upload: [
      "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
      "M17 8l-5-5-5 5",
      "M12 3v12",
    ],
    translate: [
      "M5 8l6 6",
      "M4 14l6-6 2-3",
      "M2 5h12",
      "M7 2h1",
      "M22 22l-5-10-5 10",
      "M14 18h6",
    ],
    info: [
      "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z",
      "M12 16v-4",
      "M12 8h.01",
    ],
    phone: [
      "M17 2H7a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2Z",
      "M12 18h.01",
    ],
    install: [
      "M12 3v12",
      "M7 10l5 5 5-5",
      "M5 21h14",
    ],
    mail: [
      "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z",
      "M22 6l-10 7L2 6",
    ],
    type: ["M4 7V4h16v3", "M9 20h6", "M12 4v16"],
    cloud: [
      "M18 10h-1.26A8 8 0 1 0 9 20h9a5 5 0 0 0 0-10Z",
    ],
    palette: [
      "M12 2a10 10 0 1 0 0 20 1.8 1.8 0 0 0 1.3-3.1 1.6 1.6 0 0 1 1.2-2.7H17a5 5 0 0 0 5-5c0-5-4.5-9.2-10-9.2Z",
    ],
    feedback: [
      "M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10Z",
    ],
    mic: [
      "M12 1a3 3 0 0 0-3 3v8a3 3 0 0 0 6 0V4a3 3 0 0 0-3-3Z",
      "M19 10v2a7 7 0 0 1-14 0v-2",
      "M12 19v4",
      "M8 23h8",
    ],
  };

  function Icon({ name, size = 20 }) {
    const paths = ICON_PATHS[name] || ICON_PATHS.info;
    return h(
      "svg",
      {
        width: size,
        height: size,
        viewBox: "0 0 24 24",
        fill: "none",
        stroke: "currentColor",
        strokeWidth: 2,
        strokeLinecap: "round",
        strokeLinejoin: "round",
        "aria-hidden": "true",
      },
      paths.map((d, i) => h("path", { key: i, d }))
    );
  }

  // ---------------- Domain Constants & Defaults ----------------
  const TABS = [
    { id: "photo", label: "Photo", icon: "photo" },
    { id: "video", label: "Video", icon: "video" },
    { id: "kit", label: "Kit", icon: "kit" },
    { id: "settings", label: "Settings", icon: "settings" },
  ];

  const LANGUAGES = [
    { id: "ENGLISH", label: "English", locale: "en-IN" },
    { id: "TELUGU", label: "తెలుగు", locale: "te-IN" },
    { id: "HINDI", label: "हिन्दी", locale: "hi-IN" },
  ];

  const PHOTO_RATIOS = [
    { id: "16:9", label: "16:9", hint: "YouTube Thumbnail", width: 1280, height: 720 },
    { id: "1:1", label: "1:1", hint: "Instagram Post", width: 1080, height: 1080 },
    { id: "9:16", label: "9:16", hint: "WhatsApp Status / Story", width: 1080, height: 1920 },
  ];

  const VIDEO_RATIOS = [
    { id: "9:16", label: "9:16", hint: "Shorts / Reels", width: 720, height: 1280 },
    { id: "16:9", label: "16:9", hint: "YouTube Long", width: 1280, height: 720 },
  ];

  const OVERLAY_POSITIONS = [
    { id: "TOP", label: "Top", y: 0.22 },
    { id: "CENTER", label: "Center", y: 0.5 },
    { id: "BOTTOM", label: "Bottom", y: 0.78 },
  ];

  const TEXT_COLORS = [
    { hex: "#FFFFFF", name: "White" },
    { hex: "#FFD54F", name: "Warm Gold" },
    { hex: "#64FFDA", name: "Mint" },
    { hex: "#40C4FF", name: "Sky Blue" },
    { hex: "#FF8A65", name: "Coral" },
    { hex: "#1A1F1C", name: "Dark Charcoal" },
  ];

  const PHOTO_SAMPLES = {
    ENGLISH: {
      prompt: "Lush green rice paddy farm at golden sunrise in India, cinematic photography",
      mainTitle: "ORGANIC FARMING GUIDE",
      subtitle: "Higher Yield • Lower Cost",
      channelBadge: "@QuickPostCreator",
    },
    TELUGU: {
      prompt: "Fresh green paddy field at golden sunrise in Andhra Pradesh, realistic photography",
      mainTitle: "వరి సాగులో అధిక దిగుబడి",
      subtitle: "సేంద్రీయ ఎరువులతో 30% ఎక్కువ లాభం",
      channelBadge: "రైతు మిత్ర TV",
    },
    HINDI: {
      prompt: "Indian farmer smiling in lush green wheat farm during sunny morning, cinematic",
      mainTitle: "जैविक खेती के 5 आसान तरीके",
      subtitle: "कम लागत में दोगुनी कमाई",
      channelBadge: "किसान मित्र",
    },
  };

  const VIDEO_SAMPLES = {
    ENGLISH:
      "Fresh green paddy field at sunrise in rural India\n" +
      "Farmer inspecting healthy organic rice crops closely\n" +
      "Natural compost fertilizer enriching dark fertile soil\n" +
      "Abundant golden harvest ready for market",
    TELUGU:
      "తెలుగు రైతుల కోసం ఉదయాన్నే పచ్చని వరి పొలం\n" +
      "సేంద్రీయ ఎరువులతో ఆరోగ్యకరమైన పంట పెరుగుదల\n" +
      "తక్కువ ఖర్చుతో అధిక దిగుబడి మరియు లాభం\n" +
      "నేటి నుండే సహజ వ్యవసాయం ప్రారంభించండి",
    HINDI:
      "सुबह के समय हरा-भरा भारतीय किसान का खेत\n" +
      "जैविक खाद से फसल की स्वस्थ और तेज़ बढ़त\n" +
      "कम लागत में किसानों के लिए दोगुना मुनाफा\n" +
      "आज ही प्राकृतिक खेती की शुरुआत करें",
  };

  const SOCIAL_UPLOAD_HOOKS = [
    {
      id: "YOUTUBE",
      displayName: "YouTube",
      apiName: "YouTube Data API v3",
      statusLabel: "Coming Soon",
      note: "Connect OAuth Client ID via YouTube Data API v3 for 1-tap Shorts & Thumbnail upload.",
      scopes: ["https://www.googleapis.com/auth/youtube.upload"],
    },
    {
      id: "INSTAGRAM",
      displayName: "Instagram",
      apiName: "Instagram Graph API",
      statusLabel: "Coming Soon",
      note: "Connect Meta Business OAuth token via Instagram Graph API for Reels & Post publishing.",
      scopes: ["instagram_basic", "instagram_content_publish"],
    },
    {
      id: "FACEBOOK",
      displayName: "Facebook",
      apiName: "Facebook Pages API",
      statusLabel: "Coming Soon",
      note: "Connect Facebook Pages API OAuth token for Page Reels & Photo scheduling.",
      scopes: ["pages_manage_posts", "pages_read_engagement"],
    },
  ];

  // ---------------- Creator Kit Generator ----------------
  function defaultTopicFor(lang) {
    if (lang === "TELUGU") return "వరి సాగులో సేంద్రీయ ఎరువులతో అధిక దిగుబడి";
    if (lang === "HINDI") return "जैविक खेती से कम लागत में दोगुनी कमाई";
    return "Organic Paddy Farming Tips for Higher Yield";
  }

  function generatePlatformKit(rawTopic, lang) {
    const topic = sanitizeText(rawTopic, 160, true) || defaultTopicFor(lang);
    if (lang === "TELUGU") {
      return {
        topic,
        language: lang,
        youtubeTitle: `${topic} | పూర్తి వివరాలు & సులభమైన చిట్కాలు`.slice(0, 98),
        youtubeDescription:
          `ఈ వీడియోలో "${topic}" గురించి పూర్తి సమాచారం మరియు ఆచరణాత్మక చిట్కాలను తెలుసుకోండి.\n\n` +
          `ముఖ్యాంశాలు:\n00:00 - పరిచయం\n00:30 - ముఖ్యమైన దశలు & జాగ్రత్తలు\n02:00 - అధిక లాభం పొందే విధానం\n\n` +
          `వీడియో నచ్చితే లైక్ చేయండి, షేర్ చేయండి మరియు సబ్‌స్క్రైబ్ చేసుకోండి!`,
        instagramCaption:
          `${topic} — తప్పకుండా సేవ్ చేసుకోండి!\n\n` +
          `రైతులు మరియు క్రియేటర్ల కోసం సులభమైన, ఉపయోగకరమైన సమాచారం. మీ అభిప్రాయాన్ని కామెంట్స్‌లో తెలియజేయండి!`,
        hashtags:
          "#తెలుగురైతు #వ్యవసాయం #సేంద్రీయవ్యవసాయం #RythuBharosa #TeluguCreators #AndhraPradesh #Telangana #FarmingTips #ShortsTelugu #QuickPost",
      };
    }
    if (lang === "HINDI") {
      return {
        topic,
        language: lang,
        youtubeTitle: `${topic} | पूरी जानकारी और आसान तरीके`.slice(0, 98),
        youtubeDescription:
          `इस वीडियो में "${topic}" के बारे में पूरी जानकारी और आसान तरीके जानें।\n\n` +
          `मुख्य बिंदु:\n00:00 - परिचय\n00:30 - सही तरीका और जरूरी सावधानियाँ\n02:00 - बेहतर परिणाम और बचत के टिप्स\n\n` +
          `अगर वीडियो पसंद आए तो लाइक, शेयर और सब्सक्राइब जरूर करें!`,
        instagramCaption:
          `${topic} — इस पोस्ट को सेव जरूर करें!\n\n` +
          `किसानों और क्रिएटर्स के लिए बेहद आसान और उपयोगी जानकारी। कमेंट में अपना सवाल पूछें और दोस्तों के साथ शेयर करें।`,
        hashtags:
          "#किसान #जैविकखेती #भारतीयकिसान #KisanIndia #HindiCreators #FarmingTips #AgricultureHindi #ReelsHindi #YouTubeShorts #QuickPost",
      };
    }
    return {
      topic,
      language: lang,
      youtubeTitle: `${topic} | Complete Step-by-Step Guide`.slice(0, 98),
      youtubeDescription:
        `Learn everything about: ${topic}\n\n` +
        `In this video, we break down practical, field-tested steps for creators and farmers so you can get better results without expensive tools.\n\n` +
        `Chapters:\n00:00 - Introduction & Key Goal\n00:30 - Step-by-Step Preparation\n01:45 - Best Practices & Mistake Avoidance\n03:00 - Final Results & Action Checklist\n\n` +
        `Subscribe & share with fellow creators and farmers!`,
      instagramCaption:
        `${topic} — Save this post for later!\n\n` +
        `Simple, practical steps anyone can apply right from their phone or field. Drop your questions in the comments below and share with someone who needs this today.`,
      hashtags:
        "#QuickPostStudio #IndianFarmers #AgricultureIndia #YouTubeCreator #ReelsIndia #OrganicFarming #Kisan #Rythu #DigitalCreator #Shorts",
    };
  }

  function createDefaultState() {
    return {
      themePreference: "SYSTEM",
      photo: {
        prompt: PHOTO_SAMPLES.ENGLISH.prompt,
        mainTitle: PHOTO_SAMPLES.ENGLISH.mainTitle,
        subtitle: PHOTO_SAMPLES.ENGLISH.subtitle,
        channelBadge: PHOTO_SAMPLES.ENGLISH.channelBadge,
        ratioId: "16:9",
        fontSize: 56,
        textColor: "#FFFFFF",
        shadowEnabled: true,
        scrimStrength: 0.45,
        positionId: "BOTTOM",
        customY: 0.78,
        seed: 42,
        exportFormat: "PNG",
      },
      video: {
        scriptText: VIDEO_SAMPLES.ENGLISH,
        ratioId: "9:16",
        voiceLanguage: "ENGLISH",
        secondsPerScene: 3.5,
        speechRate: 1.0,
      },
      kit: generatePlatformKit(defaultTopicFor("ENGLISH"), "ENGLISH"),
      feedbackHistory: [],
    };
  }

  function loadPersistedState() {
    const defaults = createDefaultState();
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaults;
      const parsed = JSON.parse(raw);
      return {
        themePreference: ["SYSTEM", "LIGHT", "DARK"].includes(parsed.themePreference)
          ? parsed.themePreference
          : "SYSTEM",
        photo: { ...defaults.photo, ...(parsed.photo || {}) },
        video: { ...defaults.video, ...(parsed.video || {}) },
        kit: { ...defaults.kit, ...(parsed.kit || {}) },
        feedbackHistory: Array.isArray(parsed.feedbackHistory)
          ? parsed.feedbackHistory.slice(0, 15).map((x) => sanitizeText(x, 600))
          : [],
      };
    } catch (_err) {
      return defaults;
    }
  }

  // ---------------- Canvas Image & Text Helpers ----------------
  function drawCenterCroppedImage(ctx, img, w, h) {
    const iw = img.naturalWidth || img.width;
    const ih = img.naturalHeight || img.height;
    if (!iw || !ih) return;
    const scale = Math.max(w / iw, h / ih);
    const dw = iw * scale;
    const dh = ih * scale;
    const dx = (w - dw) / 2;
    const dy = (h - dh) / 2;
    ctx.drawImage(img, dx, dy, dw, dh);
  }

  function wrapCanvasText(ctx, text, maxWidth) {
    const paragraphs = String(text || "").split(/\r?\n/);
    const lines = [];
    for (const p of paragraphs) {
      const words = p.split(/\s+/).filter(Boolean);
      if (words.length === 0) continue;
      let current = words[0];
      for (let i = 1; i < words.length; i++) {
        const test = current + " " + words[i];
        if (ctx.measureText(test).width <= maxWidth) {
          current = test;
        } else {
          lines.push(current);
          current = words[i];
        }
      }
      lines.push(current);
    }
    return lines;
  }

  function drawRoundedRect(ctx, x, y, w, h, r) {
    const radius = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + radius, y);
    ctx.arcTo(x + w, y, x + w, y + h, radius);
    ctx.arcTo(x + w, y + h, x, y + h, radius);
    ctx.arcTo(x, y + h, x, y, radius);
    ctx.arcTo(x, y, x + w, y, radius);
    ctx.closePath();
  }

  function renderPhotoCanvas(canvas, photoState, bgImage) {
    const ratio = PHOTO_RATIOS.find((r) => r.id === photoState.ratioId) || PHOTO_RATIOS[0];
    const targetW = ratio.width;
    const targetH = ratio.height;
    if (canvas.width !== targetW || canvas.height !== targetH) {
      canvas.width = targetW;
      canvas.height = targetH;
    }

    const ctx = canvas.getContext("2d");
    ctx.clearRect(0, 0, targetW, targetH);

    // 1. Background image or rich emerald-to-saffron studio gradient
    if (bgImage) {
      drawCenterCroppedImage(ctx, bgImage, targetW, targetH);
    } else {
      const grad = ctx.createLinearGradient(0, 0, targetW, targetH);
      grad.addColorStop(0, "#0E3B2C");
      grad.addColorStop(0.58, "#175943");
      grad.addColorStop(1, "#8C4516");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, targetW, targetH);

      ctx.fillStyle = "rgba(255, 183, 77, 0.14)";
      ctx.beginPath();
      ctx.arc(targetW * 0.82, targetH * 0.22, targetW * 0.28, 0, Math.PI * 2);
      ctx.fill();
    }

    const yCenter = Math.min(0.88, Math.max(0.12, photoState.customY)) * targetH;

    // 2. Contrast scrim gradient band
    if (photoState.scrimStrength > 0.01) {
      const alpha = Math.min(0.9, photoState.scrimStrength) * 0.92;
      const halfBand = targetH * 0.34;
      const top = Math.max(0, yCenter - halfBand);
      const bottom = Math.min(targetH, yCenter + halfBand);
      const scrim = ctx.createLinearGradient(0, top, 0, bottom);
      scrim.addColorStop(0, "rgba(8, 12, 10, 0)");
      scrim.addColorStop(0.28, `rgba(8, 12, 10, ${alpha.toFixed(2)})`);
      scrim.addColorStop(0.72, `rgba(8, 12, 10, ${alpha.toFixed(2)})`);
      scrim.addColorStop(1, "rgba(8, 12, 10, 0)");
      ctx.fillStyle = scrim;
      ctx.fillRect(0, top, targetW, bottom - top);
    }

    const sidePad = targetW * 0.075;
    const maxTextW = Math.max(120, targetW - sidePad * 2);
    const scaleFactor = Math.min(1.4, Math.max(0.45, targetW / 1080));
    const fontFamily = '"Plus Jakarta Sans", "Noto Sans Telugu", "Noto Sans Devanagari", system-ui, sans-serif';

    // 3. Optional channel/farmer badge pill
    const badgeText = sanitizeText(photoState.channelBadge, 60, true);
    if (badgeText) {
      ctx.save();
      const fontSize = Math.round(28 * scaleFactor);
      ctx.font = `700 ${fontSize}px ${fontFamily}`;
      const textW = ctx.measureText(badgeText).width;
      const padH = 24 * scaleFactor;
      const padV = 12 * scaleFactor;
      const pillW = Math.min(targetW - sidePad * 2, textW + padH * 2);
      const pillH = fontSize + padV * 2;
      const pillX = sidePad;
      const pillY = sidePad * 0.75;

      if (photoState.shadowEnabled) {
        ctx.shadowColor = "rgba(0,0,0,0.4)";
        ctx.shadowBlur = 10 * scaleFactor;
        ctx.shadowOffsetY = 3 * scaleFactor;
      }
      ctx.fillStyle = "#F4A24B";
      drawRoundedRect(ctx, pillX, pillY, pillW, pillH, pillH / 2);
      ctx.fill();

      ctx.shadowColor = "transparent";
      ctx.fillStyle = "#102119";
      ctx.textAlign = "left";
      ctx.textBaseline = "middle";
      ctx.fillText(badgeText, pillX + padH, pillY + pillH / 2 + 1, pillW - padH * 2);
      ctx.restore();
    }

    // 4. Title & Subtitle
    const titleText = sanitizeText(photoState.mainTitle, 200);
    const subText = sanitizeText(photoState.subtitle, 200);

    const titleSize = Math.round(photoState.fontSize * 1.45 * scaleFactor);
    const titleLineH = Math.round(titleSize * 1.15);
    const subSize = Math.round(photoState.fontSize * 0.72 * scaleFactor);
    const subLineH = Math.round(subSize * 1.2);

    ctx.font = `700 ${titleSize}px ${fontFamily}`;
    const titleLines = titleText ? wrapCanvasText(ctx, titleText, maxTextW) : [];

    ctx.font = `700 ${subSize}px ${fontFamily}`;
    const subLines = subText ? wrapCanvasText(ctx, subText, maxTextW) : [];

    const gap = titleLines.length && subLines.length ? 16 * scaleFactor : 0;
    const totalH = titleLines.length * titleLineH + subLines.length * subLineH + gap;

    let drawY = yCenter - totalH / 2;
    drawY = Math.max(sidePad * 1.3, Math.min(targetH - totalH - sidePad * 0.6, drawY));

    ctx.textAlign = "center";
    ctx.textBaseline = "top";

    if (titleLines.length) {
      ctx.save();
      ctx.font = `700 ${titleSize}px ${fontFamily}`;
      ctx.fillStyle = photoState.textColor || "#FFFFFF";
      if (photoState.shadowEnabled) {
        ctx.shadowColor = "rgba(0,0,0,0.82)";
        ctx.shadowBlur = 14 * scaleFactor;
        ctx.shadowOffsetY = 4 * scaleFactor;
      }
      for (const line of titleLines) {
        ctx.fillText(line, targetW / 2, drawY);
        drawY += titleLineH;
      }
      ctx.restore();
      drawY += gap;
    }

    if (subLines.length) {
      ctx.save();
      ctx.font = `700 ${subSize}px ${fontFamily}`;
      ctx.fillStyle = "#F3F6F4";
      if (photoState.shadowEnabled) {
        ctx.shadowColor = "rgba(0,0,0,0.82)";
        ctx.shadowBlur = 10 * scaleFactor;
        ctx.shadowOffsetY = 3 * scaleFactor;
      }
      for (const line of subLines) {
        ctx.fillText(line, targetW / 2, drawY);
        drawY += subLineH;
      }
      ctx.restore();
    }
  }

  function renderVideoFrame(ctx, bgImage, caption, sceneIndex, progress, w, h) {
    const fallbackPalettes = [
      ["#0E3D2E", "#1F6E52"],
      ["#1D3557", "#457B9D"],
      ["#5F2C1D", "#B85C28"],
      ["#283618", "#606C38"],
    ];

    ctx.fillStyle = "#000000";
    ctx.fillRect(0, 0, w, h);

    if (bgImage) {
      const iw = bgImage.naturalWidth || bgImage.width;
      const ih = bgImage.naturalHeight || bgImage.height;
      const baseScale = Math.max(w / iw, h / ih);
      const kenBurns = 1.0 + 0.09 * Math.min(1, Math.max(0, progress));
      const scale = baseScale * kenBurns;
      const panDir = sceneIndex % 2 === 0 ? 1 : -1;
      const panX = w * 0.015 * progress * panDir;
      const dw = iw * scale;
      const dh = ih * scale;
      ctx.drawImage(bgImage, (w - dw) / 2 + panX, (h - dh) / 2, dw, dh);
    } else {
      const pal = fallbackPalettes[sceneIndex % fallbackPalettes.length];
      const grad = ctx.createLinearGradient(0, 0, w, h);
      grad.addColorStop(0, pal[0]);
      grad.addColorStop(1, pal[1]);
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);
    }

    // Bottom scrim for caption readability
    const scrim = ctx.createLinearGradient(0, h * 0.55, 0, h);
    scrim.addColorStop(0, "rgba(0,0,0,0)");
    scrim.addColorStop(1, "rgba(6,10,8,0.82)");
    ctx.fillStyle = scrim;
    ctx.fillRect(0, h * 0.55, w, h * 0.45);

    const clean = sanitizeText(caption, 240, true);
    if (clean) {
      const sidePad = w * 0.08;
      const maxTextW = Math.max(100, w - sidePad * 2);
      const sf = w / 720;
      const fontSize = Math.round(34 * sf);
      const lineH = Math.round(fontSize * 1.28);
      const fontFamily = '"Plus Jakarta Sans", "Noto Sans Telugu", "Noto Sans Devanagari", system-ui, sans-serif';
      ctx.font = `700 ${fontSize}px ${fontFamily}`;

      const lines = wrapCanvasText(ctx, clean, maxTextW);
      const textBlockH = lines.length * lineH;
      const padV = 18 * sf;
      const boxH = textBlockH + padV * 2;
      const boxY = Math.min(h * 0.93 - boxH, h * 0.82 - boxH / 2);

      ctx.fillStyle = "rgba(12, 23, 18, 0.72)";
      drawRoundedRect(ctx, sidePad * 0.65, boxY, w - sidePad * 1.3, boxH, 18 * sf);
      ctx.fill();

      ctx.save();
      ctx.fillStyle = "#FFFFFF";
      ctx.textAlign = "center";
      ctx.textBaseline = "top";
      ctx.shadowColor = "rgba(0,0,0,0.85)";
      ctx.shadowBlur = 8 * sf;
      ctx.shadowOffsetY = 2 * sf;
      let ty = boxY + padV;
      for (const line of lines) {
        ctx.fillText(line, w / 2, ty);
        ty += lineH;
      }
      ctx.restore();
    }
  }

  async function fetchPollinationsImage(prompt, width, height, seed) {
    const url = buildPollinationsUrl(prompt, width, height, seed);
    const response = await fetch(url, { mode: "cors", credentials: "omit" });
    if (!response.ok) {
      throw new Error(`Image server returned HTTP ${response.status}. Please try again.`);
    }
    const blob = await response.blob();
    if (!blob || blob.size === 0) {
      throw new Error("Received empty image from server.");
    }
    const objectUrl = URL.createObjectURL(blob);
    const img = await new Promise((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error("Could not decode generated image."));
      el.src = objectUrl;
    });
    return { img, objectUrl, blob };
  }

  // ---------------- Reusable UI Components ----------------
  function SectionCard({ title, subtitle, icon, subtle, children }) {
    return h(
      "section",
      { className: subtle ? "card card-subtle" : "card" },
      title &&
        h(
          "div",
          { className: "card-header" },
          icon && h("div", { className: "card-badge-icon" }, h(Icon, { name: icon, size: 18 })),
          h(
            "div",
            null,
            h("h2", { className: "card-title" }, title),
            subtitle && h("p", { className: "card-subtitle" }, subtitle)
          )
        ),
      children
    );
  }

  function SampleChips({ label, selectedId, onSelect }) {
    return h(
      "div",
      { className: "field-group" },
      h(
        "span",
        { className: "field-label", style: { display: "inline-flex", alignItems: "center", gap: 6 } },
        h(Icon, { name: "translate", size: 15 }),
        label
      ),
      h(
        "div",
        { className: "chip-row" },
        LANGUAGES.map((lang) =>
          h(
            "button",
            {
              key: lang.id,
              type: "button",
              className: selectedId === lang.id ? "chip chip-selected" : "chip",
              onClick: () => onSelect(lang.id),
            },
            lang.label
          )
        )
      )
    );
  }

  // ---------------- Photo Studio Screen ----------------
  function PhotoStudioView({ state, onChange, onNotify }) {
    const canvasRef = useRef(null);
    const dragRef = useRef({ active: false, lastY: 0 });
    const [bgImage, setBgImage] = useState(null);
    const [bgObjectUrl, setBgObjectUrl] = useState(null);
    const [isGenerating, setIsGenerating] = useState(false);
    const [isExporting, setIsExporting] = useState(false);
    const [errorMsg, setErrorMsg] = useState("");

    const ratio = PHOTO_RATIOS.find((r) => r.id === state.ratioId) || PHOTO_RATIOS[0];

    useEffect(() => {
      return () => {
        if (bgObjectUrl) URL.revokeObjectURL(bgObjectUrl);
      };
    }, [bgObjectUrl]);

    useEffect(() => {
      if (canvasRef.current) {
        renderPhotoCanvas(canvasRef.current, state, bgImage);
      }
    }, [state, bgImage]);

    function update(patch) {
      onChange({ ...state, ...patch });
    }

    function applySample(langId) {
      const sample = PHOTO_SAMPLES[langId] || PHOTO_SAMPLES.ENGLISH;
      setErrorMsg("");
      update({
        prompt: sample.prompt,
        mainTitle: sample.mainTitle,
        subtitle: sample.subtitle,
        channelBadge: sample.channelBadge,
      });
    }

    async function handleGenerate(remix) {
      if (isGenerating) return;
      const cleanPrompt = sanitizeText(state.prompt, 350, true);
      if (!cleanPrompt) {
        setErrorMsg("Please enter an image prompt first.");
        return;
      }
      const nextSeed = remix ? ((state.seed + 17) % 99999) + 1 : state.seed;
      setIsGenerating(true);
      setErrorMsg("");
      update({ seed: nextSeed });
      try {
        const res = await fetchPollinationsImage(cleanPrompt, ratio.width, ratio.height, nextSeed);
        if (bgObjectUrl) URL.revokeObjectURL(bgObjectUrl);
        setBgObjectUrl(res.objectUrl);
        setBgImage(res.img);
        onNotify("AI background generated!");
      } catch (err) {
        setErrorMsg(err.message || "Could not load image. Check your internet connection.");
      } finally {
        setIsGenerating(false);
      }
    }

    function handleLocalPhoto(e) {
      const file = e.target.files && e.target.files[0];
      if (!file) return;
      if (!file.type.startsWith("image/")) {
        setErrorMsg("Please choose a valid image file.");
        return;
      }
      setErrorMsg("");
      const url = URL.createObjectURL(file);
      const img = new Image();
      img.onload = () => {
        if (bgObjectUrl) URL.revokeObjectURL(bgObjectUrl);
        setBgObjectUrl(url);
        setBgImage(img);
        onNotify("Loaded your photo!");
      };
      img.onerror = () => {
        URL.revokeObjectURL(url);
        setErrorMsg("Could not read selected photo.");
      };
      img.src = url;
      e.target.value = "";
    }

    async function getExportBlob() {
      const canvas = canvasRef.current;
      if (!canvas) throw new Error("Canvas is not ready.");
      const isJpg = state.exportFormat === "JPG";
      const mime = isJpg ? "image/jpeg" : "image/png";
      const ext = isJpg ? "jpg" : "png";
      const blob = await new Promise((resolve, reject) => {
        canvas.toBlob(
          (b) => (b ? resolve(b) : reject(new Error("Could not export image."))),
          mime,
          0.95
        );
      });
      return { blob, mime, ext };
    }

    async function handleDownload() {
      if (isExporting) return;
      setIsExporting(true);
      try {
        const { blob, ext } = await getExportBlob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = `QuickPost_${Date.now()}.${ext}`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1500);
        onNotify(`Downloaded ${state.exportFormat} (zero watermark)!`);
      } catch (err) {
        onNotify(err.message || "Download failed.");
      } finally {
        setIsExporting(false);
      }
    }

    async function handleShare() {
      if (isExporting) return;
      setIsExporting(true);
      try {
        const { blob, mime, ext } = await getExportBlob();
        const file = new File([blob], `QuickPost.${ext}`, { type: mime });
        if (navigator.canShare && navigator.canShare({ files: [file] })) {
          await navigator.share({
            files: [file],
            title: "QuickPost Studio Creation",
          });
        } else if (navigator.share) {
          await navigator.share({
            title: "QuickPost Studio",
            text: sanitizeText(state.mainTitle, 140),
          });
        } else {
          onNotify("Direct Share isn't supported on this browser — use Download instead.");
        }
      } catch (err) {
        if (err && err.name !== "AbortError") {
          onNotify("Share cancelled or unavailable.");
        }
      } finally {
        setIsExporting(false);
      }
    }

    function onPointerDown(e) {
      dragRef.current = { active: true, lastY: e.clientY };
      try {
        e.currentTarget.setPointerCapture(e.pointerId);
      } catch (_err) {}
    }

    function onPointerMove(e) {
      if (!dragRef.current.active || !canvasRef.current) return;
      const rect = canvasRef.current.getBoundingClientRect();
      if (!rect.height) return;
      const deltaY = e.clientY - dragRef.current.lastY;
      dragRef.current.lastY = e.clientY;
      const nextY = Math.min(0.86, Math.max(0.14, state.customY + deltaY / rect.height));
      const nearest = nextY < 0.35 ? "TOP" : nextY > 0.65 ? "BOTTOM" : "CENTER";
      update({ customY: nextY, positionId: nearest });
    }

    function onPointerUp() {
      dragRef.current.active = false;
    }

    return h(
      React.Fragment,
      null,
      h(
        SectionCard,
        {
          title: "Live Canvas Preview",
          subtitle: `Drag up/down to position text • ${ratio.hint} (${ratio.width}×${ratio.height})`,
          icon: "photo",
        },
        h(
          "div",
          { className: "canvas-stage-wrap" },
          h(
            "div",
            {
              className: "canvas-frame",
              onPointerDown,
              onPointerMove,
              onPointerUp,
              onPointerCancel: onPointerUp,
              role: "img",
              "aria-label": "Interactive Photo Studio canvas preview",
            },
            h("canvas", { ref: canvasRef, className: "preview-canvas" }),
            h("div", { className: "drag-hint" }, "↕ Drag text"),
            isGenerating &&
              h(
                "div",
                { className: "canvas-overlay-loader" },
                h("div", { className: "spinner" }),
                h("span", null, "Generating AI artwork...")
              )
          )
        ),
        h(
          "div",
          { className: "chip-row" },
          PHOTO_RATIOS.map((r) =>
            h(
              "button",
              {
                key: r.id,
                type: "button",
                className: state.ratioId === r.id ? "chip chip-primary-selected" : "chip",
                onClick: () => update({ ratioId: r.id }),
              },
              `${r.label} • ${r.hint}`
            )
          )
        )
      ),
      h(
        SectionCard,
        {
          title: "AI Background & Multilingual Text",
          subtitle: "Supports Telugu, Hindi, and English keyboards & copy-paste",
          icon: "sparkles",
        },
        h(SampleChips, { label: "One-tap sample creator text:", onSelect: applySample }),
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label", htmlFor: "photo-prompt" }, "AI Background Image Prompt"),
          h("textarea", {
            id: "photo-prompt",
            className: "textarea-input",
            rows: 2,
            value: state.prompt,
            placeholder: "Describe the scene (e.g., sunny green farm, studio desk)...",
            onChange: (e) => {
              setErrorMsg("");
              update({ prompt: e.target.value });
            },
          })
        ),
        errorMsg && h("p", { className: "error-text" }, errorMsg),
        h(
          "div",
          { className: "btn-row" },
          h(
            "button",
            {
              type: "button",
              className: "btn btn-primary btn-flex",
              disabled: isGenerating,
              onClick: () => handleGenerate(false),
            },
            h(Icon, { name: "sparkles", size: 18 }),
            isGenerating ? "Generating..." : "Generate Photo"
          ),
          h(
            "button",
            {
              type: "button",
              className: "btn btn-tonal",
              disabled: isGenerating,
              onClick: () => handleGenerate(true),
            },
            h(Icon, { name: "refresh", size: 18 }),
            "Remix"
          ),
          h(
            "label",
            { className: "btn btn-outline file-upload-label" },
            h(Icon, { name: "upload", size: 18 }),
            "Upload Photo",
            h("input", {
              type: "file",
              accept: "image/*",
              className: "file-upload-input",
              onChange: handleLocalPhoto,
            })
          )
        )
      ),
      h(
        SectionCard,
        { title: "Thumbnail & Post Titles", icon: "type" },
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label", htmlFor: "photo-title" }, "Main Title (Telugu / हिन्दी / English)"),
          h("input", {
            id: "photo-title",
            type: "text",
            className: "text-input",
            value: state.mainTitle,
            onChange: (e) => update({ mainTitle: e.target.value }),
          })
        ),
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label", htmlFor: "photo-sub" }, "Subtitle"),
          h("input", {
            id: "photo-sub",
            type: "text",
            className: "text-input",
            value: state.subtitle,
            onChange: (e) => update({ subtitle: e.target.value }),
          })
        ),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label", htmlFor: "photo-badge" },
            "Optional Channel / Farmer Name Badge"
          ),
          h("input", {
            id: "photo-badge",
            type: "text",
            className: "text-input",
            value: state.channelBadge,
            onChange: (e) => update({ channelBadge: e.target.value }),
          })
        )
      ),
      h(
        SectionCard,
        { title: "Text Style & Position", icon: "palette" },
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label" }, `Font Size: ${Math.round(state.fontSize)} pt`),
          h("input", {
            type: "range",
            className: "slider-input",
            min: 28,
            max: 84,
            value: state.fontSize,
            onChange: (e) => update({ fontSize: Number(e.target.value) }),
          })
        ),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label" },
            `Backdrop Contrast Scrim: ${Math.round(state.scrimStrength * 100)}%`
          ),
          h("input", {
            type: "range",
            className: "slider-input",
            min: 0,
            max: 85,
            value: Math.round(state.scrimStrength * 100),
            onChange: (e) => update({ scrimStrength: Number(e.target.value) / 100 }),
          })
        ),
        h(
          "div",
          { className: "field-group" },
          h("span", { className: "field-label" }, "Text Color"),
          h(
            "div",
            { className: "swatch-row" },
            TEXT_COLORS.map((c) =>
              h("button", {
                key: c.hex,
                type: "button",
                className: state.textColor === c.hex ? "swatch-btn selected" : "swatch-btn",
                style: { backgroundColor: c.hex },
                "aria-label": `Select ${c.name} text color`,
                title: c.name,
                onClick: () => update({ textColor: c.hex }),
              })
            )
          )
        ),
        h(
          "div",
          { className: "switch-row" },
          h("span", null, "Text Drop Shadow"),
          h(
            "button",
            {
              type: "button",
              role: "switch",
              "aria-checked": state.shadowEnabled ? "true" : "false",
              className: "toggle-switch",
              onClick: () => update({ shadowEnabled: !state.shadowEnabled }),
            },
            h("span", { className: "toggle-thumb" })
          )
        ),
        h(
          "div",
          { className: "field-group" },
          h("span", { className: "field-label" }, "Quick Vertical Placement"),
          h(
            "div",
            { className: "chip-row" },
            OVERLAY_POSITIONS.map((p) =>
              h(
                "button",
                {
                  key: p.id,
                  type: "button",
                  className: state.positionId === p.id ? "chip chip-primary-selected" : "chip",
                  style: { flex: 1 },
                  onClick: () => update({ positionId: p.id, customY: p.y }),
                },
                p.label
              )
            )
          )
        )
      ),
      h(
        SectionCard,
        { subtle: true },
        h(
          "div",
          {
            style: {
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              flexWrap: "wrap",
              gap: 10,
            },
          },
          h("h3", { className: "card-title" }, "Instant Export (Zero Watermark)"),
          h(
            "div",
            { className: "chip-row" },
            ["PNG", "JPG"].map((fmt) =>
              h(
                "button",
                {
                  key: fmt,
                  type: "button",
                  className: state.exportFormat === fmt ? "chip chip-primary-selected" : "chip",
                  onClick: () => update({ exportFormat: fmt }),
                },
                fmt
              )
            )
          )
        ),
        h(
          "div",
          { className: "btn-row" },
          h(
            "button",
            {
              type: "button",
              className: "btn btn-secondary btn-flex",
              disabled: isExporting,
              onClick: handleDownload,
            },
            h(Icon, { name: "download", size: 18 }),
            `Save ${state.exportFormat}`
          ),
          h(
            "button",
            {
              type: "button",
              className: "btn btn-outline btn-flex",
              disabled: isExporting,
              onClick: handleShare,
            },
            h(Icon, { name: "share", size: 18 }),
            "Share"
          )
        )
      )
    );
  }

  // ---------------- Video Studio Screen ----------------
  function VideoStudioView({ state, onChange, onNotify }) {
    const canvasRef = useRef(null);
    const playTimerRef = useRef(null);
    const recorderCancelRef = useRef(false);

    const [sceneAssets, setSceneAssets] = useState({}); // lineText -> { img, objectUrl }
    const [generatingIds, setGeneratingIds] = useState({});
    const [genStatus, setGenStatus] = useState("");
    const [errorMsg, setErrorMsg] = useState("");

    const [isPlaying, setIsPlaying] = useState(false);
    const [activeIndex, setActiveIndex] = useState(0);
    const [isRecording, setIsRecording] = useState(false);
    const [recordProgress, setRecordProgress] = useState(0);
    const [lastVideoBlob, setLastVideoBlob] = useState(null);
    const [lastVideoExt, setLastVideoExt] = useState("webm");

    const ratio = VIDEO_RATIOS.find((r) => r.id === state.ratioId) || VIDEO_RATIOS[0];
    const lines = useMemo(() => parseScriptLines(state.scriptText), [state.scriptText]);
    const isBusyGenerating = genStatus.length > 0;

    function update(patch) {
      onChange({ ...state, ...patch });
    }

    useEffect(() => {
      return () => {
        if (playTimerRef.current) clearTimeout(playTimerRef.current);
        if ("speechSynthesis" in window) window.speechSynthesis.cancel();
      };
    }, []);

    useEffect(() => {
      if (activeIndex >= lines.length && lines.length > 0) {
        setActiveIndex(0);
      }
    }, [lines.length, activeIndex]);

    useEffect(() => {
      const canvas = canvasRef.current;
      if (!canvas) return;
      if (canvas.width !== ratio.width || canvas.height !== ratio.height) {
        canvas.width = ratio.width;
        canvas.height = ratio.height;
      }
      const ctx = canvas.getContext("2d");
      const currentLine = lines[activeIndex] || "";
      const asset = sceneAssets[currentLine];
      renderVideoFrame(ctx, asset ? asset.img : null, currentLine, activeIndex, isPlaying ? 0.65 : 0.12, ratio.width, ratio.height);
    }, [lines, activeIndex, sceneAssets, ratio, isPlaying]);

    function stopPlayback() {
      if (playTimerRef.current) clearTimeout(playTimerRef.current);
      playTimerRef.current = null;
      if ("speechSynthesis" in window) {
        window.speechSynthesis.cancel();
      }
      setIsPlaying(false);
    }

    function speakLine(text, onFinish) {
      if (!("speechSynthesis" in window)) {
        onFinish();
        return;
      }
      try {
        window.speechSynthesis.cancel();
        const langObj = LANGUAGES.find((l) => l.id === state.voiceLanguage) || LANGUAGES[0];
        const utter = new SpeechSynthesisUtterance(text);
        utter.lang = langObj.locale;
        utter.rate = Math.min(1.4, Math.max(0.7, state.speechRate));
        let done = false;
        const finish = () => {
          if (!done) {
            done = true;
            onFinish();
          }
        };
        utter.onend = finish;
        utter.onerror = finish;
        window.speechSynthesis.speak(utter);
      } catch (_err) {
        onFinish();
      }
    }

    function togglePreview() {
      if (isPlaying) {
        stopPlayback();
        return;
      }
      if (lines.length === 0) {
        onNotify("Type at least one script line to preview.");
        return;
      }
      setIsPlaying(true);
      let idx = 0;

      function runScene() {
        if (idx >= lines.length) {
          stopPlayback();
          return;
        }
        setActiveIndex(idx);
        const start = Date.now();
        const minMs = state.secondsPerScene * 1000;
        let speechDone = false;

        speakLine(lines[idx], () => {
          speechDone = true;
        });

        function checkNext() {
          const elapsed = Date.now() - start;
          if (elapsed >= minMs && (speechDone || elapsed >= 9000)) {
            idx += 1;
            runScene();
          } else {
            playTimerRef.current = setTimeout(checkNext, 160);
          }
        }
        playTimerRef.current = setTimeout(checkNext, 200);
      }
      runScene();
    }

    async function generateAllScenes() {
      if (isBusyGenerating || lines.length === 0) return;
      setErrorMsg("");
      let failures = 0;
      for (let i = 0; i < lines.length; i++) {
        const line = lines[i];
        setGenStatus(`Generating scene ${i + 1} of ${lines.length}...`);
        setGeneratingIds((prev) => ({ ...prev, [i]: true }));
        try {
          const seed = 100 + i * 31;
          const res = await fetchPollinationsImage(line, ratio.width, ratio.height, seed);
          setSceneAssets((prev) => ({ ...prev, [line]: res }));
        } catch (_err) {
          failures += 1;
        } finally {
          setGeneratingIds((prev) => ({ ...prev, [i]: false }));
        }
      }
      setGenStatus("");
      if (failures === 0) {
        onNotify(`All ${lines.length} scene images generated!`);
      } else {
        onNotify(`${failures} scene(s) failed to load; gradient frames ready.`);
      }
    }

    async function regenerateScene(idx, line) {
      if (generatingIds[idx]) return;
      setGeneratingIds((prev) => ({ ...prev, [idx]: true }));
      try {
        const seed = (Date.now() % 90000) + 10;
        const res = await fetchPollinationsImage(line, ratio.width, ratio.height, seed);
        setSceneAssets((prev) => ({ ...prev, [line]: res }));
        onNotify(`Scene ${idx + 1} refreshed!`);
      } catch (err) {
        onNotify(err.message || `Could not regenerate scene ${idx + 1}.`);
      } finally {
        setGeneratingIds((prev) => ({ ...prev, [idx]: false }));
      }
    }

    function pickMimeType() {
      if (typeof MediaRecorder === "undefined") return null;
      const candidates = [
        { mime: "video/mp4", ext: "mp4" },
        { mime: "video/webm;codecs=vp9", ext: "webm" },
        { mime: "video/webm;codecs=vp8", ext: "webm" },
        { mime: "video/webm", ext: "webm" },
      ];
      for (const c of candidates) {
        if (MediaRecorder.isTypeSupported && MediaRecorder.isTypeSupported(c.mime)) {
          return c;
        }
      }
      return { mime: "video/webm", ext: "webm" };
    }

    async function recordAndExport(shouldShare) {
      if (isRecording || lines.length === 0) return;
      stopPlayback();
      setErrorMsg("");

      const canvas = canvasRef.current;
      if (!canvas || !canvas.captureStream || typeof MediaRecorder === "undefined") {
        setErrorMsg("Video recording is not supported in this browser. Try Chrome or Safari on Android/Desktop.");
        return;
      }

      const format = pickMimeType();
      if (!format) {
        setErrorMsg("No supported video recorder format found on this browser.");
        return;
      }

      setIsRecording(true);
      setRecordProgress(0);
      recorderCancelRef.current = false;

      const fps = 24;
      const stream = canvas.captureStream(fps);
      const chunks = [];
      let recorder;

      try {
        recorder = new MediaRecorder(stream, { mimeType: format.mime, videoBitsPerSecond: 3000000 });
      } catch (_err) {
        recorder = new MediaRecorder(stream);
      }

      const donePromise = new Promise((resolve, reject) => {
        recorder.ondataavailable = (e) => {
          if (e.data && e.data.size > 0) chunks.push(e.data);
        };
        recorder.onstop = () => resolve(new Blob(chunks, { type: format.mime }));
        recorder.onerror = (e) => reject(e.error || new Error("Recording error."));
      });

      recorder.start(250);
      const ctx = canvas.getContext("2d");
      const msPerScene = Math.max(2000, state.secondsPerScene * 1000);
      const totalMs = lines.length * msPerScene;
      const startTime = performance.now();

      await new Promise((resolve) => {
        function tick(now) {
          if (recorderCancelRef.current) {
            resolve();
            return;
          }
          const elapsed = now - startTime;
          if (elapsed >= totalMs) {
            setRecordProgress(1);
            resolve();
            return;
          }
          const sceneIdx = Math.min(lines.length - 1, Math.floor(elapsed / msPerScene));
          const progressInScene = (elapsed - sceneIdx * msPerScene) / msPerScene;
          const line = lines[sceneIdx];
          const asset = sceneAssets[line];
          setActiveIndex(sceneIdx);
          renderVideoFrame(ctx, asset ? asset.img : null, line, sceneIdx, progressInScene, ratio.width, ratio.height);
          setRecordProgress(elapsed / totalMs);
          requestAnimationFrame(tick);
        }
        requestAnimationFrame(tick);
      });

      try {
        recorder.stop();
        const blob = await donePromise;
        setLastVideoBlob(blob);
        setLastVideoExt(format.ext);

        if (shouldShare) {
          const file = new File([blob], `QuickPost_Video.${format.ext}`, { type: format.mime });
          if (navigator.canShare && navigator.canShare({ files: [file] })) {
            await navigator.share({ files: [file], title: "QuickPost Studio Video" });
          } else {
            triggerDownload(blob, format.ext);
            onNotify(`Downloaded .${format.ext} (direct share unavailable on this browser).`);
          }
        } else {
          triggerDownload(blob, format.ext);
          onNotify(`Exported .${format.ext} video (zero watermark)!`);
        }
      } catch (err) {
        if (err && err.name !== "AbortError") {
          setErrorMsg(err.message || "Video export failed.");
        }
      } finally {
        stream.getTracks().forEach((t) => t.stop());
        setIsRecording(false);
      }
    }

    function triggerDownload(blob, ext) {
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `QuickPost_Video_${Date.now()}.${ext}`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 2000);
    }

    return h(
      React.Fragment,
      null,
      h(
        SectionCard,
        {
          title: "Video Preview & Voiceover",
          subtitle: `${ratio.label} ${ratio.hint} • ${lines.length} scene(s)`,
          icon: "video",
        },
        h(
          "div",
          { className: "canvas-stage-wrap" },
          h(
            "div",
            { className: "canvas-frame video-frame" },
            h("canvas", { ref: canvasRef, className: "preview-canvas" }),
            lines.length > 0 &&
              h("div", { className: "scene-badge" }, `Scene ${activeIndex + 1}/${lines.length}`)
          )
        ),
        h(
          "div",
          { className: "chip-row" },
          VIDEO_RATIOS.map((r) =>
            h(
              "button",
              {
                key: r.id,
                type: "button",
                className: state.ratioId === r.id ? "chip chip-primary-selected" : "chip",
                onClick: () => update({ ratioId: r.id }),
              },
              `${r.label} ${r.hint}`
            )
          )
        ),
        h(
          "button",
          {
            type: "button",
            className: "btn btn-primary",
            disabled: lines.length === 0 || isRecording,
            onClick: togglePreview,
          },
          h(Icon, { name: isPlaying ? "pause" : "play", size: 18 }),
          isPlaying ? "Stop Voiceover Preview" : "Play Slideshow + Voiceover"
        )
      ),
      h(
        SectionCard,
        {
          title: "Multi-Line Video Script",
          subtitle: "Each line becomes a scene image + burned-in caption (max 8 lines)",
          icon: "sparkles",
        },
        h(SampleChips, {
          label: "One-tap sample script:",
          selectedId: state.voiceLanguage,
          onSelect: (langId) => {
            setErrorMsg("");
            update({ scriptText: VIDEO_SAMPLES[langId] || VIDEO_SAMPLES.ENGLISH, voiceLanguage: langId });
          },
        }),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label", htmlFor: "video-script" },
            "Type or paste script lines (Telugu / हिन्दी / English)"
          ),
          h("textarea", {
            id: "video-script",
            className: "textarea-input",
            rows: 5,
            value: state.scriptText,
            placeholder: "Line 1: Scene description...\nLine 2: Next scene...",
            onChange: (e) => {
              setErrorMsg("");
              update({ scriptText: e.target.value });
            },
          })
        ),
        errorMsg && h("p", { className: "error-text" }, errorMsg),
        h(
          "button",
          {
            type: "button",
            className: "btn btn-primary",
            disabled: isBusyGenerating || lines.length === 0,
            onClick: generateAllScenes,
          },
          h(Icon, { name: "sparkles", size: 18 }),
          genStatus || `Generate All Scene Images (${lines.length})`
        ),
        isBusyGenerating &&
          h("div", { className: "progress-track" }, h("div", { className: "progress-fill progress-indeterminate" }))
      ),
      lines.length > 0 &&
        h(
          SectionCard,
          { title: `Scene Breakdown (${lines.length})`, icon: "video" },
          h(
            "div",
            { className: "scene-list" },
            lines.map((line, idx) => {
              const asset = sceneAssets[line];
              const isGen = !!generatingIds[idx];
              return h(
                "div",
                { key: `${idx}-${line}`, className: "scene-item" },
                h(
                  "div",
                  { className: "scene-thumb" },
                  asset
                    ? h("img", { src: asset.objectUrl, alt: `Scene ${idx + 1}` })
                    : h("span", null, `#${idx + 1}`),
                  isGen &&
                    h(
                      "div",
                      { className: "canvas-overlay-loader" },
                      h("div", { className: "spinner", style: { width: 20, height: 20 } })
                    )
                ),
                h(
                  "div",
                  { className: "scene-body" },
                  h("div", { className: "scene-index" }, `Scene ${idx + 1}`),
                  h("div", { className: "scene-line" }, line)
                ),
                h(
                  "button",
                  {
                    type: "button",
                    className: "icon-btn",
                    disabled: isGen || isBusyGenerating,
                    "aria-label": `Regenerate scene ${idx + 1}`,
                    onClick: () => regenerateScene(idx, line),
                  },
                  h(Icon, { name: "refresh", size: 18 })
                )
              );
            })
          )
        ),
      h(
        SectionCard,
        { title: "Voiceover & Pacing", icon: "mic" },
        h(
          "div",
          { className: "field-group" },
          h("span", { className: "field-label" }, "Voiceover Language (Web Speech API)"),
          h(
            "div",
            { className: "chip-row" },
            LANGUAGES.map((lang) =>
              h(
                "button",
                {
                  key: lang.id,
                  type: "button",
                  className: state.voiceLanguage === lang.id ? "chip chip-primary-selected" : "chip",
                  onClick: () => update({ voiceLanguage: lang.id }),
                },
                lang.label
              )
            )
          )
        ),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label" },
            `Duration per scene: ${Number(state.secondsPerScene).toFixed(1)} sec`
          ),
          h("input", {
            type: "range",
            className: "slider-input",
            min: 20,
            max: 65,
            value: Math.round(state.secondsPerScene * 10),
            onChange: (e) => update({ secondsPerScene: Number(e.target.value) / 10 }),
          })
        ),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label" },
            `Speech Speed: ${Math.round(state.speechRate * 100)}%`
          ),
          h("input", {
            type: "range",
            className: "slider-input",
            min: 75,
            max: 135,
            value: Math.round(state.speechRate * 100),
            onChange: (e) => update({ speechRate: Number(e.target.value) / 100 }),
          })
        )
      ),
      h(
        SectionCard,
        { subtle: true },
        h("h3", { className: "card-title" }, "Record & Download Video (Zero Watermark)"),
        h(
          "p",
          { className: "muted-text" },
          "Records your animated Ken Burns slideshow with burned-in captions using HTML5 Canvas + MediaRecorder directly in your browser (.webm / .mp4)."
        ),
        isRecording &&
          h(
            React.Fragment,
            null,
            h(
              "div",
              { className: "progress-track" },
              h("div", {
                className: "progress-fill",
                style: { width: `${Math.round(recordProgress * 100)}%` },
              })
            ),
            h("p", { className: "muted-text" }, `Recording video: ${Math.round(recordProgress * 100)}%`)
          ),
        h(
          "div",
          { className: "btn-row" },
          h(
            "button",
            {
              type: "button",
              className: "btn btn-secondary btn-flex",
              disabled: isRecording || lines.length === 0,
              onClick: () => recordAndExport(false),
            },
            h(Icon, { name: "download", size: 18 }),
            isRecording ? "Recording..." : "Download Video"
          ),
          h(
            "button",
            {
              type: "button",
              className: "btn btn-outline btn-flex",
              disabled: isRecording || lines.length === 0,
              onClick: () => recordAndExport(true),
            },
            h(Icon, { name: "share", size: 18 }),
            "Share Video"
          )
        ),
        lastVideoBlob &&
          !isRecording &&
          h(
            "p",
            { className: "muted-text" },
            `Last export ready: ${(lastVideoBlob.size / (1024 * 1024)).toFixed(2)} MB (.${lastVideoExt})`
          )
      )
    );
  }

  // ---------------- Creator Kit Screen ----------------
  function CreatorKitView({ state, onChange, onNotify }) {
    const [selectedHook, setSelectedHook] = useState(null);

    function update(patch) {
      onChange({ ...state, ...patch });
    }

    async function copyText(label, text) {
      try {
        await navigator.clipboard.writeText(text);
        onNotify(`${label} copied to clipboard!`);
      } catch (_err) {
        onNotify("Copy failed — select text manually to copy.");
      }
    }

    function copyAll() {
      const combined = [
        state.youtubeTitle,
        "",
        state.youtubeDescription,
        "",
        state.instagramCaption,
        "",
        state.hashtags,
      ].join("\n");
      copyText("Complete Creator Kit", combined);
    }

    return h(
      React.Fragment,
      null,
      h(
        SectionCard,
        {
          title: "Platform Ready Kit",
          subtitle: "Generate editable Titles, Descriptions, Captions & Hashtags",
          icon: "sparkles",
        },
        h(SampleChips, {
          label: "One-tap sample topic:",
          selectedId: state.language,
          onSelect: (langId) => onChange(generatePlatformKit(defaultTopicFor(langId), langId)),
        }),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label", htmlFor: "kit-topic" },
            "Video or Post Topic (Telugu / हिन्दी / English)"
          ),
          h("textarea", {
            id: "kit-topic",
            className: "textarea-input",
            rows: 2,
            value: state.topic,
            placeholder: "Enter your video or farming topic...",
            onChange: (e) => update({ topic: e.target.value }),
          })
        ),
        h(
          "div",
          { className: "btn-row" },
          h(
            "button",
            {
              type: "button",
              className: "btn btn-primary btn-flex",
              onClick: () => {
                onChange(generatePlatformKit(state.topic, state.language));
                onNotify("Creator Kit updated!");
              },
            },
            h(Icon, { name: "sparkles", size: 18 }),
            "Generate Kit"
          ),
          h(
            "button",
            { type: "button", className: "btn btn-outline", onClick: copyAll },
            h(Icon, { name: "copy", size: 18 }),
            "Copy All"
          )
        )
      ),
      h(
        SectionCard,
        { title: "YouTube Title & Description", icon: "video" },
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label", htmlFor: "kit-yt-title" }, "YouTube Title"),
          h("input", {
            id: "kit-yt-title",
            type: "text",
            className: "text-input",
            value: state.youtubeTitle,
            onChange: (e) => update({ youtubeTitle: e.target.value }),
          }),
          h(
            "div",
            { className: "align-end" },
            h(
              "button",
              {
                type: "button",
                className: "btn btn-outline btn-sm",
                onClick: () => copyText("YouTube Title", state.youtubeTitle),
              },
              h(Icon, { name: "copy", size: 15 }),
              "Copy Title"
            )
          )
        ),
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label", htmlFor: "kit-yt-desc" }, "YouTube Description"),
          h("textarea", {
            id: "kit-yt-desc",
            className: "textarea-input",
            rows: 5,
            value: state.youtubeDescription,
            onChange: (e) => update({ youtubeDescription: e.target.value }),
          }),
          h(
            "div",
            { className: "align-end" },
            h(
              "button",
              {
                type: "button",
                className: "btn btn-outline btn-sm",
                onClick: () => copyText("YouTube Description", state.youtubeDescription),
              },
              h(Icon, { name: "copy", size: 15 }),
              "Copy Description"
            )
          )
        )
      ),
      h(
        SectionCard,
        { title: "Instagram / Facebook Caption & Hashtags", icon: "type" },
        h(
          "div",
          { className: "field-group" },
          h("label", { className: "field-label", htmlFor: "kit-ig" }, "Instagram / Facebook Caption"),
          h("textarea", {
            id: "kit-ig",
            className: "textarea-input",
            rows: 3,
            value: state.instagramCaption,
            onChange: (e) => update({ instagramCaption: e.target.value }),
          }),
          h(
            "div",
            { className: "align-end" },
            h(
              "button",
              {
                type: "button",
                className: "btn btn-outline btn-sm",
                onClick: () => copyText("Instagram Caption", state.instagramCaption),
              },
              h(Icon, { name: "copy", size: 15 }),
              "Copy Caption"
            )
          )
        ),
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label", htmlFor: "kit-tags" },
            "Telugu / Hindi / English Hashtags"
          ),
          h("textarea", {
            id: "kit-tags",
            className: "textarea-input",
            rows: 2,
            value: state.hashtags,
            onChange: (e) => update({ hashtags: e.target.value }),
          }),
          h(
            "div",
            { className: "align-end" },
            h(
              "button",
              {
                type: "button",
                className: "btn btn-outline btn-sm",
                onClick: () => copyText("Hashtags", state.hashtags),
              },
              h(Icon, { name: "copy", size: 15 }),
              "Copy Hashtags"
            )
          )
        )
      ),
      h(
        SectionCard,
        {
          title: "Direct Auto-Upload",
          subtitle: "Modular OAuth2 hooks ready for future API connection",
          icon: "cloud",
        },
        SOCIAL_UPLOAD_HOOKS.map((hook) =>
          h(
            "div",
            { key: hook.id, className: "hook-card" },
            h(
              "div",
              { style: { flex: 1, minWidth: 0 } },
              h(
                "div",
                { style: { display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" } },
                h("strong", null, hook.displayName),
                h("span", { className: "pill" }, hook.statusLabel)
              ),
              h("p", { className: "muted-text", style: { marginTop: 4 } }, hook.note)
            ),
            h(
              "button",
              {
                type: "button",
                className: "btn btn-outline btn-sm",
                onClick: () => setSelectedHook(hook),
              },
              h(Icon, { name: "info", size: 15 }),
              "Specs"
            )
          )
        )
      ),
      selectedHook &&
        h(
          "div",
          {
            className: "modal-backdrop",
            onClick: () => setSelectedHook(null),
          },
          h(
            "div",
            {
              className: "modal-card",
              role: "dialog",
              "aria-modal": "true",
              onClick: (e) => e.stopPropagation(),
            },
            h("h3", { className: "modal-title" }, `${selectedHook.displayName} Auto-Upload Hook`),
            h(
              "p",
              { className: "muted-text" },
              `Status: ${selectedHook.statusLabel} • Target API: ${selectedHook.apiName}`
            ),
            h(
              "div",
              { className: "note-box" },
              h("strong", null, "Required OAuth Scopes:"),
              h("div", { style: { marginTop: 4 } }, selectedHook.scopes.join(", "))
            ),
            h(
              "p",
              { className: "muted-text" },
              "No API keys or OAuth secrets are stored in this free client app. Export your media and copy your Creator Kit to post immediately."
            ),
            h(
              "div",
              { className: "align-end" },
              h(
                "button",
                {
                  type: "button",
                  className: "btn btn-primary btn-sm",
                  onClick: () => setSelectedHook(null),
                },
                "Got it"
              )
            )
          )
        )
    );
  }

  // ---------------- Settings Screen ----------------
  function SettingsView({
    themePreference,
    feedbackHistory,
    onThemeChange,
    onSaveFeedback,
    onClearAllData,
    canInstallPwa,
    onInstallPwa,
    onNotify,
  }) {
    const [draft, setDraft] = useState("");
    const [showConfirm, setShowConfirm] = useState(false);
    const storageBytes = getStorageBytes();

    function handleSaveLocal() {
      const clean = sanitizeText(draft, 600);
      if (!clean) {
        onNotify("Write a short note before saving feedback.");
        return;
      }
      onSaveFeedback(clean);
      setDraft("");
    }

    function handleEmail() {
      const clean = sanitizeText(draft, 600) || "Feedback for QuickPost Studio:";
      const mailto = `mailto:?subject=${encodeURIComponent("QuickPost Studio Feedback")}&body=${encodeURIComponent(clean)}`;
      window.location.href = mailto;
    }

    async function handleWhatsAppOrShare() {
      const clean = sanitizeText(draft, 600);
      if (!clean) {
        onNotify("Write your feedback first to share.");
        return;
      }
      const text = `QuickPost Studio Feedback:\n${clean}`;
      if (navigator.share) {
        try {
          await navigator.share({ text });
          return;
        } catch (_err) {}
      }
      const waUrl = `https://wa.me/?text=${encodeURIComponent(text)}`;
      window.open(waUrl, "_blank", "noopener,noreferrer");
    }

    return h(
      React.Fragment,
      null,
      h(
        SectionCard,
        {
          title: "Install App (PWA)",
          subtitle: "Use QuickPost Studio full-screen from your Android home screen",
          icon: "install",
        },
        canInstallPwa
          ? h(
              "button",
              { type: "button", className: "btn btn-primary", onClick: onInstallPwa },
              h(Icon, { name: "install", size: 18 }),
              "Install QuickPost Studio"
            )
          : h(
              "p",
              { className: "muted-text" },
              "On Android Chrome: tap the 3-dot menu (⋮) → 'Add to Home screen' or 'Install app'. On iPhone Safari: tap Share → 'Add to Home Screen'."
            )
      ),
      h(
        SectionCard,
        {
          title: "Appearance",
          subtitle: "Clean light & dark modes built for outdoor farm & studio lighting",
          icon: "palette",
        },
        h(
          "div",
          { className: "chip-row" },
          ["SYSTEM", "LIGHT", "DARK"].map((mode) =>
            h(
              "button",
              {
                key: mode,
                type: "button",
                className: themePreference === mode ? "chip chip-primary-selected" : "chip",
                style: { flex: 1 },
                onClick: () => onThemeChange(mode),
              },
              mode === "SYSTEM" ? "System" : mode === "LIGHT" ? "Light" : "Dark"
            )
          )
        )
      ),
      h(
        SectionCard,
        {
          title: "Creator Feedback",
          subtitle: "Save suggestions locally or send via Email / WhatsApp",
          icon: "feedback",
        },
        h(
          "div",
          { className: "field-group" },
          h(
            "label",
            { className: "field-label", htmlFor: "feedback-box" },
            "Your feedback or feature request (Telugu / हिन्दी / EN)"
          ),
          h("textarea", {
            id: "feedback-box",
            className: "textarea-input",
            rows: 3,
            value: draft,
            placeholder: "Tell us what template, language, or export feature helps you most...",
            onChange: (e) => setDraft(e.target.value),
          })
        ),
        h(
          "div",
          { className: "btn-row" },
          h(
            "button",
            { type: "button", className: "btn btn-primary btn-flex", onClick: handleSaveLocal },
            "Save Locally"
          ),
          h(
            "button",
            { type: "button", className: "btn btn-outline", onClick: handleEmail },
            h(Icon, { name: "mail", size: 17 }),
            "Email"
          ),
          h(
            "button",
            { type: "button", className: "btn btn-outline", onClick: handleWhatsAppOrShare },
            h(Icon, { name: "share", size: 17 }),
            "WhatsApp"
          )
        ),
        feedbackHistory.length > 0 &&
          h(
            "div",
            { className: "field-group" },
            h("span", { className: "field-label" }, `Saved Notes (${feedbackHistory.length})`),
            feedbackHistory.slice(0, 5).map((note, i) =>
              h("div", { key: i, className: "note-box" }, note)
            )
          )
      ),
      h(
        SectionCard,
        {
          title: "Privacy & Local Storage",
          subtitle: "All drafts stay strictly in your browser • Zero tracking • Zero ads",
          icon: "shield",
        },
        h("p", { className: "muted-text" }, `Saved drafts & settings size: ${formatBytes(storageBytes)}`),
        h(
          "p",
          { className: "muted-text" },
          "Only your sanitized, URL-encoded image prompts are sent over HTTPS to Pollinations.ai when you tap Generate. No API keys, logins, or analytics exist in this app."
        ),
        h(
          "button",
          {
            type: "button",
            className: "btn btn-danger",
            onClick: () => setShowConfirm(true),
          },
          h(Icon, { name: "trash", size: 18 }),
          "Clear All Local Data"
        )
      ),
      h(
        SectionCard,
        {
          title: "Uninstall & Removal Guide",
          subtitle: "How to remove QuickPost Studio anytime",
          icon: "phone",
        },
        h(
          "div",
          { className: "note-box" },
          h("strong", null, "From Android Home Screen:"),
          h(
            "p",
            { style: { margin: "6px 0 10px" } },
            "1. Touch and hold the QuickPost Studio icon on your Home Screen.\n2. Tap 'App info' or drag to 'Uninstall' / 'Remove'.\n3. Confirm removal."
          ),
          h("strong", null, "From Chrome Settings:"),
          h(
            "p",
            { style: { margin: "6px 0 0" } },
            "Open Chrome → Settings → Site settings → All sites → find this site → tap 'Delete & reset' to remove all cached files and drafts."
          )
        )
      ),
      showConfirm &&
        h(
          "div",
          { className: "modal-backdrop", onClick: () => setShowConfirm(false) },
          h(
            "div",
            {
              className: "modal-card",
              role: "dialog",
              "aria-modal": "true",
              onClick: (e) => e.stopPropagation(),
            },
            h("h3", { className: "modal-title" }, "Clear All Local Data?"),
            h(
              "p",
              { className: "muted-text" },
              "This clears localStorage drafts, saved feedback notes, and theme settings. Files you already downloaded remain safe in your device Gallery/Downloads."
            ),
            h(
              "div",
              { className: "btn-row", style: { justifyContent: "flex-end" } },
              h(
                "button",
                {
                  type: "button",
                  className: "btn btn-outline btn-sm",
                  onClick: () => setShowConfirm(false),
                },
                "Cancel"
              ),
              h(
                "button",
                {
                  type: "button",
                  className: "btn btn-danger btn-sm",
                  onClick: () => {
                    setShowConfirm(false);
                    onClearAllData();
                  },
                },
                "Clear Everything"
              )
            )
          )
        )
    );
  }

  // ---------------- Root App Component ----------------
  function QuickPostStudioApp() {
    const [activeTab, setActiveTab] = useState("photo");
    const [store, setStore] = useState(loadPersistedState);
    const [toastMsg, setToastMsg] = useState("");
    const [deferredPrompt, setDeferredPrompt] = useState(null);
    const toastTimerRef = useRef(null);

    const notify = useCallback((msg) => {
      setToastMsg(msg);
      if (toastTimerRef.current) clearTimeout(toastTimerRef.current);
      toastTimerRef.current = setTimeout(() => setToastMsg(""), 3200);
    }, []);

    // Persist drafts strictly in localStorage
    useEffect(() => {
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(store));
      } catch (_err) {
        // Ignore quota errors gracefully
      }
    }, [store]);

    // Apply light/dark/system theme
    const prefersDark =
      typeof window !== "undefined" &&
      window.matchMedia &&
      window.matchMedia("(prefers-color-scheme: dark)").matches;
    const isDarkActive =
      store.themePreference === "DARK" ||
      (store.themePreference === "SYSTEM" && prefersDark);

    useEffect(() => {
      document.documentElement.setAttribute("data-theme", isDarkActive ? "dark" : "light");
    }, [isDarkActive]);

    // Register Service Worker & capture PWA install prompt
    useEffect(() => {
      if ("serviceWorker" in navigator) {
        navigator.serviceWorker.register("./sw.js").catch(() => {});
      }
      function handleBeforeInstall(e) {
        e.preventDefault();
        setDeferredPrompt(e);
      }
      function handleInstalled() {
        setDeferredPrompt(null);
        notify("QuickPost Studio installed!");
      }
      window.addEventListener("beforeinstallprompt", handleBeforeInstall);
      window.addEventListener("appinstalled", handleInstalled);
      return () => {
        window.removeEventListener("beforeinstallprompt", handleBeforeInstall);
        window.removeEventListener("appinstalled", handleInstalled);
      };
    }, [notify]);

    async function handleInstallClick() {
      if (!deferredPrompt) return;
      try {
        deferredPrompt.prompt();
        const choice = await deferredPrompt.userChoice;
        if (choice && choice.outcome === "accepted") {
          setDeferredPrompt(null);
        }
      } catch (_err) {}
    }

    function handleSaveFeedback(cleanNote) {
      const stamp = new Date().toLocaleString([], {
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
      });
      const entry = `[${stamp}] ${cleanNote}`;
      setStore((prev) => ({
        ...prev,
        feedbackHistory: [entry, ...prev.feedbackHistory].slice(0, 15),
      }));
      notify("Feedback saved locally!");
    }

    function handleClearAll() {
      try {
        localStorage.removeItem(STORAGE_KEY);
      } catch (_err) {}
      setStore(createDefaultState());
      notify("All local drafts and settings cleared.");
    }

    function renderNavButtons() {
      return TABS.map((tab) =>
        h(
          "button",
          {
            key: tab.id,
            type: "button",
            className: activeTab === tab.id ? "nav-item active" : "nav-item",
            "aria-current": activeTab === tab.id ? "page" : undefined,
            onClick: () => setActiveTab(tab.id),
          },
          h("span", { className: "nav-item-pill" }, h(Icon, { name: tab.icon, size: 20 })),
          h("span", null, tab.label)
        )
      );
    }

    return h(
      "div",
      { className: "app-shell" },
      h("nav", { className: "nav-rail", "aria-label": "Studio navigation" }, renderNavButtons()),
      h(
        "div",
        { className: "main-column" },
        h(
          "header",
          { className: "top-header" },
          h(
            "div",
            { className: "brand-group" },
            h("img", {
              src: "./icon-192.png",
              alt: "QuickPost Studio logo",
              className: "brand-icon",
            }),
            h(
              "div",
              { className: "brand-text" },
              h("h1", { className: "brand-title" }, "QuickPost Studio"),
              h("p", { className: "brand-subtitle" }, "100% Free • Zero Ads • Telugu / हिन्दी / EN")
            )
          ),
          h(
            "div",
            { className: "header-actions" },
            deferredPrompt &&
              h(
                "button",
                {
                  type: "button",
                  className: "btn btn-tonal btn-sm",
                  onClick: handleInstallClick,
                },
                h(Icon, { name: "install", size: 16 }),
                "Install App"
              ),
            h(
              "button",
              {
                type: "button",
                className: "icon-btn",
                "aria-label": isDarkActive ? "Switch to light mode" : "Switch to dark mode",
                onClick: () =>
                  setStore((prev) => ({
                    ...prev,
                    themePreference: isDarkActive ? "LIGHT" : "DARK",
                  })),
              },
              h(Icon, { name: isDarkActive ? "sun" : "moon", size: 22 })
            )
          )
        ),
        h(
          "main",
          { className: "content-wrap" },
          activeTab === "photo" &&
            h(PhotoStudioView, {
              state: store.photo,
              onChange: (nextPhoto) => setStore((prev) => ({ ...prev, photo: nextPhoto })),
              onNotify: notify,
            }),
          activeTab === "video" &&
            h(VideoStudioView, {
              state: store.video,
              onChange: (nextVideo) => setStore((prev) => ({ ...prev, video: nextVideo })),
              onNotify: notify,
            }),
          activeTab === "kit" &&
            h(CreatorKitView, {
              state: store.kit,
              onChange: (nextKit) => setStore((prev) => ({ ...prev, kit: nextKit })),
              onNotify: notify,
            }),
          activeTab === "settings" &&
            h(SettingsView, {
              themePreference: store.themePreference,
              feedbackHistory: store.feedbackHistory,
              onThemeChange: (mode) => setStore((prev) => ({ ...prev, themePreference: mode })),
              onSaveFeedback: handleSaveFeedback,
              onClearAllData: handleClearAll,
              canInstallPwa: !!deferredPrompt,
              onInstallPwa: handleInstallClick,
              onNotify: notify,
            })
        )
      ),
      h("nav", { className: "nav-bottom", "aria-label": "Studio navigation" }, renderNavButtons()),
      toastMsg && h("div", { className: "toast", role: "status", "aria-live": "polite" }, toastMsg)
    );
  }

  // Mount safely
  const rootEl = document.getElementById("root");
  if (rootEl && ReactDOM.createRoot) {
    ReactDOM.createRoot(rootEl).render(h(QuickPostStudioApp));
  }
})();
