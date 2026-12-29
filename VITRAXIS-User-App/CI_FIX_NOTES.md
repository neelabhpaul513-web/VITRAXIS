# VITRAXIS User App — CI repair notes

## What this patch changes

- Adds a GitHub Actions workflow at `.github/workflows/main.yml`.
- Uses current Node 24-compatible major releases of checkout, setup-java, Gradle setup, and artifact upload actions.
- Disables Gradle's GitHub Actions cache for this build so a cache-service outage cannot prevent cache restore/save steps.
- Pins the build environment to Java 17 and Gradle 8.7, which matches the project's Android Gradle Plugin 8.5.2 configuration.
- Installs Android SDK platform 34 and Build Tools 34.0.0.
- Emits a Gradle stack trace and preserves the complete build output as an artifact.
- Uploads the debug APK separately when the build succeeds.

## Apply to the GitHub repository

Copy `.github/workflows/main.yml` from this ZIP to the repository root at `.github/workflows/main.yml`, replacing the existing workflow file of the same name. The workflow detects whether the Android project is at the repository root or in a `VITRAXIS-User-App/` subfolder. Commit and push the change to `main` (or another branch); the workflow runs on push, pull request, or manual dispatch.

Optional: create a repository Actions secret named `VITRAXIS_BACKEND_URL` containing only the Cloudflare Worker base URL. Do not add Groq or Gemini provider keys to this public Android repository.

## Important limitation

The screenshots establish that the old workflow encountered GitHub cache-service errors and used deprecated action runtimes. They do not show the first compiler error from the `Build debug APK` step. This patch removes the cache dependency and improves diagnostics, but it cannot certify the Kotlin/Android source compiles until GitHub runs the workflow. If that build still fails, download the `VITRAXIS-User-App-build-diagnostics` artifact; `build.log` will contain the first actionable Gradle error and stack trace.
