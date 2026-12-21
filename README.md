# REALITY AI AGENT

Native Android application built with Kotlin, Jetpack Compose, Material 3, Room, and Gradle. Android 10 and newer are supported (`minSdk 29`); the project compiles against API 35.

## Implemented features

- Dashboard with navigation to chat, local memory, safe Android actions, settings, and clearly marked future studios.
- Persistent conversations: create/select chats, search history, timestamps, clear one or all histories, and retry a failed provider response.
- Local development chat provider works without internet or credentials. Its response is explicitly a development response, not an AI model.
- Optional OpenAI-compatible chat-completions provider with configurable endpoint/model and ordinary (non-streaming) responses.
- User-approved memory entries are kept separately from conversation history. Users can add, edit, search, and delete entries. Relevant entries are added to provider context; credential-like text is rejected before saving.
- Optional Android speech recognition and text-to-speech are connected to the chat. Transcript text is shown for review before sending.
- Explicit allowlisted actions: open a named installed app, open an HTTP(S) URL, and schedule a reminder. Reminder scheduling requires confirmation and uses Android notifications. Actions are never inferred from or executed as arbitrary model output.
- Tasks track pending, running, completed, and failed states in Room; completed task IDs are not executed twice.
- Theme and language preferences, voice controls, provider settings, and local history/memory management.
- Coding Agent project workspace with real starter files for Android, Kotlin, Java, web, static HTML/CSS/JavaScript, Python, simple 2D Canvas games, and a Python fallback for general programming projects.
- Structured JSON-only Coding Agent tool protocol for plans, generated files, clarifications, and a bounded AI review pass. File writes are path-validated, size-limited, kept in app-private storage, and checked for common credential patterns.
- Project file listing, viewing/editing/deletion, task history, cancellation/resume, and ZIP export through Android's document picker.
- Room schema version 3 adds owner-scoped project/task metadata and migrates version 1/2 data without deleting existing conversations, memories, or assistant tasks.

Image, video, audio-editing, avatar, natural-language execution of Android actions, streaming chat, and on-device model inference are not implemented.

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

## Coding Agent and project workspace

Open **Coding Agent** from the dashboard, create a project, choose a project type, and enter a task in Hindi, English, or Hinglish. A real starter project is created locally immediately. Planning and custom code generation require an OpenAI-compatible provider that supports chat completions and JSON-object response mode (`response_format: json_object`); the local development response is not a model and cannot generate custom code. The agent can ask for one essential clarification, validate its registered tool calls, write files, request a bounded AI review, and retain task status for resuming after cancellation or process interruption.

Project files live outside Room at `filesDir/coding-projects/<uuid>/`; Room stores project metadata, task requests/plans, status, and progress only. The workspace restricts relative paths, blocks repository/build metadata and common secret-file names, limits files to 128 KiB each and 2 MiB per project, and checks generated content for common token/private-key patterns. Project export writes a ZIP to a location selected through Android's Storage Access Framework. Exported source is user-controlled; inspect it before running or publishing.

Templates provide genuine starter source for Android Compose, Kotlin/JVM, Java, web, static HTML/CSS/JavaScript, Python, and a keyboard-controlled Canvas game. “General programming” currently starts with a Python fallback; an AI provider may recommend code, but the selected project type is not silently changed. Templates and generated files have not been built by this app.

`CodingBuildWorker` and `GitIntegration` are explicit extension points. The shipped build worker reports **unavailable** and performs no compilation or execution; Git integration is also not connected. No AI-provided shell commands are registered or executed. A future remote build worker must isolate each workspace, enforce CPU/memory/time/output limits, authenticate jobs, clean up cancelled/completed workspaces, and return build logs/test reports before the UI can claim a build succeeded.

## Public-product security status

Project/database queries are filtered by a local owner scope, and app-private files are separated by random project IDs. This is single-installation separation, **not multi-user authentication or production multi-tenancy**. There is no account service, server-side authorization, remote project store, or backend build worker. The current BYOK provider key is entered on the device and encrypted with Android Keystore; a public hosted service must keep its own provider credentials behind an authenticated backend/proxy and must not ship service keys in the APK. User content sent to an external provider is subject to that provider's policies.

## Data and privacy

Room schema version 3 migrates version 1 conversations/messages and version 2 memory/action task data without destructive reset. Coding project files are separate from Room and chat history. Conversation history remains distinct from user-approved memory. Relevant memory text is sent to the configured external provider as prompt context; coding task requests and bounded source excerpts are also sent when coding generation/review is requested. Use local mode if you do not want chat or coding content sent to a provider. Android system backups may include conversation history, memories, coding project files, and task metadata; the encrypted provider credential preference is excluded. No request bodies, API keys, or message content are written to logs.

## Build and tests

Requirements: JDK 17, Android SDK Platform 35/build tools, Android Gradle Plugin 8.7.3, and Gradle 8.9 (the checked-in wrapper downloads Gradle). A reproducible GitHub Actions workflow at `.github/workflows/android.yml` installs JDK 17 and Android SDK 35, runs JVM tests and `assembleDebug`, then runs the migration instrumentation test on an Android emulator.

```shell
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
```

Unit tests cover provider validation/error handling, memory secret filtering, and task validation/idempotency. The Android instrumentation migration test verifies existing Phase 1 chat data survives the Room upgrade and the new memory table works.

The workspace/compiler-independent suite additionally tests structured coding tool validation, file traversal/secret/size protections, project ZIP export, starter templates, clarification/resume, and the explicit unavailable-build result. `connectedDebugAndroidTest` requires an emulator or device. The Coding Agent's **Build / test** action currently returns `UNAVAILABLE`; source creation, review, and export do not imply compilation.

The target device is a Redmi Note 7 (Android 10, 4 GB RAM). Speech recognition, TTS voices, app visibility, and reminder delivery are mediated by Android/device services and can vary by device settings and battery policy. Scheduled reminders are not restored after a device reboot. In this development environment, Google Maven DNS (`dl.google.com`) is unavailable and Android SDK Platform 35 is not installed; use the checked-in CI workflow or a configured Android build environment for full Android compilation/instrumentation verification.
