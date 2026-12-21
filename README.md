# REALITY AI AGENT

Native Android application built with Kotlin, Jetpack Compose, Material 3, Room, and Gradle. Android 10 and newer are supported (`minSdk 29`); the project compiles against API 35.

## Phase 1 and 2 features

- Dashboard with navigation to chat, local memory, safe Android actions, settings, and clearly marked future studios.
- Persistent conversations: create/select chats, search history, timestamps, clear one or all histories, and retry a failed provider response.
- Local development chat provider works without internet or credentials. Its response is explicitly a development response, not an AI model.
- Optional OpenAI-compatible chat-completions provider with configurable endpoint/model and ordinary (non-streaming) responses.
- User-approved memory entries are kept separately from conversation history. Users can add, edit, search, and delete entries. Relevant entries are added to provider context; credential-like text is rejected before saving.
- Optional Android speech recognition and text-to-speech are connected to the chat. Transcript text is shown for review before sending.
- Explicit allowlisted actions: open a named installed app, open an HTTP(S) URL, and schedule a reminder. Reminder scheduling requires confirmation and uses Android notifications. Actions are never inferred from or executed as arbitrary model output.
- Tasks track pending, running, completed, and failed states in Room; completed task IDs are not executed twice.
- Theme and language preferences, voice controls, provider settings, and local history/memory management.

Image, video, audio-editing, avatar, automation from natural-language responses, streaming chat, and real on-device/cloud model inference are not implemented.

## Configure an AI provider

1. Open **Settings → AI provider → OpenAI-compatible**.
2. Enter the complete chat-completions endpoint (for example `https://api.openai.com/v1/chat/completions`) and model name.
3. Enter an API key if the endpoint requires one, then save. The key is encrypted with an AES key held by Android Keystore; it is not stored in plain-text preferences or logged. Android backup rules exclude the encrypted credential preference because its key is device-bound.
4. Choose **Local development** to use the offline development response instead. No external provider is contacted in that mode.

Remote endpoints must use HTTPS. HTTP is accepted only for local development hosts. Using an API provider may incur costs determined by that provider; no paid service is required by the app itself. The app does not validate provider-specific model availability until a request is made.

## Voice services and permissions

- Speech input requests `RECORD_AUDIO` only when the user taps **Speak**. Android `SpeechRecognizer` and installed recognition services determine available languages and whether recognition works offline.
- Text-to-speech uses Android `TextToSpeech`; voice/language data must be installed and supported by the device.
- The configured speech language tag (default `en-IN`, e.g. `hi-IN`) is sent to Android speech services. Hindi, English, or Hinglish availability is not guaranteed by the app.
- `POST_NOTIFICATIONS` is requested on Android 13+ only when confirming a reminder. Opening apps/websites requires no special permission.
- The manifest declares internet access for the optional provider and launcher-intent visibility for app launching. No Accessibility, root, or hidden Android APIs are used.

## Data and privacy

Room schema version 2 migrates the existing version 1 conversations/messages without destructive reset. New memory entries and assistant-task state are stored in separate tables. Conversation history remains distinct from user-approved memory. Relevant memory text is sent to the configured external provider as prompt context; use local mode if you do not want chat or memory content sent to a provider. Android system backups may include conversation history and memories; the encrypted provider credential preference is excluded. No request bodies, API keys, or message content are written to logs.

## Build and tests

Requirements: JDK 17, Android SDK Platform 35/build tools, Android Gradle Plugin 8.7.3, and Gradle 8.9 (the checked-in wrapper downloads Gradle).

```shell
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
```

Unit tests cover provider validation/error handling, memory secret filtering, and task validation/idempotency. The Android instrumentation migration test verifies existing Phase 1 chat data survives the Room upgrade and the new memory table works.

The target device is a Redmi Note 7 (Android 10, 4 GB RAM). Speech recognition, TTS voices, app visibility, and reminder delivery are mediated by Android/device services and can vary by device settings and battery policy. Scheduled reminders are not restored after a device reboot in this phase.
