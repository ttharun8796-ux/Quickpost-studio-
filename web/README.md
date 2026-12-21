# QuickPost Studio — Web App (Netlify Deploy Ready)

This folder contains the complete, single-page, zero-build React Progressive Web App (PWA) converted from the **QuickPost Studio** Android app.

## Deploy to Netlify (Fastest — Drag & Drop)
1. Go to [https://app.netlify.com/drop](https://app.netlify.com/drop).
2. Drag and drop this **`web`** folder onto the page.
3. Your site is live instantly with HTTPS, PWA installability, and strict CSP security headers.

## Deploy via GitHub
1. Push this repository to GitHub.
2. In Netlify, choose **Add new site → Import an existing project**.
3. Set **Base directory** to `web` and **Publish directory** to `.` (leave Build command empty).

## Included Features
- **AI Photo Studio:** 16:9 / 1:1 / 9:16 HTML5 Canvas, Pollinations.ai backgrounds, local photo upload, drag-to-position Telugu/Hindi/English text overlays, font size, scrim, colors, shadow, PNG/JPG download, and Web Share API.
- **AI Video Studio:** Multi-line script editor (up to 8 scenes), 9:16 / 16:9 toggle, Pollinations.ai scene generation, Web Speech API voiceover playback, animated Ken Burns Canvas slideshow, and watermark-free `MediaRecorder` video export (`.webm` / `.mp4`).
- **Platform Ready Kit:** Multilingual YouTube Title/Description, Instagram/Facebook Caption, Telugu/Hindi/English Hashtags, 1-click Copy, and modular **Direct Auto-Upload (Coming Soon)** OAuth2 hook specs.
- **Settings & Privacy:** System / Light / Dark theme, in-app PWA **Install App** button, local/email/WhatsApp feedback, **Clear All Local Data**, and Android/Chrome/iOS Uninstall Guide.
- **Security:** Strict CSP headers (`netlify.toml` + `_headers` + `<meta>`), no hardcoded API keys, strict input sanitization (no `innerHTML` or `dangerouslySetInnerHTML`), `encodeURIComponent` for external URLs, and strictly local `localStorage` drafts.
