# JARVIS v2.0 — Ultimate Personal AI Assistant (`com.jarvis.assistant`)

Upgraded Kotlin + Jetpack Compose + Material 3 Android project built to preserve all capabilities inspected from `Jarvis-debug.apk` v1.0 and implement the full v2.0 specification.

## Preserved from `Jarvis-debug.apk` v1.0
- Package ID: `com.jarvis.assistant` (`minSdk = 26`, `targetSdk = 34`, `compileSdk = 35`)
- Gemini Live WebSocket API (`models/gemini-3.1-flash-live-preview`)
- All 8 voices (`Aoede`, `Kore`, `Leda`, `Zephyr`, `Puck`, `Charon`, `Fenrir`, `Orus`)
- Vosk offline wake-word engine (`"hey jarvis"`, `"ok jarvis"`, `"jarvis"`)
- `BlockedApps` safety blocklist (banking, UPI, Paytm, PhonePe, GPay, BHIM, wallets, password managers, authenticators)
- Official `AccessibilityService` screen inspection, tap (confirmation-gated for sensitive labels), scroll & typing
- `EncryptedSharedPreferences` (`AES256_SIV` / `AES256_GCM`) for API keys

## New in v2.0
- **Siri-inspired glowing animated orb UI** (deep navy/black neon + glassmorphism + 4 themes)
- **ChatGPT-style AI Chat** (history, new chat, image attachments, code blocks, copy/share/speak/regenerate)
- **Voice Assistant** (Gemini Live real-time mode + STT/TTS mode, interrupt/stop, speed & pitch, Hindi/Gujarati/English)
- **AI Image Studio** (Imagen 3 + Gemini multimodal image generation/editing, save to Gallery, share)
- **AI Video Studio** (Veo `predictLongRunning` + polling + `VideoView` playback, save/share)
- **Coding Workspace** (Python/Java/Kotlin/JS/HTML/CSS/C++/SQL, Generate/Explain/Debug/Improve, live sandboxed HTML preview)
- **Expanded Android Control** (Camera, Gallery, Maps, Settings sections, Battery & Device Info, Calendar reminders, Notification Listener, SMS & WhatsApp drafts for user approval, confirmation dialog for calls)
- **Long-term Memory** (explicit user consent, add/delete/clear) & **4 AI Personalities**
- **Dedicated Permission Manager** (individual permission explanations & controls)

## External API Requirements
- **Chat, Voice, Coding**: Gemini API key from Google AI Studio (entered in **Settings → API Configuration**, stored encrypted — never hardcoded).
- **Image Generation**: Imagen 3 (`imagen-3.0-generate-002`) or Gemini image model (Google AI billing/tier may apply).
- **Video Generation**: Veo (`veo-2.0-generate-001`) requires paid/enabled API access.

## How to Build the Installable APK
### Option 1: Cloud Build via GitHub Actions (No PC needed!)
1. Create a GitHub repository and push this folder (`JarvisAssistant/`).
2. Open the **Actions** tab → run **Build JARVIS APK** (automatically downloads Vosk EN-US model and builds `Jarvis-v2-debug-apk`).
3. Download the artifact zip, extract `app-debug.apk`, and install on your Android phone.

### Option 2: Android Studio
1. Open this folder in Android Studio (Koala/Ladybug or newer with JDK 17).
2. Optional: copy `assets/model-en-us` from your original `Jarvis-debug.apk` into `app/src/main/assets/model-en-us/` for offline wake word.
3. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Note on Signing
Because the original `debug.keystore` is not available, Android requires uninstalling the old `Jarvis-debug.apk` once before installing the newly signed v2.0 APK.
