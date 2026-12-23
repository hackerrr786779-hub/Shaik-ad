# Product plan

## Product principle
Build a real, permission-respecting assistant. Never claim a capability is implemented until its code exists and it has been tested.

## Stage 0 — Android foundation
- Kotlin, Jetpack Compose, Android 10+ baseline.
- Reproducible JDK 17 / Gradle 8.9 hosted build.
- Unit-test and APK artifact workflow.
- Resource, manifest, release configuration, and project documentation.

## Stage 1 — Main AI Agent (first functional milestone)
- Text conversation UI and conversation state.
- Provider-neutral model interface and configurable cloud provider adapter.
- Secure configuration: credentials supplied through runtime configuration or server-side secrets, never source control.
- Intent classification, bounded planning, and explicit confirmation before consequential actions.
- Error, timeout, retry, and offline-state handling.

## Stage 2 — Voice and multilingual experience
- Android speech input and text-to-speech behind user-visible controls.
- Language detection and response-language selection.
- Clear microphone and audio permissions and lifecycle handling.

## Stage 3 — Permission-based Android interaction
- AccessibilityService only when user explicitly enables it in Android settings.
- Explain every capability and limitation; no stealth control or permission bypass.
- Start with safe, user-confirmed app-launch and navigation actions.

## Later modules
- Coding Agent: workspace-scoped file operations and controlled build/test workflows.
- Research Agent: sourced web research and transparent uncertainty.
- Creative Studio: video, image, and audio modules, built only after the Main Agent foundation.

## Device baseline
Android 10+ is the initial target. Resource-heavy model inference should be cloud-backed unless device capability is explicitly measured.

## Current truth
The repository currently has a starter Compose screen and Android build foundation. It does not yet contain a working AI chat backend, model credentials, voice pipeline, persistent memory, or Android automation implementation.
