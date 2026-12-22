# REALITY AI AGENT — Cross-Platform Delivery Plan

## Product requirement

The product target is one coherent REALITY AI AGENT experience across Android phones/tablets, iPhone/iPad, desktop browsers, Windows, macOS, and Linux. The current repository is **not** cross-platform yet: it is a native Android application. This document defines the migration path; it does not claim that iOS, desktop, or web builds already exist.

## Recommended architecture

Keep platform UI and operating-system integrations separate from shared product logic.

- **Shared core:** task orchestration, capability routing, provider contracts, prompt/context handling, usage accounting, validation, and platform-independent domain models.
- **Android client:** native Android UI and Android-only features (Room, notifications, speech services, MediaProjection, document picker).
- **iOS client:** a separate iOS app with Apple permission APIs, Keychain, background-task constraints, speech APIs, and App Store-compliant publishing.
- **Web client:** responsive browser app for supported chat, coding workspace, media job management, and account settings. Use progressive enhancement; do not promise browser access to private device apps or unrestricted filesystem.
- **Desktop clients:** package the shared web experience or build dedicated desktop shells for Windows/macOS/Linux. Local file/build integrations must be explicit, sandboxed, and permission-gated.
- **Backend:** authenticated API, user-scoped data, provider proxy, quotas, job queue, artifact storage, audit events, and isolated build/render workers. Do not put service-wide AI keys in client apps.

A Kotlin Multiplatform shared domain layer is a candidate for reuse, but adopting it must be validated against the current Android code and dependencies before moving production code. Compose UI, Room, Android services, and platform-specific APIs must not be assumed to compile on iOS or desktop.

## Device tiers and adaptive operation

Support should be based on capability profiles, not a single heavy app configuration.

### Low-resource phones (including 1–2 GB RAM)

- Keep the client shell lightweight; avoid loading multiple large models or media pipelines into RAM.
- Use paginated history, bounded caches, small thumbnails, lazy screen loading, and cancellable background work.
- Prefer server-side inference when the user has a connection and has consented; do not require an on-device LLM.
- Make video preview/export resolution and concurrent jobs adaptive to available memory/storage.
- Provide a text-first mode and clearly disable features that the device cannot safely handle.
- Handle process death and low-storage errors without losing saved project metadata.

A 1–2 GB device cannot be guaranteed to run every advanced editing or AI model workload locally. The goal is that the app remains usable for lightweight tasks and offloads supported heavy work to the backend.

### Desktop and high-capability devices

- Offer larger workspaces, multi-pane editing, keyboard shortcuts, and optional local integrations.
- Keep expensive model inference and rendering behind provider/worker interfaces with visible quotas and cost estimates.
- Never assume unlimited CPU, GPU, memory, bandwidth, or free provider usage.

## Network and data policy

An unlimited mobile data plan does not remove provider rate limits, server costs, storage limits, battery use, or device memory constraints. The client must support offline drafts and resumable transfers, but must not silently upload large files.

Before uploads or paid provider jobs, show the selected files, destination/provider, approximate size, and estimated cost when available, then require user confirmation. Use chunked/resumable upload, retry transient failures with bounded backoff, and expose cancellation/deletion controls.

## Delivery sequence

1. **Stabilize current Android baseline:** keep JVM tests/build green; separate emulator infrastructure failures from application failures; test on a physical Android device.
2. **Extract shared domain contracts:** move pure Kotlin domain models, routing, validation, and orchestration away from Android-specific dependencies with contract tests.
3. **Define backend API and identity:** authentication, per-user authorization, provider proxy, quota/cost tracking, job queue, and artifact lifecycle. Threat-model before public launch.
4. **Build responsive web client:** shared API contracts, accessible responsive UI, progressive enhancement, and browser capability detection.
5. **Add iOS client:** implement native permission, storage, speech, notifications, and media integration; test on supported iPhone/iPad versions.
6. **Add desktop packaging/integrations:** Windows, macOS, and Linux builds, secure local file access, and isolated local build/render workers.
7. **Optimize device tiers:** automated performance budgets for low-memory Android devices and representative older iPhones/laptops; graceful feature fallback.
8. **Cross-platform release gate:** build, automated tests, accessibility, privacy/security, offline/reconnect, upgrade, and physical-device tests on every supported platform.

## Acceptance criteria

- A platform is supported only after a reproducible build and tested install/launch on that platform.
- Every platform implements the same core task/provider contracts or documents a deliberate capability difference.
- Low-memory tests measure peak memory, startup, scrolling, cancellation, process recreation, and storage pressure.
- Large uploads and chargeable jobs require explicit confirmation and report progress, errors, and cancellation.
- No feature is labelled universal if it depends on an unavailable OS API, provider, device codec, permission, or backend.
- The release matrix lists OS versions and devices actually tested. Do not claim “every phone/computer” without bounded compatibility targets and evidence.
