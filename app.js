/* QuickPost Studio — Plain Zero-Build Static PWA (Vanilla JS)
 * No React, no build step, no npm, no backend, zero ads, zero hardcoded secrets.
 * Works directly via file:// or hosted on Netlify. Zero innerHTML/eval usage.
 */
(function () {
  "use strict";

  const STORAGE_KEY = "quickpost_studio_static_v1";
  const POLLINATIONS_BASE = "https://image.pollinations.ai/prompt/";
  const MAX_SCENES = 8;
  const FONT_STACK =
    '"Plus Jakarta Sans", "Noto Sans Telugu", "Noto Sans Devanagari", system-ui, sans-serif';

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
      return typeof Blob !== "undefined" ? new Blob([raw]).size : raw.length;
    } catch (_err) {
      return 0;
    }
  }

  // ---------------- Safe DOM Helpers (Zero innerHTML) ----------------
  const SVG_NS = "http://www.w3.org/2000/svg";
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
    download: ["M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "M7 10l5 5 5-5", "M12 15V3"],
    share: ["M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8", "M16 6l-4-4-4 4", "M12 2v13"],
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
    upload: ["M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "M17 8l-5-5-5 5", "M12 3v12"],
    translate: [
      "M5 8l6 6",
      "M4 14l6-6 2-3",
      "M2 5h12",
      "M7 2h1",
      "M22 22l-5-10-5 10",
      "M14 18h6",
    ],
    info: ["M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z", "M12 16v-4", "M12 8h.01"],
    phone: [
      "M17 2H7a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2Z",
      "M12 18h.01",
    ],
    install: ["M12 3v12", "M7 10l5 5 5-5", "M5 21h14"],
    mail: ["M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z", "M22 6l-10 7L2 6"],
    type: ["M4 7V4h16v3", "M9 20h6", "M12 4v16"],
    cloud: ["M18 10h-1.26A8 8 0 1 0 9 20h9a5 5 0 0 0 0-10Z"],
    palette: [
      "M12 2a10 10 0 1 0 0 20 1.8 1.8 0 0 0 1.3-3.1 1.6 1.6 0 0 1 1.2-2.7H17a5 5 0 0 0 5-5c0-5-4.5-9.2-10-9.2Z",
    ],
    feedback: ["M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10Z"],
    mic: [
      "M12 1a3 3 0 0 0-3 3v8a3 3 0 0 0 6 0V4a3 3 0 0 0-3-3Z",
      "M19 10v2a7 7 0 0 1-14 0v-2",
      "M12 19v4",
      "M8 23h8",
    ],
  };

  function createSvgIcon(name, size = 18) {
    const svg = document.createElementNS(SVG_NS, "svg");
    svg.setAttribute("width", String(size));
    svg.setAttribute("height", String(size));
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("fill", "none");
    svg.setAttribute("stroke", "currentColor");
    svg.setAttribute("stroke-width", "2");
    svg.setAttribute("stroke-linecap", "round");
    svg.setAttribute("stroke-linejoin", "round");
    svg.setAttribute("aria-hidden", "true");
    const paths = ICON_PATHS[name] || ICON_PATHS.info;
    paths.forEach((d) => {
      const p = document.createElementNS(SVG_NS, "path");
      p.setAttribute("d", d);
      svg.appendChild(p);
    });
    return svg;
  }

  function clearNode(node) {
    while (node.firstChild) node.removeChild(node.firstChild);
  }

  function makeEl(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
  }

  function hydrateIcons() {
    document.querySelectorAll("[data-icon]").forEach((host) => {
      const name = host.getAttribute("data-icon");
      clearNode(host);
      host.appendChild(createSvgIcon(name, 18));
    });
  }

  // ---------------- Constants & Defaults ----------------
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

  function loadState() {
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

  // ---------------- App Runtime State ----------------
  let store = loadState();
  let activeTab = "photo";
  let toastTimer = null;
  let deferredInstallPrompt = null;

  let photoBgImage = null;
  let photoBgUrl = null;
  let isPhotoGenerating = false;
  let photoDrag = { active: false, lastY: 0 };

  let sceneAssets = {}; // lineText -> { img, objectUrl }
  let sceneGenerating = {}; // idx -> boolean
  let isVideoBatchGenerating = false;
  let isVideoPlaying = false;
  let videoPlayTimer = null;
  let activeSceneIdx = 0;
  let isVideoRecording = false;
  let lastVideoBlob = null;
  let lastVideoExt = "webm";

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(store));
    } catch (_err) {
      // Ignore quota / private browsing errors
    }
    updateStorageReadout();
  }

  function showToast(message) {
    const el = document.getElementById("toast");
    el.textContent = message;
    el.classList.remove("is-hidden");
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add("is-hidden"), 3200);
  }

  function openModal(title, bodyNodes, buttons) {
    document.getElementById("modal-title").textContent = title;
    const body = document.getElementById("modal-body");
    const actions = document.getElementById("modal-actions");
    clearNode(body);
    clearNode(actions);
    bodyNodes.forEach((n) => body.appendChild(n));
    buttons.forEach((b) => actions.appendChild(b));
    document.getElementById("modal-backdrop").classList.remove("is-hidden");
  }

  function closeModal() {
    document.getElementById("modal-backdrop").classList.add("is-hidden");
  }

  async function copyToClipboard(label, text) {
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        await navigator.clipboard.writeText(text);
        showToast(`${label} copied to clipboard!`);
        return;
      }
    } catch (_err) {
      // Fall through to execCommand fallback (works on file://)
    }
    try {
      const ta = document.createElement("textarea");
      ta.value = text;
      ta.setAttribute("readonly", "");
      ta.style.position = "fixed";
      ta.style.opacity = "0";
      document.body.appendChild(ta);
      ta.select();
      const ok = document.execCommand("copy");
      ta.remove();
      showToast(ok ? `${label} copied!` : "Select text manually to copy.");
    } catch (_err) {
      showToast("Select text manually to copy.");
    }
  }

  function downloadBlob(blob, filename) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1800);
  }

  function canvasToBlobSafe(canvas, mime, quality = 0.95) {
    return new Promise((resolve, reject) => {
      if (canvas.toBlob) {
        canvas.toBlob(
          (blob) => {
            if (blob) resolve(blob);
            else reject(new Error("Could not export canvas image."));
          },
          mime,
          quality
        );
      } else {
        try {
          const dataUrl = canvas.toDataURL(mime, quality);
          const bin = atob(dataUrl.split(",")[1]);
          const arr = new Uint8Array(bin.length);
          for (let i = 0; i < bin.length; i++) arr[i] = bin.charCodeAt(i);
          resolve(new Blob([arr], { type: mime }));
        } catch (err) {
          reject(err);
        }
      }
    });
  }

  async function fetchPollinationsImage(prompt, width, height, seed) {
    const url = buildPollinationsUrl(prompt, width, height, seed);
    const response = await fetch(url, { mode: "cors", credentials: "omit" });
    if (!response.ok) {
      throw new Error(`Image server returned HTTP ${response.status}. Please try again.`);
    }
    const blob = await response.blob();
    if (!blob || blob.size === 0) throw new Error("Empty image response.");
    const objectUrl = URL.createObjectURL(blob);
    const img = await new Promise((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error("Could not decode generated image."));
      el.src = objectUrl;
    });
    return { img, objectUrl, blob };
  }

  // ---------------- Canvas Rendering ----------------
  function drawCenterCroppedImage(ctx, img, w, h) {
    const iw = img.naturalWidth || img.width;
    const ih = img.naturalHeight || img.height;
    if (!iw || !ih) return;
    const scale = Math.max(w / iw, h / ih);
    const dw = iw * scale;
    const dh = ih * scale;
    ctx.drawImage(img, (w - dw) / 2, (h - dh) / 2, dw, dh);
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

  function renderPhotoCanvas() {
    const canvas = document.getElementById("photo-canvas");
    const p = store.photo;
    const ratio = PHOTO_RATIOS.find((r) => r.id === p.ratioId) || PHOTO_RATIOS[0];
    const w = ratio.width;
    const h = ratio.height;
    if (canvas.width !== w || canvas.height !== h) {
      canvas.width = w;
      canvas.height = h;
    }

    document.getElementById("photo-canvas-subtitle").textContent =
      `Drag up/down to position text • ${ratio.hint} (${w}×${h})`;

    const ctx = canvas.getContext("2d");
    ctx.clearRect(0, 0, w, h);

    if (photoBgImage) {
      drawCenterCroppedImage(ctx, photoBgImage, w, h);
    } else {
      const grad = ctx.createLinearGradient(0, 0, w, h);
      grad.addColorStop(0, "#0E3B2C");
      grad.addColorStop(0.58, "#175943");
      grad.addColorStop(1, "#8C4516");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);
      ctx.fillStyle = "rgba(255, 183, 77, 0.14)";
      ctx.beginPath();
      ctx.arc(w * 0.82, h * 0.22, w * 0.28, 0, Math.PI * 2);
      ctx.fill();
    }

    const yCenter = Math.min(0.88, Math.max(0.12, p.customY)) * h;
    if (p.scrimStrength > 0.01) {
      const alpha = Math.min(0.9, p.scrimStrength) * 0.92;
      const half = h * 0.34;
      const top = Math.max(0, yCenter - half);
      const bottom = Math.min(h, yCenter + half);
      const scrim = ctx.createLinearGradient(0, top, 0, bottom);
      scrim.addColorStop(0, "rgba(8,12,10,0)");
      scrim.addColorStop(0.28, `rgba(8,12,10,${alpha.toFixed(2)})`);
      scrim.addColorStop(0.72, `rgba(8,12,10,${alpha.toFixed(2)})`);
      scrim.addColorStop(1, "rgba(8,12,10,0)");
      ctx.fillStyle = scrim;
      ctx.fillRect(0, top, w, bottom - top);
    }

    const sidePad = w * 0.075;
    const maxTextW = Math.max(120, w - sidePad * 2);
    const sf = Math.min(1.4, Math.max(0.45, w / 1080));

    const badgeText = sanitizeText(p.channelBadge, 60, true);
    if (badgeText) {
      ctx.save();
      const bSize = Math.round(28 * sf);
      ctx.font = `700 ${bSize}px ${FONT_STACK}`;
      const padH = 24 * sf;
      const padV = 12 * sf;
      const pillW = Math.min(w - sidePad * 2, ctx.measureText(badgeText).width + padH * 2);
      const pillH = bSize + padV * 2;
      const pillX = sidePad;
      const pillY = sidePad * 0.75;
      if (p.shadowEnabled) {
        ctx.shadowColor = "rgba(0,0,0,0.4)";
        ctx.shadowBlur = 10 * sf;
        ctx.shadowOffsetY = 3 * sf;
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

    const titleText = sanitizeText(p.mainTitle, 200);
    const subText = sanitizeText(p.subtitle, 200);
    const titleSize = Math.round(p.fontSize * 1.45 * sf);
    const titleLH = Math.round(titleSize * 1.15);
    const subSize = Math.round(p.fontSize * 0.72 * sf);
    const subLH = Math.round(subSize * 1.2);

    ctx.font = `700 ${titleSize}px ${FONT_STACK}`;
    const titleLines = titleText ? wrapCanvasText(ctx, titleText, maxTextW) : [];
    ctx.font = `700 ${subSize}px ${FONT_STACK}`;
    const subLines = subText ? wrapCanvasText(ctx, subText, maxTextW) : [];

    const gap = titleLines.length && subLines.length ? 16 * sf : 0;
    const totalH = titleLines.length * titleLH + subLines.length * subLH + gap;
    let drawY = Math.max(sidePad * 1.3, Math.min(h - totalH - sidePad * 0.6, yCenter - totalH / 2));

    ctx.textAlign = "center";
    ctx.textBaseline = "top";

    if (titleLines.length) {
      ctx.save();
      ctx.font = `700 ${titleSize}px ${FONT_STACK}`;
      ctx.fillStyle = p.textColor || "#FFFFFF";
      if (p.shadowEnabled) {
        ctx.shadowColor = "rgba(0,0,0,0.82)";
        ctx.shadowBlur = 14 * sf;
        ctx.shadowOffsetY = 4 * sf;
      }
      titleLines.forEach((line) => {
        ctx.fillText(line, w / 2, drawY);
        drawY += titleLH;
      });
      ctx.restore();
      drawY += gap;
    }

    if (subLines.length) {
      ctx.save();
      ctx.font = `700 ${subSize}px ${FONT_STACK}`;
      ctx.fillStyle = "#F3F6F4";
      if (p.shadowEnabled) {
        ctx.shadowColor = "rgba(0,0,0,0.82)";
        ctx.shadowBlur = 10 * sf;
        ctx.shadowOffsetY = 3 * sf;
      }
      subLines.forEach((line) => {
        ctx.fillText(line, w / 2, drawY);
        drawY += subLH;
      });
      ctx.restore();
    }
  }

  function renderVideoFrame(ctx, bgImage, caption, sceneIndex, progress, w, h) {
    const palettes = [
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
      const scale = baseScale * (1.0 + 0.09 * Math.min(1, Math.max(0, progress)));
      const panX = w * 0.015 * progress * (sceneIndex % 2 === 0 ? 1 : -1);
      const dw = iw * scale;
      const dh = ih * scale;
      ctx.drawImage(bgImage, (w - dw) / 2 + panX, (h - dh) / 2, dw, dh);
    } else {
      const pal = palettes[sceneIndex % palettes.length];
      const grad = ctx.createLinearGradient(0, 0, w, h);
      grad.addColorStop(0, pal[0]);
      grad.addColorStop(1, pal[1]);
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);
    }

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
      ctx.font = `700 ${fontSize}px ${FONT_STACK}`;

      const lines = wrapCanvasText(ctx, clean, maxTextW);
      const padV = 18 * sf;
      const boxH = lines.length * lineH + padV * 2;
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
      lines.forEach((line) => {
        ctx.fillText(line, w / 2, ty);
        ty += lineH;
      });
      ctx.restore();
    }
  }

  function renderVideoCanvas(progress = 0.12) {
    const canvas = document.getElementById("video-canvas");
    const ratio = VIDEO_RATIOS.find((r) => r.id === store.video.ratioId) || VIDEO_RATIOS[0];
    const lines = parseScriptLines(store.video.scriptText);
    if (activeSceneIdx >= lines.length) activeSceneIdx = 0;

    if (canvas.width !== ratio.width || canvas.height !== ratio.height) {
      canvas.width = ratio.width;
      canvas.height = ratio.height;
    }

    const line = lines[activeSceneIdx] || "";
    const asset = sceneAssets[line];
    renderVideoFrame(canvas.getContext("2d"), asset ? asset.img : null, line, activeSceneIdx, progress, ratio.width, ratio.height);

    document.getElementById("video-subtitle").textContent =
      `${ratio.label} ${ratio.hint} • ${lines.length} scene(s)`;
    const badge = document.getElementById("video-scene-badge");
    badge.textContent = lines.length ? `Scene ${activeSceneIdx + 1}/${lines.length}` : "No scenes";
  }

  async function saveStoryboardPngFallback() {
    const lines = parseScriptLines(store.video.scriptText);
    if (!lines.length) {
      showToast("Add script lines first.");
      return;
    }
    const cols = lines.length === 1 ? 1 : 2;
    const rows = Math.ceil(lines.length / cols);
    const tileW = 540;
    const tileH = store.video.ratioId === "9:16" ? 720 : 340;
    const board = document.createElement("canvas");
    board.width = cols * tileW + (cols + 1) * 24;
    board.height = rows * tileH + (rows + 1) * 24 + 64;
    const ctx = board.getContext("2d");

    ctx.fillStyle = "#0E1311";
    ctx.fillRect(0, 0, board.width, board.height);
    ctx.fillStyle = "#FFFFFF";
    ctx.font = `700 28px ${FONT_STACK}`;
    ctx.textAlign = "left";
    ctx.textBaseline = "middle";
    ctx.fillText("QuickPost Studio — Video Storyboard", 24, 38);

    const tileCanvas = document.createElement("canvas");
    tileCanvas.width = tileW;
    tileCanvas.height = tileH;
    const tCtx = tileCanvas.getContext("2d");

    lines.forEach((line, idx) => {
      const col = idx % cols;
      const row = Math.floor(idx / cols);
      const asset = sceneAssets[line];
      renderVideoFrame(tCtx, asset ? asset.img : null, line, idx, 0.2, tileW, tileH);
      const x = 24 + col * (tileW + 24);
      const y = 76 + row * (tileH + 24);
      ctx.drawImage(tileCanvas, x, y);
    });

    const blob = await canvasToBlobSafe(board, "image/png", 0.95);
    downloadBlob(blob, `QuickPost_Storyboard_${Date.now()}.png`);
    showToast("Saved storyboard PNG (zero watermark)!");
  }

  // ---------------- Theme & Navigation ----------------
  function applyTheme() {
    const prefersDark =
      window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
    const isDark =
      store.themePreference === "DARK" ||
      (store.themePreference === "SYSTEM" && prefersDark);
    document.documentElement.setAttribute("data-theme", isDark ? "dark" : "light");

    const toggleBtn = document.getElementById("theme-toggle-btn");
    clearNode(toggleBtn);
    toggleBtn.appendChild(createSvgIcon(isDark ? "sun" : "moon", 22));
    toggleBtn.setAttribute("aria-label", isDark ? "Switch to light mode" : "Switch to dark mode");

    renderThemeChips();
  }

  function renderNav() {
    const rail = document.getElementById("nav-rail");
    const bottom = document.getElementById("nav-bottom");
    [rail, bottom].forEach((container) => {
      clearNode(container);
      TABS.forEach((tab) => {
        const btn = makeEl("button", activeTab === tab.id ? "nav-item active" : "nav-item");
        btn.type = "button";
        if (activeTab === tab.id) btn.setAttribute("aria-current", "page");
        const pill = makeEl("span", "nav-item-pill");
        pill.appendChild(createSvgIcon(tab.icon, 20));
        btn.appendChild(pill);
        btn.appendChild(makeEl("span", null, tab.label));
        btn.addEventListener("click", () => switchTab(tab.id));
        container.appendChild(btn);
      });
    });
  }

  function switchTab(tabId) {
    if (tabId !== "video" && isVideoPlaying) stopVideoPreview();
    activeTab = tabId;
    document.querySelectorAll(".tab-panel").forEach((panel) => {
      panel.hidden = panel.getAttribute("data-panel") !== tabId;
    });
    renderNav();
    if (tabId === "settings") updateStorageReadout();
    if (tabId === "photo") renderPhotoCanvas();
    if (tabId === "video") renderVideoCanvas();
  }

  // ---------------- Render Dynamic Control Groups ----------------
  function renderPhotoControls() {
    const p = store.photo;

    document.getElementById("photo-prompt-input").value = p.prompt;
    document.getElementById("photo-title-input").value = p.mainTitle;
    document.getElementById("photo-subtitle-input").value = p.subtitle;
    document.getElementById("photo-badge-input").value = p.channelBadge;
    document.getElementById("photo-fontsize-slider").value = String(p.fontSize);
    document.getElementById("photo-fontsize-label").textContent = `Font Size: ${Math.round(p.fontSize)} pt`;
    document.getElementById("photo-scrim-slider").value = String(Math.round(p.scrimStrength * 100));
    document.getElementById("photo-scrim-label").textContent = `Backdrop Contrast Scrim: ${Math.round(p.scrimStrength * 100)}%`;
    document.getElementById("photo-shadow-switch").setAttribute("aria-checked", p.shadowEnabled ? "true" : "false");
    document.getElementById("photo-download-label").textContent = `Save ${p.exportFormat}`;

    // Ratio chips
    const ratioWrap = document.getElementById("photo-ratio-chips");
    clearNode(ratioWrap);
    PHOTO_RATIOS.forEach((r) => {
      const btn = makeEl("button", p.ratioId === r.id ? "chip chip-primary-selected" : "chip", `${r.label} • ${r.hint}`);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.photo.ratioId = r.id;
        saveState();
        renderPhotoControls();
        renderPhotoCanvas();
      });
      ratioWrap.appendChild(btn);
    });

    // Sample chips
    const sampleWrap = document.getElementById("photo-sample-chips");
    clearNode(sampleWrap);
    LANGUAGES.forEach((lang) => {
      const btn = makeEl("button", "chip", lang.label);
      btn.type = "button";
      btn.addEventListener("click", () => {
        const s = PHOTO_SAMPLES[lang.id];
        store.photo.prompt = s.prompt;
        store.photo.mainTitle = s.mainTitle;
        store.photo.subtitle = s.subtitle;
        store.photo.channelBadge = s.channelBadge;
        saveState();
        setError("photo-error-text", "");
        renderPhotoControls();
        renderPhotoCanvas();
      });
      sampleWrap.appendChild(btn);
    });

    // Swatches
    const swatchWrap = document.getElementById("photo-color-swatches");
    clearNode(swatchWrap);
    TEXT_COLORS.forEach((c) => {
      const btn = makeEl("button", p.textColor === c.hex ? "swatch-btn selected" : "swatch-btn");
      btn.type = "button";
      btn.style.backgroundColor = c.hex;
      btn.title = c.name;
      btn.setAttribute("aria-label", `Select ${c.name} text color`);
      btn.addEventListener("click", () => {
        store.photo.textColor = c.hex;
        saveState();
        renderPhotoControls();
        renderPhotoCanvas();
      });
      swatchWrap.appendChild(btn);
    });

    // Positions
    const posWrap = document.getElementById("photo-position-chips");
    clearNode(posWrap);
    OVERLAY_POSITIONS.forEach((pos) => {
      const btn = makeEl("button", p.positionId === pos.id ? "chip chip-primary-selected chip-flex" : "chip chip-flex", pos.label);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.photo.positionId = pos.id;
        store.photo.customY = pos.y;
        saveState();
        renderPhotoControls();
        renderPhotoCanvas();
      });
      posWrap.appendChild(btn);
    });

    // Format chips
    const fmtWrap = document.getElementById("photo-format-chips");
    clearNode(fmtWrap);
    ["PNG", "JPG"].forEach((fmt) => {
      const btn = makeEl("button", p.exportFormat === fmt ? "chip chip-primary-selected" : "chip", fmt);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.photo.exportFormat = fmt;
        saveState();
        renderPhotoControls();
      });
      fmtWrap.appendChild(btn);
    });
  }

  function renderVideoControls() {
    const v = store.video;
    const lines = parseScriptLines(v.scriptText);

    document.getElementById("video-script-input").value = v.scriptText;
    document.getElementById("video-duration-slider").value = String(Math.round(v.secondsPerScene * 10));
    document.getElementById("video-duration-label").textContent =
      `Duration per scene: ${Number(v.secondsPerScene).toFixed(1)} sec`;
    document.getElementById("video-speed-slider").value = String(Math.round(v.speechRate * 100));
    document.getElementById("video-speed-label").textContent =
      `Speech Speed: ${Math.round(v.speechRate * 100)}%`;

    document.getElementById("video-generate-btn").disabled = isVideoBatchGenerating || lines.length === 0;
    if (!isVideoBatchGenerating) {
      document.getElementById("video-generate-label").textContent =
        `Generate All Scene Images (${lines.length})`;
    }
    document.getElementById("video-preview-btn").disabled = lines.length === 0 || isVideoRecording;
    document.getElementById("video-export-btn").disabled = lines.length === 0 || isVideoRecording;

    // Ratio chips
    const ratioWrap = document.getElementById("video-ratio-chips");
    clearNode(ratioWrap);
    VIDEO_RATIOS.forEach((r) => {
      const btn = makeEl("button", v.ratioId === r.id ? "chip chip-primary-selected" : "chip", `${r.label} ${r.hint}`);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.video.ratioId = r.id;
        saveState();
        renderVideoControls();
        renderVideoCanvas();
      });
      ratioWrap.appendChild(btn);
    });

    // Sample chips
    const sampleWrap = document.getElementById("video-sample-chips");
    clearNode(sampleWrap);
    LANGUAGES.forEach((lang) => {
      const btn = makeEl("button", v.voiceLanguage === lang.id ? "chip chip-selected" : "chip", lang.label);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.video.scriptText = VIDEO_SAMPLES[lang.id];
        store.video.voiceLanguage = lang.id;
        saveState();
        setError("video-error-text", "");
        renderVideoControls();
        renderVideoCanvas();
      });
      sampleWrap.appendChild(btn);
    });

    // Voice chips
    const voiceWrap = document.getElementById("video-voice-chips");
    clearNode(voiceWrap);
    LANGUAGES.forEach((lang) => {
      const btn = makeEl("button", v.voiceLanguage === lang.id ? "chip chip-primary-selected" : "chip", lang.label);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.video.voiceLanguage = lang.id;
        saveState();
        renderVideoControls();
      });
      voiceWrap.appendChild(btn);
    });

    // Scene cards
    const scenesCard = document.getElementById("video-scenes-card");
    scenesCard.classList.toggle("is-hidden", lines.length === 0);
    document.getElementById("video-scenes-title").textContent = `Scene Breakdown (${lines.length})`;
    const list = document.getElementById("video-scene-list");
    clearNode(list);
    lines.forEach((line, idx) => {
      const item = makeEl("div", "scene-item");
      const thumb = makeEl("div", "scene-thumb");
      const asset = sceneAssets[line];
      if (asset) {
        const img = makeEl("img");
        img.src = asset.objectUrl;
        img.alt = `Scene ${idx + 1}`;
        thumb.appendChild(img);
      } else {
        thumb.appendChild(makeEl("span", null, `#${idx + 1}`));
      }
      if (sceneGenerating[idx]) {
        const ov = makeEl("div", "canvas-overlay-loader");
        const sp = makeEl("div", "spinner");
        sp.style.width = "20px";
        sp.style.height = "20px";
        ov.appendChild(sp);
        thumb.appendChild(ov);
      }
      const body = makeEl("div", "scene-body");
      body.appendChild(makeEl("div", "scene-index", `Scene ${idx + 1}`));
      body.appendChild(makeEl("div", "scene-line", line));

      const regenBtn = makeEl("button", "icon-btn");
      regenBtn.type = "button";
      regenBtn.disabled = !!sceneGenerating[idx] || isVideoBatchGenerating;
      regenBtn.setAttribute("aria-label", `Regenerate scene ${idx + 1}`);
      regenBtn.appendChild(createSvgIcon("refresh", 18));
      regenBtn.addEventListener("click", () => regenerateSingleScene(idx, line));

      item.appendChild(thumb);
      item.appendChild(body);
      item.appendChild(regenBtn);
      list.appendChild(item);
    });
  }

  function renderKitControls() {
    const k = store.kit;
    document.getElementById("kit-topic-input").value = k.topic;
    document.getElementById("kit-yt-title").value = k.youtubeTitle;
    document.getElementById("kit-yt-desc").value = k.youtubeDescription;
    document.getElementById("kit-ig-caption").value = k.instagramCaption;
    document.getElementById("kit-hashtags").value = k.hashtags;

    const sampleWrap = document.getElementById("kit-sample-chips");
    clearNode(sampleWrap);
    LANGUAGES.forEach((lang) => {
      const btn = makeEl("button", k.language === lang.id ? "chip chip-selected" : "chip", lang.label);
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.kit = generatePlatformKit(defaultTopicFor(lang.id), lang.id);
        saveState();
        renderKitControls();
      });
      sampleWrap.appendChild(btn);
    });

    const oauthList = document.getElementById("kit-oauth-list");
    clearNode(oauthList);
    SOCIAL_UPLOAD_HOOKS.forEach((hook) => {
      const card = makeEl("div", "hook-card");
      const copy = makeEl("div", "hook-copy");
      const topRow = makeEl("div", "status-chip-row");
      topRow.appendChild(makeEl("strong", null, hook.displayName));
      topRow.appendChild(makeEl("span", "pill", hook.statusLabel));
      const note = makeEl("p", "muted-text", hook.note);
      note.style.marginTop = "4px";
      copy.appendChild(topRow);
      copy.appendChild(note);

      const specsBtn = makeEl("button", "btn btn-outline btn-sm");
      specsBtn.type = "button";
      specsBtn.appendChild(createSvgIcon("info", 15));
      specsBtn.appendChild(document.createTextNode("Specs"));
      specsBtn.addEventListener("click", () => {
        const p1 = makeEl("p", "muted-text", `Status: ${hook.statusLabel} • Target API: ${hook.apiName}`);
        const scopesBox = makeEl("div", "note-box");
        scopesBox.appendChild(makeEl("strong", null, "Required OAuth Scopes:"));
        const scopesText = makeEl("div", null, hook.scopes.join(", "));
        scopesText.style.marginTop = "4px";
        scopesBox.appendChild(scopesText);
        const p2 = makeEl(
          "p",
          "muted-text",
          "No API keys or OAuth secrets exist in this static client app. Export your media and copy your Creator Kit to post immediately."
        );
        const okBtn = makeEl("button", "btn btn-primary btn-sm", "Got it");
        okBtn.type = "button";
        okBtn.addEventListener("click", closeModal);
        openModal(`${hook.displayName} Auto-Upload Hook`, [p1, scopesBox, p2], [okBtn]);
      });

      card.appendChild(copy);
      card.appendChild(specsBtn);
      oauthList.appendChild(card);
    });
  }

  function renderThemeChips() {
    const wrap = document.getElementById("settings-theme-chips");
    clearNode(wrap);
    [
      { id: "SYSTEM", label: "System" },
      { id: "LIGHT", label: "Light" },
      { id: "DARK", label: "Dark" },
    ].forEach((m) => {
      const btn = makeEl(
        "button",
        store.themePreference === m.id ? "chip chip-primary-selected chip-flex" : "chip chip-flex",
        m.label
      );
      btn.type = "button";
      btn.addEventListener("click", () => {
        store.themePreference = m.id;
        saveState();
        applyTheme();
      });
      wrap.appendChild(btn);
    });
  }

  function renderFeedbackHistory() {
    const wrap = document.getElementById("feedback-history-wrap");
    const list = document.getElementById("feedback-history-list");
    const notes = store.feedbackHistory || [];
    wrap.classList.toggle("is-hidden", notes.length === 0);
    document.getElementById("feedback-history-label").textContent = `Saved Notes (${notes.length})`;
    clearNode(list);
    notes.slice(0, 5).forEach((n) => list.appendChild(makeEl("div", "note-box", n)));
  }

  function updateStorageReadout() {
    document.getElementById("storage-size-text").textContent =
      `Saved drafts & settings size: ${formatBytes(getStorageBytes())}`;
  }

  function setError(id, msg) {
    const el = document.getElementById(id);
    if (!msg) {
      el.textContent = "";
      el.classList.add("is-hidden");
    } else {
      el.textContent = msg;
      el.classList.remove("is-hidden");
    }
  }

  // ---------------- Video Studio Actions ----------------
  function stopVideoPreview() {
    if (videoPlayTimer) clearTimeout(videoPlayTimer);
    videoPlayTimer = null;
    if ("speechSynthesis" in window) {
      try {
        window.speechSynthesis.cancel();
      } catch (_err) {}
    }
    isVideoPlaying = false;
    const icon = document.getElementById("video-preview-icon");
    clearNode(icon);
    icon.appendChild(createSvgIcon("play", 18));
    document.getElementById("video-preview-label").textContent = "Play Slideshow + Voiceover";
    renderVideoCanvas(0.12);
  }

  function speakLineSafe(text, onDone) {
    if (!("speechSynthesis" in window) || typeof SpeechSynthesisUtterance === "undefined") {
      onDone();
      return;
    }
    try {
      window.speechSynthesis.cancel();
      const langObj = LANGUAGES.find((l) => l.id === store.video.voiceLanguage) || LANGUAGES[0];
      const utter = new SpeechSynthesisUtterance(text);
      utter.lang = langObj.locale;
      utter.rate = Math.min(1.4, Math.max(0.7, store.video.speechRate));
      let finished = false;
      const done = () => {
        if (!finished) {
          finished = true;
          onDone();
        }
      };
      utter.onend = done;
      utter.onerror = done;
      window.speechSynthesis.speak(utter);
    } catch (_err) {
      onDone();
    }
  }

  function toggleVideoPreview() {
    if (isVideoPlaying) {
      stopVideoPreview();
      return;
    }
    const lines = parseScriptLines(store.video.scriptText);
    if (!lines.length) {
      showToast("Type at least one script line first.");
      return;
    }
    isVideoPlaying = true;
    const icon = document.getElementById("video-preview-icon");
    clearNode(icon);
    icon.appendChild(createSvgIcon("pause", 18));
    document.getElementById("video-preview-label").textContent = "Stop Voiceover Preview";

    let idx = 0;
    function step() {
      if (!isVideoPlaying || idx >= lines.length) {
        stopVideoPreview();
        return;
      }
      activeSceneIdx = idx;
      const start = Date.now();
      const minMs = store.video.secondsPerScene * 1000;
      let speechDone = false;
      speakLineSafe(lines[idx], () => {
        speechDone = true;
      });
      function tick() {
        if (!isVideoPlaying) return;
        const elapsed = Date.now() - start;
        renderVideoCanvas(Math.min(1, elapsed / minMs));
        if (elapsed >= minMs && (speechDone || elapsed >= 9000)) {
          idx += 1;
          step();
        } else {
          videoPlayTimer = setTimeout(tick, 120);
        }
      }
      tick();
    }
    step();
  }

  async function generateAllScenes() {
    const lines = parseScriptLines(store.video.scriptText);
    if (isVideoBatchGenerating || !lines.length) return;
    const ratio = VIDEO_RATIOS.find((r) => r.id === store.video.ratioId) || VIDEO_RATIOS[0];
    isVideoBatchGenerating = true;
    setError("video-error-text", "");
    document.getElementById("video-gen-progress").classList.remove("is-hidden");

    let failures = 0;
    for (let i = 0; i < lines.length; i++) {
      const line = lines[i];
      document.getElementById("video-generate-label").textContent =
        `Generating scene ${i + 1} of ${lines.length}...`;
      sceneGenerating[i] = true;
      renderVideoControls();
      try {
        const res = await fetchPollinationsImage(line, ratio.width, ratio.height, 100 + i * 31);
        sceneAssets[line] = res;
      } catch (_err) {
        failures += 1;
      } finally {
        sceneGenerating[i] = false;
      }
    }

    isVideoBatchGenerating = false;
    document.getElementById("video-gen-progress").classList.add("is-hidden");
    renderVideoControls();
    renderVideoCanvas();
    showToast(
      failures === 0
        ? `All ${lines.length} scene images generated!`
        : `${failures} scene(s) failed; gradient fallback frames are ready.`
    );
  }

  async function regenerateSingleScene(idx, line) {
    if (sceneGenerating[idx]) return;
    const ratio = VIDEO_RATIOS.find((r) => r.id === store.video.ratioId) || VIDEO_RATIOS[0];
    sceneGenerating[idx] = true;
    renderVideoControls();
    try {
      const res = await fetchPollinationsImage(
        line,
        ratio.width,
        ratio.height,
        (Date.now() % 90000) + 10
      );
      sceneAssets[line] = res;
      renderVideoCanvas();
      showToast(`Scene ${idx + 1} refreshed!`);
    } catch (err) {
      showToast(err.message || `Could not regenerate scene ${idx + 1}.`);
    } finally {
      sceneGenerating[idx] = false;
      renderVideoControls();
    }
  }

  async function exportVideo(shouldShare) {
    const lines = parseScriptLines(store.video.scriptText);
    if (isVideoRecording || !lines.length) return;
    stopVideoPreview();
    setError("video-error-text", "");

    const canvas = document.getElementById("video-canvas");
    if (!canvas.captureStream || typeof MediaRecorder === "undefined") {
      showToast("MediaRecorder unavailable — saving storyboard PNG fallback instead.");
      await saveStoryboardPngFallback();
      return;
    }

    const candidates = [
      { mime: "video/mp4", ext: "mp4" },
      { mime: "video/webm;codecs=vp9", ext: "webm" },
      { mime: "video/webm;codecs=vp8", ext: "webm" },
      { mime: "video/webm", ext: "webm" },
    ];
    let format = { mime: "video/webm", ext: "webm" };
    for (const c of candidates) {
      if (MediaRecorder.isTypeSupported && MediaRecorder.isTypeSupported(c.mime)) {
        format = c;
        break;
      }
    }

    isVideoRecording = true;
    document.getElementById("video-record-progress-wrap").classList.remove("is-hidden");
    document.getElementById("video-export-label").textContent = "Recording...";
    renderVideoControls();

    const ratio = VIDEO_RATIOS.find((r) => r.id === store.video.ratioId) || VIDEO_RATIOS[0];
    const stream = canvas.captureStream(24);
    const chunks = [];
    let recorder;
    try {
      recorder = new MediaRecorder(stream, { mimeType: format.mime, videoBitsPerSecond: 3000000 });
    } catch (_err) {
      recorder = new MediaRecorder(stream);
    }

    const blobPromise = new Promise((resolve, reject) => {
      recorder.ondataavailable = (e) => {
        if (e.data && e.data.size > 0) chunks.push(e.data);
      };
      recorder.onstop = () => resolve(new Blob(chunks, { type: format.mime }));
      recorder.onerror = (e) => reject(e.error || new Error("Video recording failed."));
    });

    try {
      recorder.start(250);
      const ctx = canvas.getContext("2d");
      const msPerScene = Math.max(2000, store.video.secondsPerScene * 1000);
      const totalMs = lines.length * msPerScene;
      const startTime = performance.now();

      await new Promise((resolve) => {
        function frame(now) {
          const elapsed = now - startTime;
          if (elapsed >= totalMs) {
            document.getElementById("video-record-progress-bar").style.width = "100%";
            document.getElementById("video-record-progress-text").textContent = "Recording video: 100%";
            resolve();
            return;
          }
          const idx = Math.min(lines.length - 1, Math.floor(elapsed / msPerScene));
          const prog = (elapsed - idx * msPerScene) / msPerScene;
          activeSceneIdx = idx;
          const line = lines[idx];
          const asset = sceneAssets[line];
          renderVideoFrame(ctx, asset ? asset.img : null, line, idx, prog, ratio.width, ratio.height);
          const pct = Math.round((elapsed / totalMs) * 100);
          document.getElementById("video-record-progress-bar").style.width = `${pct}%`;
          document.getElementById("video-record-progress-text").textContent = `Recording video: ${pct}%`;
          requestAnimationFrame(frame);
        }
        requestAnimationFrame(frame);
      });

      recorder.stop();
      const blob = await blobPromise;
      lastVideoBlob = blob;
      lastVideoExt = format.ext;
      const info = document.getElementById("video-last-export");
      info.textContent = `Last export ready: ${(blob.size / (1024 * 1024)).toFixed(2)} MB (.${format.ext})`;
      info.classList.remove("is-hidden");

      if (shouldShare && navigator.canShare) {
        const file = new File([blob], `QuickPost_Video.${format.ext}`, { type: format.mime });
        if (navigator.canShare({ files: [file] })) {
          await navigator.share({ files: [file], title: "QuickPost Studio Video" });
        } else {
          downloadBlob(blob, `QuickPost_Video_${Date.now()}.${format.ext}`);
          showToast(`Exported .${format.ext} video (zero watermark)!`);
        }
      } else {
        downloadBlob(blob, `QuickPost_Video_${Date.now()}.${format.ext}`);
        showToast(`Exported .${format.ext} video (zero watermark)!`);
      }
    } catch (err) {
      if (err && err.name !== "AbortError") {
        setError("video-error-text", err.message || "Recording failed — try Save Storyboard PNG.");
      }
    } finally {
      stream.getTracks().forEach((t) => t.stop());
      isVideoRecording = false;
      document.getElementById("video-record-progress-wrap").classList.add("is-hidden");
      document.getElementById("video-export-label").textContent = "Download Video";
      renderVideoControls();
    }
  }

  // ---------------- Wire Event Listeners ----------------
  function bindEvents() {
    // Theme toggle
    document.getElementById("theme-toggle-btn").addEventListener("click", () => {
      const isDark = document.documentElement.getAttribute("data-theme") === "dark";
      store.themePreference = isDark ? "LIGHT" : "DARK";
      saveState();
      applyTheme();
    });

    // Modal backdrop close
    document.getElementById("modal-backdrop").addEventListener("click", (e) => {
      if (e.target.id === "modal-backdrop") closeModal();
    });

    // Photo inputs
    document.getElementById("photo-prompt-input").addEventListener("input", (e) => {
      store.photo.prompt = e.target.value;
      setError("photo-error-text", "");
      saveState();
    });
    document.getElementById("photo-title-input").addEventListener("input", (e) => {
      store.photo.mainTitle = e.target.value;
      saveState();
      renderPhotoCanvas();
    });
    document.getElementById("photo-subtitle-input").addEventListener("input", (e) => {
      store.photo.subtitle = e.target.value;
      saveState();
      renderPhotoCanvas();
    });
    document.getElementById("photo-badge-input").addEventListener("input", (e) => {
      store.photo.channelBadge = e.target.value;
      saveState();
      renderPhotoCanvas();
    });
    document.getElementById("photo-fontsize-slider").addEventListener("input", (e) => {
      store.photo.fontSize = Number(e.target.value);
      document.getElementById("photo-fontsize-label").textContent = `Font Size: ${Math.round(store.photo.fontSize)} pt`;
      saveState();
      renderPhotoCanvas();
    });
    document.getElementById("photo-scrim-slider").addEventListener("input", (e) => {
      store.photo.scrimStrength = Number(e.target.value) / 100;
      document.getElementById("photo-scrim-label").textContent =
        `Backdrop Contrast Scrim: ${Math.round(store.photo.scrimStrength * 100)}%`;
      saveState();
      renderPhotoCanvas();
    });
    document.getElementById("photo-shadow-switch").addEventListener("click", () => {
      store.photo.shadowEnabled = !store.photo.shadowEnabled;
      document.getElementById("photo-shadow-switch").setAttribute(
        "aria-checked",
        store.photo.shadowEnabled ? "true" : "false"
      );
      saveState();
      renderPhotoCanvas();
    });

    // Canvas drag to position text
    const frame = document.getElementById("photo-canvas-frame");
    frame.addEventListener("pointerdown", (e) => {
      photoDrag = { active: true, lastY: e.clientY };
      try {
        frame.setPointerCapture(e.pointerId);
      } catch (_err) {}
    });
    frame.addEventListener("pointermove", (e) => {
      if (!photoDrag.active) return;
      const rect = document.getElementById("photo-canvas").getBoundingClientRect();
      if (!rect.height) return;
      const dy = e.clientY - photoDrag.lastY;
      photoDrag.lastY = e.clientY;
      const nextY = Math.min(0.86, Math.max(0.14, store.photo.customY + dy / rect.height));
      store.photo.customY = nextY;
      store.photo.positionId = nextY < 0.35 ? "TOP" : nextY > 0.65 ? "BOTTOM" : "CENTER";
      renderPhotoCanvas();
      renderPhotoControls();
    });
    const endDrag = () => {
      if (photoDrag.active) {
        photoDrag.active = false;
        saveState();
      }
    };
    frame.addEventListener("pointerup", endDrag);
    frame.addEventListener("pointercancel", endDrag);

    // Photo generate / remix / upload / export / share
    async function runPhotoGen(remix) {
      if (isPhotoGenerating) return;
      const cleanPrompt = sanitizeText(store.photo.prompt, 350, true);
      if (!cleanPrompt) {
        setError("photo-error-text", "Please enter an image prompt first.");
        return;
      }
      const nextSeed = remix ? ((store.photo.seed + 17) % 99999) + 1 : store.photo.seed;
      store.photo.seed = nextSeed;
      saveState();
      isPhotoGenerating = true;
      setError("photo-error-text", "");
      document.getElementById("photo-loader").classList.remove("is-hidden");
      document.getElementById("photo-generate-btn").disabled = true;
      document.getElementById("photo-remix-btn").disabled = true;
      document.getElementById("photo-generate-label").textContent = "Generating...";
      const ratio = PHOTO_RATIOS.find((r) => r.id === store.photo.ratioId) || PHOTO_RATIOS[0];
      try {
        const res = await fetchPollinationsImage(cleanPrompt, ratio.width, ratio.height, nextSeed);
        if (photoBgUrl) URL.revokeObjectURL(photoBgUrl);
        photoBgUrl = res.objectUrl;
        photoBgImage = res.img;
        renderPhotoCanvas();
        showToast("AI background generated!");
      } catch (err) {
        setError("photo-error-text", err.message || "Could not load AI image. Check internet connection.");
      } finally {
        isPhotoGenerating = false;
        document.getElementById("photo-loader").classList.add("is-hidden");
        document.getElementById("photo-generate-btn").disabled = false;
        document.getElementById("photo-remix-btn").disabled = false;
        document.getElementById("photo-generate-label").textContent = "Generate Photo";
      }
    }

    document.getElementById("photo-generate-btn").addEventListener("click", () => runPhotoGen(false));
    document.getElementById("photo-remix-btn").addEventListener("click", () => runPhotoGen(true));

    document.getElementById("photo-file-input").addEventListener("change", (e) => {
      const file = e.target.files && e.target.files[0];
      if (!file || !file.type.startsWith("image/")) {
        if (file) setError("photo-error-text", "Please select a valid image file.");
        return;
      }
      const url = URL.createObjectURL(file);
      const img = new Image();
      img.onload = () => {
        if (photoBgUrl) URL.revokeObjectURL(photoBgUrl);
        photoBgUrl = url;
        photoBgImage = img;
        setError("photo-error-text", "");
        renderPhotoCanvas();
        showToast("Loaded your photo!");
      };
      img.onerror = () => {
        URL.revokeObjectURL(url);
        setError("photo-error-text", "Could not read selected photo.");
      };
      img.src = url;
      e.target.value = "";
    });

    document.getElementById("photo-download-btn").addEventListener("click", async () => {
      try {
        const isJpg = store.photo.exportFormat === "JPG";
        const mime = isJpg ? "image/jpeg" : "image/png";
        const ext = isJpg ? "jpg" : "png";
        const blob = await canvasToBlobSafe(document.getElementById("photo-canvas"), mime, 0.95);
        downloadBlob(blob, `QuickPost_${Date.now()}.${ext}`);
        showToast(`Downloaded ${store.photo.exportFormat} (zero watermark)!`);
      } catch (err) {
        showToast(err.message || "Download failed.");
      }
    });

    document.getElementById("photo-share-btn").addEventListener("click", async () => {
      try {
        const isJpg = store.photo.exportFormat === "JPG";
        const mime = isJpg ? "image/jpeg" : "image/png";
        const ext = isJpg ? "jpg" : "png";
        const blob = await canvasToBlobSafe(document.getElementById("photo-canvas"), mime, 0.95);
        const file = new File([blob], `QuickPost.${ext}`, { type: mime });
        if (navigator.canShare && navigator.canShare({ files: [file] })) {
          await navigator.share({ files: [file], title: "QuickPost Studio Creation" });
        } else if (navigator.share) {
          await navigator.share({ title: "QuickPost Studio", text: sanitizeText(store.photo.mainTitle, 140) });
        } else {
          showToast("Share not supported here — use Save instead.");
        }
      } catch (err) {
        if (err && err.name !== "AbortError") showToast("Share unavailable.");
      }
    });

    // Video inputs
    document.getElementById("video-script-input").addEventListener("input", (e) => {
      store.video.scriptText = e.target.value;
      saveState();
      setError("video-error-text", "");
      renderVideoControls();
      renderVideoCanvas();
    });
    document.getElementById("video-duration-slider").addEventListener("input", (e) => {
      store.video.secondsPerScene = Number(e.target.value) / 10;
      document.getElementById("video-duration-label").textContent =
        `Duration per scene: ${store.video.secondsPerScene.toFixed(1)} sec`;
      saveState();
    });
    document.getElementById("video-speed-slider").addEventListener("input", (e) => {
      store.video.speechRate = Number(e.target.value) / 100;
      document.getElementById("video-speed-label").textContent =
        `Speech Speed: ${Math.round(store.video.speechRate * 100)}%`;
      saveState();
    });
    document.getElementById("video-preview-btn").addEventListener("click", toggleVideoPreview);
    document.getElementById("video-generate-btn").addEventListener("click", generateAllScenes);
    document.getElementById("video-export-btn").addEventListener("click", () => exportVideo(false));
    document.getElementById("video-share-btn").addEventListener("click", () => exportVideo(true));
    document.getElementById("video-storyboard-btn").addEventListener("click", saveStoryboardPngFallback);

    // Kit inputs
    document.getElementById("kit-topic-input").addEventListener("input", (e) => {
      store.kit.topic = e.target.value;
      saveState();
    });
    document.getElementById("kit-yt-title").addEventListener("input", (e) => {
      store.kit.youtubeTitle = e.target.value;
      saveState();
    });
    document.getElementById("kit-yt-desc").addEventListener("input", (e) => {
      store.kit.youtubeDescription = e.target.value;
      saveState();
    });
    document.getElementById("kit-ig-caption").addEventListener("input", (e) => {
      store.kit.instagramCaption = e.target.value;
      saveState();
    });
    document.getElementById("kit-hashtags").addEventListener("input", (e) => {
      store.kit.hashtags = e.target.value;
      saveState();
    });
    document.getElementById("kit-generate-btn").addEventListener("click", () => {
      store.kit = generatePlatformKit(store.kit.topic, store.kit.language);
      saveState();
      renderKitControls();
      showToast("Creator Kit updated!");
    });
    document.getElementById("kit-copy-all-btn").addEventListener("click", () => {
      copyToClipboard(
        "Complete Creator Kit",
        [store.kit.youtubeTitle, "", store.kit.youtubeDescription, "", store.kit.instagramCaption, "", store.kit.hashtags].join("\n")
      );
    });
    document.getElementById("kit-copy-title-btn").addEventListener("click", () =>
      copyToClipboard("YouTube Title", store.kit.youtubeTitle)
    );
    document.getElementById("kit-copy-desc-btn").addEventListener("click", () =>
      copyToClipboard("YouTube Description", store.kit.youtubeDescription)
    );
    document.getElementById("kit-copy-ig-btn").addEventListener("click", () =>
      copyToClipboard("Instagram Caption", store.kit.instagramCaption)
    );
    document.getElementById("kit-copy-tags-btn").addEventListener("click", () =>
      copyToClipboard("Hashtags", store.kit.hashtags)
    );

    // Settings feedback & Clear Data
    document.getElementById("feedback-save-btn").addEventListener("click", () => {
      const input = document.getElementById("feedback-input");
      const clean = sanitizeText(input.value, 600);
      if (!clean) {
        showToast("Write a short note before saving feedback.");
        return;
      }
      const stamp = new Date().toLocaleString([], {
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
      });
      store.feedbackHistory = [`[${stamp}] ${clean}`, ...store.feedbackHistory].slice(0, 15);
      input.value = "";
      saveState();
      renderFeedbackHistory();
      showToast("Feedback saved locally!");
    });

    document.getElementById("feedback-email-btn").addEventListener("click", () => {
      const clean = sanitizeText(document.getElementById("feedback-input").value, 600) || "Feedback for QuickPost Studio:";
      window.location.href =
        `mailto:?subject=${encodeURIComponent("QuickPost Studio Feedback")}&body=${encodeURIComponent(clean)}`;
    });

    document.getElementById("feedback-whatsapp-btn").addEventListener("click", async () => {
      const clean = sanitizeText(document.getElementById("feedback-input").value, 600);
      if (!clean) {
        showToast("Write your feedback first to share.");
        return;
      }
      const text = `QuickPost Studio Feedback:\n${clean}`;
      if (navigator.share) {
        try {
          await navigator.share({ text });
          return;
        } catch (_err) {}
      }
      window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, "_blank", "noopener,noreferrer");
    });

    document.getElementById("clear-data-btn").addEventListener("click", () => {
      const body = makeEl(
        "p",
        "muted-text",
        "This clears all localStorage drafts, saved feedback notes, and theme settings. Files you already downloaded remain safe on your device."
      );
      const cancelBtn = makeEl("button", "btn btn-outline btn-sm", "Cancel");
      cancelBtn.type = "button";
      cancelBtn.addEventListener("click", closeModal);
      const confirmBtn = makeEl("button", "btn btn-danger btn-sm", "Clear Everything");
      confirmBtn.type = "button";
      confirmBtn.addEventListener("click", () => {
        closeModal();
        try {
          localStorage.removeItem(STORAGE_KEY);
        } catch (_err) {}
        if (photoBgUrl) URL.revokeObjectURL(photoBgUrl);
        photoBgUrl = null;
        photoBgImage = null;
        Object.values(sceneAssets).forEach((a) => {
          if (a && a.objectUrl) URL.revokeObjectURL(a.objectUrl);
        });
        sceneAssets = {};
        store = createDefaultState();
        applyTheme();
        renderPhotoControls();
        renderPhotoCanvas();
        renderVideoControls();
        renderVideoCanvas();
        renderKitControls();
        renderFeedbackHistory();
        updateStorageReadout();
        showToast("All local drafts and settings cleared.");
      });
      openModal("Clear All Local Data?", [body], [cancelBtn, confirmBtn]);
    });

    // PWA Install buttons
    async function triggerInstall() {
      if (!deferredInstallPrompt) return;
      try {
        deferredInstallPrompt.prompt();
        const choice = await deferredInstallPrompt.userChoice;
        if (choice && choice.outcome === "accepted") {
          deferredInstallPrompt = null;
          updateInstallUi();
        }
      } catch (_err) {}
    }
    document.getElementById("header-install-btn").addEventListener("click", triggerInstall);
    document.getElementById("settings-install-btn").addEventListener("click", triggerInstall);
  }

  function updateInstallUi() {
    const canInstall = !!deferredInstallPrompt;
    document.getElementById("header-install-btn").classList.toggle("is-hidden", !canInstall);
    document.getElementById("settings-install-btn").classList.toggle("is-hidden", !canInstall);
    document.getElementById("settings-install-hint").classList.toggle("is-hidden", canInstall);
  }

  function setupPwa() {
    // Only register Service Worker over http/https (never throw on file://)
    if (
      "serviceWorker" in navigator &&
      (location.protocol === "https:" || location.protocol === "http:")
    ) {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    }
    window.addEventListener("beforeinstallprompt", (e) => {
      e.preventDefault();
      deferredInstallPrompt = e;
      updateInstallUi();
    });
    window.addEventListener("appinstalled", () => {
      deferredInstallPrompt = null;
      updateInstallUi();
      showToast("QuickPost Studio installed!");
    });
  }

  // ---------------- Boot ----------------
  function init() {
    hydrateIcons();
    applyTheme();
    renderNav();
    renderPhotoControls();
    renderPhotoCanvas();
    renderVideoControls();
    renderVideoCanvas();
    renderKitControls();
    renderFeedbackHistory();
    updateStorageReadout();
    bindEvents();
    setupPwa();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", init);
  } else {
    init();
  }
})();
