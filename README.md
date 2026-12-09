# وظيفتي — Saudi Job Navigator (Android)

Saudi Job Navigator is a native Android application written in Kotlin and Jetpack Compose. It helps a signed-in user search Saudi job portals, import job listings, prepare application material, and track application progress.

## Current architecture

- **Android:** Kotlin, Jetpack Compose, Navigation Compose, AndroidX lifecycle and Credential Manager.
- **Authentication and data:** Firebase Authentication and user-scoped Cloud Firestore documents.
- **AI:** A shared provider router can use Microsoft Foundry or Firebase AI Logic / Gemini for job import, job matching, cover letters, outreach, career advice, interview preparation, search recommendations, and application-pipeline analysis. If Foundry is selected but a request fails, Gemini is used as fallback.
- **Live listings:** Optional JSearch integration. The app also supports portal deep links, manual job import, and exact-URL duplicate protection in the user-scoped application repository.
- **Local AI credentials:** The Foundry API key is encrypted with Android Keystore and stays on the device. Separate phone, email, and LinkedIn profile fields are not added to routine AI prompts; the app appends the saved contact signature locally to cover letters. The job context and CV summary needed for a requested task are still sent to the selected provider. For a publicly distributed product, use an authenticated server-side proxy instead of shipping a provider key in a mobile client.

## AI provider setup

1. Open the **AI** tab in the app.
2. Choose Google Gemini or Microsoft Foundry.
3. For Foundry, keep the prefilled resource endpoint or replace it with your Foundry HTTPS endpoint, then enter the exact deployment name configured in that resource.
4. Enter the Foundry API key and save. The key is encrypted with an Android Keystore AES-GCM key; it is never stored in the repository.
5. If a Foundry request fails, the same task automatically falls back to Gemini.

The resource endpoint is prefilled from the previous Velocity Agent implementation. The deployment field is intentionally blank: enter the exact deployment name shown in your Foundry resource. A model catalog name and a deployment name are not necessarily identical.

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

Configure live JSearch access in **AI → JSearch** using your own RapidAPI key. The key is encrypted with Android Keystore and stored only on that device; no developer/shared JSearch key is compiled into the APK. The key is sent to RapidAPI when you request live listings and can be extracted from a compromised or rooted device while the app is in use. For a broadly distributed product, prefer an authenticated server-side proxy with per-user rate limits.

### Release signing

Debug builds use Gradle's standard local debug signing configuration. Release builds are signed only when all of these Gradle properties or environment variables are provided:

- `RELEASE_STORE_FILE`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Do not commit a keystore or its passwords. Without release signing values, the release APK is unsigned and is not ready for installation.

## Career Operations evaluation (experimental, not wired into app UI)

The Python Career Operations Engine and local ingestion pipeline are deterministic screening and record-keeping components; they do not submit applications or contact employers. `PATH_A_AUTO` means eligibility checks passed only. Every external action still requires explicit user approval and a separate confirmation record.

Run the regression suite with:

```bash
python3 -m unittest -v test_career_ops.py test_chimera_job_pipeline.py test_chimera_api.py
```

The optional HTTP evaluation API binds to `127.0.0.1` by default, exposes only `/health` and authenticated `/career/evaluate`, and requires a `CHIMERA_API_TOKEN` of at least 32 characters. Generate and provide the token through a secret manager or secure local environment; never commit it. The included server is plain HTTP and is not suitable for direct remote exposure. Remote use requires a properly configured HTTPS-terminating reverse proxy, network controls, and secret provisioning. The Android client class is not yet connected to a screen or given a production token provider/backend URL.

The ingestion pipeline uses the Career Operations database directly and keeps rejected or invalid listings out of the jobs table. Its batch idempotency keys are durable; an interrupted batch is intentionally left marked for operator review rather than replayed automatically. Optional CHIMERA orchestration runtime modules are not included, so this is not a verified end-to-end CHIMERA OS integration.

## Safe application workflow

The Android application prepares content and opens the official application destination. It does not silently submit job applications. Review generated answers and confirm each application yourself.

## Development notes

- Run the Firestore rules suite with `npm ci && npm run test:firestore` (requires JDK 17 for the emulator).
- Run Android checks with `./gradlew :app:testDebugUnitTest :app:assembleDebug`.
- Keep personal contact details in the user's private profile, not in source code.
- Never commit API keys, Firebase configuration, signing keys, or local environment files.
- Generated Gradle caches and build outputs are ignored.
