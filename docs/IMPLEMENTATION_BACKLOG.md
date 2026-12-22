# REALITY AI AGENT — Implementation Backlog (Execution Order)

This backlog is for implementation, not a claim that the listed capabilities already exist. Work stays on the existing `fix/android-build-and-visible-app` branch until reviewed and tested. Do not merge or publish without approval.

## P0 — Verify the shipped baseline before expanding it

1. Build/install/launch the current debug APK on an Android 10+ device.
2. Exercise every existing screen and action listed in `FEATURE_STATUS.md`.
3. Add automated tests for navigation/state, provider validation and errors, chat persistence, memory CRUD/secret rejection, task idempotency, coding path validation, ZIP export, and unavailable build-worker behavior.
4. Fix reproducible crashes, data loss, permission mistakes, and misleading UI before adding more complexity.
5. Keep emulator instrumentation isolated from the build/artifact job so an emulator boot failure cannot hide a successfully assembled APK. A failed device-test job must remain visibly failed; never convert it to a pass.

## P1 — Real agent core (highest product priority)

Implement a working, bounded agent runtime rather than a chatbot screen with an agent label.

- Typed task model: request, intent, plan, steps, tool calls, approval gates, artifacts, usage/cost metadata, and terminal state.
- Orchestrator: classify requests, build a short plan, select registered specialist capabilities, execute steps, handle cancellation/timeouts, and summarize verified outcomes.
- Capability registry: each tool declares input/output schema, permissions, cost class, network requirement, and whether user approval is required.
- Tool executor: schema validation, allowlisted dispatch, per-step deadlines, bounded retries only for transient errors, idempotency keys, and structured errors.
- Approval broker: show the exact action, target, data, and expected cost before consequential actions; no model-generated action runs merely because it appears in text.
- Verification agent: inspect actual returned files/results, test tool outputs against contracts, and refuse to report success without evidence.
- Event log: show queued/running/waiting-for-approval/succeeded/failed/cancelled states and redact secrets.
- Hindi, English, and Hinglish intent and follow-up tests; ask one focused clarification when required.

Acceptance: tests prove a request is routed to the right registered tool, denied tools never execute, approvals gate sensitive actions, cancellation stops work, timeouts terminate, and success summaries match actual artifacts/results.

## P2 — Provider and model routing

- Provider-neutral adapters for text chat, structured tool calling, vision, image generation, video generation, speech-to-text, text-to-speech, and real-time voice.
- Capability discovery per model/provider; never assume every model supports every modality or tool protocol.
- Secure BYOK storage on-device for local use; production shared-service secrets stay server-side.
- Normalize authentication, invalid model, quota, policy, timeout, network, and malformed-output errors.
- Track provider, model, latency, tokens/usage where supplied, and estimated/actual cost where available.
- Fair-use limits and explicit consent before potentially chargeable jobs. No unlimited-free inference promise.

Acceptance: adapter contract tests, mock-provider tests, malformed response tests, quota/error tests, secret-redaction tests, and a provider capability matrix.

## P3 — Specialist agents

### Coding agent
Repository/workspace inspection, safe patch application, test planning, isolated build/test worker, logs, artifacts, cancellation, and ZIP/Git export. Never execute arbitrary model shell commands inside the Android app. Worker must enforce CPU, memory, wall-time, disk, network, and output limits.

### Research and web agent
Search, source capture, citations, source freshness, conflicting-source handling, and evidence-backed summaries. Clearly distinguish retrieved facts from inference.

### Vision agent
Analyze only user-selected images/video frames or explicitly consented screen captures. Return observations with uncertainty; do not infer sensitive attributes.

### Media agent
Image edit/generation, video generation jobs, audio generation/processing, job polling, cancellation, retries, artifact preview, and export through real provider adapters. No fake placeholder outputs.

### Android assistant agent
Only registered Android intents/actions; request runtime permissions just in time; show visible capture state for MediaProjection; keep microphone off until user starts voice. Respect Android sandbox limits.

### Verification agent
Validate generated files, media metadata/playability, build exit codes, upload status, and action receipts. A generated plan is not a completed action.

Acceptance for each specialist: unit/contract tests, failure-path tests, real output evidence, and clear unavailable state when its backend/provider is absent.

## P4 — Creator and editing suite

1. Manual non-destructive timeline editor first: import, tracks, trim, split, reorder, crop/aspect, speed, transitions, titles/captions, audio/volume, preview, save/reopen, export.
2. Add keyframes, pan/zoom, and chroma key only with a verified rendering implementation.
3. AI editing agent analyzes selected media, proposes a timeline/edit decision list, previews changes, and waits for approval before rendering.
4. YouTube/Instagram metadata assistant inspects actual selected media and drafts localized metadata.
5. Publishing through official OAuth/API only, with account/destination/visibility preview and final confirmation.

Acceptance: timeline math tests, audio/video sync tests, export integrity/playback tests, interrupted-render recovery tests, and publishing sandbox/authorization tests where official test facilities exist.

## P5 — Public multi-user service and production hardening

Authenticated accounts, server-side per-user authorization, secure data separation, encrypted storage, provider proxy, quotas, abuse controls, audit logs, privacy export/deletion, observability, incident handling, and transparent cost controls.

Do not expose a public multi-user launch until isolation and security tests pass. Local owner IDs are not production authentication.

## Definition of done for every backlog item

- Source code is implemented and reviewed.
- Automated unit/contract/integration tests are added and pass.
- Android UI/device tests are run where relevant.
- Failure cases and permission-denial paths are tested.
- Actual artifacts/results are verified.
- Feature status and known limitations are updated.
- No feature is marked complete solely because its screen or button exists.
