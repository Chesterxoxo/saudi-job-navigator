# وظيفتي — Saudi Job Navigator (Android)

Saudi Job Navigator is a native Android application written in Kotlin and Jetpack Compose. It helps a signed-in user search Saudi job portals, import job listings, prepare application material, and track application progress.

## Current architecture

- **Android:** Kotlin, Jetpack Compose, Navigation Compose, AndroidX lifecycle and Credential Manager.
- **Authentication and data:** Firebase Authentication and user-scoped Cloud Firestore documents.
- **AI:** Firebase AI Logic / Gemini for career coaching, cover letters, interview preparation and recommendations. Microsoft Foundry is available as an additional provider for structured job import and job-match analysis.
- **Live listings:** Optional JSearch integration. The app also supports portal deep links, manual job import, and exact-URL duplicate protection in the user-scoped application repository.
- **Local AI credentials:** The Foundry API key is encrypted with Android Keystore and stays on the device. For a publicly distributed product, use an authenticated server-side proxy instead of shipping a provider key in a mobile client.

## AI provider setup

1. Open the **AI** tab in the app.
2. Choose Google Gemini or Microsoft Foundry.
3. For Foundry, check the prefilled base endpoint and deployment name against your Azure AI Foundry resource.
4. Enter the Foundry API key and save. The key is encrypted with an Android Keystore AES-GCM key; it is never stored in the repository.
5. If Foundry is unavailable, structured job import and job-match analysis automatically fall back to Gemini.

The default endpoint and deployment are carried over from the previous Velocity Agent implementation. Verify the exact model deployment name in your Foundry resource before selecting Foundry.

## Build requirements

- JDK 17
- Android SDK 36
- Gradle wrapper 9.3.1
- Android Gradle Plugin 9.1.1
- Kotlin Gradle Plugin 2.4.21

### Firebase

The Firebase Google Services plugin expects `app/google-services.json`. Download the configuration for application ID `com.aistudio.saudijobnav.qxkmtp` from the Firebase Console and place it at `app/google-services.json`. It is intentionally ignored by Git.

The GitHub Actions build can use the `GOOGLE_SERVICES_JSON_B64` repository secret. When absent, CI generates a temporary placeholder config for compile checks only; that placeholder cannot authenticate to Firebase.

### JSearch (optional)

The optional JSearch key can be supplied through the existing Secrets Gradle Plugin configuration. Keep local `.env` files out of Git.

### Release signing

Debug builds use Gradle's standard local debug signing configuration. Release builds are signed only when all of these Gradle properties or environment variables are provided:

- `RELEASE_STORE_FILE`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Do not commit a keystore or its passwords. Without release signing values, the release APK is unsigned and is not ready for installation.

## Safe application workflow

The application prepares content and opens the official application destination. It does not silently submit job applications. Review generated answers and confirm each application yourself.

## Development notes

- Keep personal contact details in the user's private profile, not in source code.
- Never commit API keys, Firebase configuration, signing keys, or local environment files.
- Generated Gradle caches and build outputs are ignored.
