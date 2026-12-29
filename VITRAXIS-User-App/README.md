# VITRAXIS — Public Android App

This is the user-facing Android application. It does not include Studio administrator controls.

## Build
Open this folder in Android Studio, configure the backend URL in `gradle.properties` or pass `-PvitraxisBackendUrl=https://YOUR-WORKER.workers.dev`, then build `:app:assembleDebug`.

The Cloudflare Worker must be deployed separately. Never put Groq or Gemini provider API keys in this Android project.
