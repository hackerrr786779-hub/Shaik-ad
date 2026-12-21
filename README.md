# REALITY AI AGENT

Native Android application foundation built with Kotlin, Jetpack Compose, Material 3, Room, and Gradle.

## Requirements

- JDK 17
- Android SDK Platform 35 and Android build tools
- Android Gradle Plugin 8.7.3 / Gradle 8.9

The app supports Android 10 and newer (`minSdk 29`). No network permission, API key, or paid service is required. The chat is intentionally backed by a clearly labelled local development provider; it is not a connected AI model.

## Build and test

From the repository root, run:

```shell
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The local database stores the default conversation and its messages in Room. Theme and language preferences are stored locally with Android preferences. Feature areas that are not part of Phase 1 are labelled as planned and open an honest status screen.
