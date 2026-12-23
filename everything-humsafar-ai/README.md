# Everything Humsafar AI

Android-first, multilingual personal AI assistant. The first delivery target is a reliable Main AI Agent; additional agents and creative studios follow after the core is tested.

## Project status

**Foundation stage — not a production-ready AI assistant yet.** The current Android app contains a starter Compose screen and project configuration. Chat inference, voice interaction, persistent memory, agent execution, and device automation are not implemented yet.

## Technology

- Kotlin and Jetpack Compose
- Android 10+ (minimum SDK 29)
- Gradle 8.9 and JDK 17
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Compose BOM 2024.12.01

## Project structure

- `app/`: Android application, manifest, resources, and tests
- `docs/PRODUCT_PLAN.md`: product architecture and staged plan
- `.github/workflows/everything-humsafar-android.yml`: hosted build, unit-test, and APK-artifact workflow

## Build

The GitHub Actions workflow installs Gradle 8.9 and JDK 17, then runs:

```sh
gradle testDebugUnitTest assembleDebug
```

The debug APK is uploaded as a workflow artifact after a successful build. A local Gradle wrapper is not currently committed; the hosted workflow intentionally uses the Gradle setup action.

## Security and permissions

Do not commit API keys, passwords, signing keys, or private credentials. Device actions must use Android's user-granted permissions and clearly explain what they do. No hidden control or permission bypass is part of this project.

## Development order

1. Verify foundation build and tests.
2. Implement Main AI conversation and provider interfaces.
3. Add secure configuration and bounded conversation state.
4. Add voice and multilingual interaction.
5. Add permission-based Android actions.
6. Build Coding and Research agents, then creative modules.

Existing repository files outside `everything-humsafar-ai/` are kept separate and are not part of this project.
