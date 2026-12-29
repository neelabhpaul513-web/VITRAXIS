# VITRAXIS — Public Android App

This is the user-facing Android application. It does not include Studio administrator controls.

## Build locally

Open this folder in Android Studio. Configure the backend URL in `gradle.properties` or pass `-PvitraxisBackendUrl=https://YOUR-WORKER.workers.dev`, then build `:app:assembleDebug`.

The source project uses Android Gradle Plugin 8.5.2, Gradle 8.7, Kotlin 1.9.24, Java 17, and Android SDK 34. The GitHub Actions workflow installs these build tools and builds `:app:assembleDebug` without using the GitHub Gradle cache.

## GitHub Actions

The workflow is `.github/workflows/main.yml`. It runs on pushes, pull requests, and manual dispatch. Successful runs publish `VITRAXIS-User-App-debug-apk`; all runs publish `VITRAXIS-User-App-build-diagnostics` when logs are available.

Optional repository secret: `VITRAXIS_BACKEND_URL` (Cloudflare Worker base URL). Never place Groq or Gemini provider API keys in this Android project.

See `CI_FIX_NOTES.md` for patch details and limitations.

The Cloudflare Worker must be deployed separately. Never put Groq or Gemini provider API keys in this Android project.
