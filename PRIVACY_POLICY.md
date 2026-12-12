# Privacy Policy — AAHIX AI v3.0

**Founder & Developer:** Mohammed Yousuf Aahix  
**Effective Date:** December 2026  

AAHIX AI ("Your Intelligent Personal Assistant.") respects your privacy and handles permissions transparently.

## 1. Permissions & Data Use
- **Microphone (`RECORD_AUDIO`)**: Activated only when you tap to start a voice session, tap speech-to-text, or explicitly enable Wake Word mode. Audio is streamed over encrypted TLS (`wss://`) to our backend relay strictly to process your request.
- **Camera (`CAMERA`)**: Activated only when you tap to open camera vision or capture a photo. Frames are analyzed only for your current prompt.
- **Contacts & Phone (`READ_CONTACTS`, `CALL_PHONE`)**: Requested at runtime only if you invoke contact search or calling tools; phone calls and WhatsApp drafts always require explicit confirmation.
- **Live Weather Lookups**: City names you query are sent to Open-Meteo and OpenStreetMap Nominatim to fetch live temperature, humidity, wind, and forecast data.

## 2. Storage & Security
- Conversation history and settings remain locally on your device (`DataStore` / browser `localStorage`) and can be cleared anytime in Settings.
- All external AI API keys stay strictly on the server and are never included in the Android APK/AAB or frontend code.
- AAHIX AI does not sell personal data or display third-party advertising trackers.

## 3. Contact
For privacy inquiries or data deletion questions, contact **Mohammed Yousuf Aahix** (`yousufayaan45@gmail.com`).
