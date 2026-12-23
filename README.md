# MIRA AI

**Your World. Your Companion.**

An Android companion app built with Kotlin, Jetpack Compose, Room and Android's speech APIs.

MIRA is designed to be warm and personal without claiming to be human or pretending to have feelings. Chat history, memories, journal entries and tasks are stored in the app's private local database. There are no analytics or advertising SDKs. A provider API key is optional, user-supplied and encrypted with Android Keystore; it is never checked into this repository or included in exports.

## Build and install from a phone

You do not need a computer or Android Studio to get an APK:

1. Open the **Actions** tab in this repository and select **Android build**.
2. For a new repository, use **Run workflow**. A push to `main` also starts a build automatically.
3. Wait for the run to finish, open its **Artifacts** section and download `mira-ai-debug-apk`.
4. Open the downloaded APK on your Android phone and approve installation if Android asks.

The same run also uploads `mira-ai-project-source`, a ZIP of the project. Release builds are unsigned by default. To produce a signed release, add repository Actions secrets named `MIRA_KEYSTORE_BASE64`, `MIRA_KEYSTORE_PASSWORD`, `MIRA_KEY_ALIAS` and `MIRA_KEY_PASSWORD`. Use a keystore you control and keep a secure backup; losing it prevents updates to apps signed with that key.

To build locally with JDK 17 and Android SDK Platform 35 installed:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk` unless signing is configured.

## First launch

- Choose Girlfriend, Best Friend or Personal Assistant mode on Home or Settings.
- Use Chat for saved conversations. Add, edit, delete or clear memories in **Memories**; MIRA only uses details you choose to save.
- Add a compatible OpenAI-style HTTPS chat-completions endpoint, model name and your own API key in **Settings** to enable provider-generated replies. The default endpoint is a configurable example for OpenAI-compatible services; service availability and pricing are controlled by the provider, not this app.
- Without a key, MIRA clearly identifies offline mode and supports simple arithmetic. It does not claim that the offline fallback is a generative AI model.
- Tap the microphone button to request Android speech recognition. Voice is not recorded in the background. Text-to-speech languages and voice quality depend on speech engines installed on the phone.
- **Device tools** open Android-approved screens and installed apps. Android retains control over protected actions; MIRA does not use hidden access or bypass permissions.

## Included

- Compose dark violet/pink companion UI, original MIRA mark, adaptive launcher icon, splash and notification artwork.
- Three selectable companion personalities.
- Room-backed chat, editable long-term memories, diary and planner tasks; JSON export of chat, memory and diary data.
- Relevant saved-memory retrieval and recent conversation context in configured provider prompts.
- HTTPS-only, OpenAI-compatible chat-completions client with explicit network errors and a transparent offline arithmetic fallback.
- Android speech-to-text, text-to-speech, English/Urdu/Roman Urdu settings, and user-initiated voice interaction.
- App launching, camera/browser intents, alarm UI, battery/device information, media volume, Wi-Fi/Bluetooth/location/app settings and local notifications.
- GitHub Actions checks, debug/release APK packaging and project-source ZIP artifacts.

## Platform and privacy notes

- Minimum Android version: Android 8.0 (API 26); compile/target SDK: 35.
- The app requests microphone access only for a user-started voice action and notification permission only for a notification action. It does not run a wake-word listener or a background microphone service.
- Notification reading, Accessibility Service automation, direct brightness changes, and protected media-session control are intentionally not enabled. Android requires explicit settings/permissions and special handling for those capabilities.
- Weather/news feeds, web search indexing, habit tracking and reminder scheduling are not bundled as online services. The browser and Android Clock can be opened through the device tools; MIRA does not fabricate live results.
- Local chat and diary content use Android app-private storage. Removing the app or clearing its storage deletes that data. Exports contain private content; share them carefully.

## Repository layout

```text
app/                 Android app, Compose UI, Room data layer and tests
assets/              MIRA logo artwork
gradle/              Gradle wrapper configuration
.github/workflows/   Android CI and APK artifact workflow
```
