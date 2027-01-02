# JARVIS AI

A personal AI assistant for Android, with text and voice input in Telugu and English.

## Features
- AI chat (Cloudflare Workers AI)
- Voice input and voice replies (Telugu / English)
- Open installed apps by name, including newly installed ones
- Open Android Settings, Wi-Fi settings and Bluetooth settings
- On-phone memory: "remember ..." saves a fact, "forget all" clears it

## How it works
- `index.html` : UI and commands, served by GitHub Pages
- `android/` : WebView app, built by GitHub Actions
- `worker.js` : Cloudflare Worker backend

Website: https://subhashinib06-wq.github.io/Jarvis-ai/

## Install
1. Open the Actions tab, then the latest "Build JARVIS Android APK" run.
2. Download the `JARVIS-debug-APK` artifact and extract it.
3. Install `app-debug.apk`. Internet access is required.

## Limitations
- Telugu script app names work only for common apps.
- Memory is stored on the phone; clearing app data removes it.
- Saved facts and recent messages are sent to the AI with each question.
- The Worker checks the request origin. This blocks other websites, not scripts.
- The APK is a debug build.
