# AAHIX AI v3.0 — Android & Play Store Preparation Guide

**Founder:** Mohammed Yousuf Aahix  
**Tagline:** *"Your Intelligent Personal Assistant."*  
**Version:** 3.0 (`versionCode = 3`, `versionName = "3.0"`)  

---

## 1. Included in This Package
- **Jetpack Compose + Material 3 UI** (`MainScreen`, `OnboardingScreen`, `SettingsScreen`, `AahixOrb`)
- **Secure Backend Relay Client** (`GeminiLiveManager` via `wss://` — zero API keys inside APK/AAB)
- **Audio & Wake Word Engine** (`AudioManager`, `BackgroundAudioService`, `WakeWordManager`)
- **Runtime-Gated Device Permissions** (`PermissionManager`, `DeviceToolExecutor`, `usesCleartextTraffic="false"`)
- **Privacy Policy Draft** (`PRIVACY_POLICY.md`)

---

## 2. Signed Android App Bundle (`.aab`) for Google Play Store
Google Play requires a **signed `.aab`** (not an unsigned APK or CI test keystore):

1. Create your **private upload keystore** (keep the `.jks` file and passwords backed up safely — never commit them to Git):
   ```bash
   keytool -genkeypair -v -keystore aahix-upload.jks -alias aahix-upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Build the release Android App Bundle:
   ```bash
   ./gradlew bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`
3. Sign in Android Studio (**Build > Generate Signed Bundle / APK > Android App Bundle**) or via `jarsigner`:
   ```bash
   jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 \
     -keystore aahix-upload.jks app/build/outputs/bundle/release/app-release.aab aahix-upload
   ```

---

## 3. Checklist Before Submitting to Google Play Console
- [x] `applicationId`: `com.mohammedyousuf.aahix` (`minSdk 26`, `targetSdk 35`, `versionCode 3`, `versionName 3.0`)
- [x] `usesCleartextTraffic="false"` (HTTPS/WSS encrypted networking only)
- [x] Runtime permissions & Privacy Policy text prepared (`PRIVACY_POLICY.md`)
- [ ] Host `PRIVACY_POLICY.md` at a public HTTPS URL for Google Play Console
- [ ] Sign `app-release.aab` with your private upload keystore & opt in to Play App Signing
- [ ] Complete Google Play Data Safety & Foreground Service Microphone declaration
- [ ] Test `.apk` / internal test `.aab` on physical Android devices and upload Play Store screenshots
