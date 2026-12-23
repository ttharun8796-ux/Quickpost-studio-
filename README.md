# QuickPost Studio — Plain Zero-Build Static PWA

A 100% free, zero-ads, mobile-first static website & Progressive Web App for YouTubers, Instagram/Facebook creators, and farmers. No React, no build step, no `package.json`, no `npm`, and no backend required.

## Files at Root
- `index.html` — Single-page responsive app entry point with strict CSP headers (`script-src 'self'`)
- `styles.css` — Light / Dark / System theme, mobile bottom navigation bar & desktop sidebar rail
- `app.js` — Plain vanilla JavaScript powering Photo Studio, Video Studio, Platform Kit, Settings, and `localStorage` drafts
- `manifest.webmanifest` — Installable PWA manifest (`QuickPost Studio`)
- `sw.js` — Offline-first service worker for the app shell
- `icon-192.png`, `icon-512.png`, `apple-touch-icon.png`, `favicon.png` — PWA & browser icons
- `netlify.toml` & `_headers` — Ready for Netlify hosting

## Run Locally or Host on Netlify
- **Open directly:** Double-click `index.html` in any browser (works over `file://` as well as `http://`/`https://`).
- **Netlify:** Deploy the repository root directly (Publish directory: `.`, Build command: empty).
