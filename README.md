# Saudiakar ERP – Android app

<img src="docs/icon.png" width="96" align="right">

Android app for **Saudiakar ERP** (real estate and accounting management) by Quantum Billing, LLC.

- **Connect with a QR code.** On first launch the app asks you to connect your application using the scanner. The scanned system address is saved, so next time the app opens it directly.
- **Demo:** try it with [the demo system](https://aqary.quantum-billing.com/aqary) (user `a`, password `a`).
- Pull to refresh, file uploads, report downloads, offline/error screen, Arabic and English.
- Google code scanner: no camera permission needed.

Website: https://codejq.github.io/saudiakar-android/ · [Privacy policy](https://codejq.github.io/saudiakar-android/privacy.html)

## Build

GitHub Actions builds a signed AAB/APK on every push (`.github/workflows/android.yml`).
Pushing a tag `v*` also publishes to Google Play when the `GOOGLE_PLAY_JSON_KEY` secret is set.

Secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, `ANDROID_KEYSTORE_TYPE`, `GOOGLE_PLAY_JSON_KEY`.
