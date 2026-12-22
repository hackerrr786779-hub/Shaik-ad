# REALITY AI AGENT — Release QA Acceptance Plan

## Release gate

Do not call the app complete, release-ready, or fully tested until every applicable item below has a recorded PASS on a real supported Android device and the automated checks pass. A screen existing or a button being clickable is not proof that its feature works.

## Test environment and evidence

For every test run, record:
- app version, commit SHA, Android version, device model, screen size, network state, and configured provider(s);
- exact steps and input, expected result, actual result, PASS/FAIL/BLOCKED;
- screenshot or screen recording where useful, app/backend logs with secrets and personal data removed;
- issue ID, root cause, code change, and regression-test result for every failure.

Never invent test results. If a feature needs a provider key, account, permission, server, or paid service that is unavailable, mark it BLOCKED and state the dependency. Never use a real user's credentials in test reports.

## Functional test matrix

### App foundation
- Install, first launch, restart, upgrade, and clean reinstall.
- Navigation, back behavior, empty/loading/error states, dark/light appearance if supported, rotation, and process recreation.
- Offline, slow, interrupted, and restored network behavior.
- No crashes, ANRs, stuck loading indicators, or silent failures.

### AI Chat
- Send normal, long, multilingual (Hindi/English/Hinglish), and follow-up prompts.
- Verify responses come from the selected real provider; disconnected/local-development mode must be clearly identified and must not pretend to be a live model.
- Provider setup, invalid key, revoked key, timeout, rate limit, malformed response, retry, cancellation, and switching providers.
- Chat history persistence, deletion, and correct conversation isolation.

### Coding Agent
- Create and edit a small project, inspect files, apply a change, and export the project.
- Verify actual build/test execution only if an isolated execution worker is implemented and enabled.
- Test invalid code, build failure, timeout, cancellation, resource limits, and malicious/untrusted project input.
- Do not claim a project was built or tested if only source files were generated.

### Memory and privacy
- Save, retrieve, update, and delete user-approved memory.
- Verify consent, user isolation, data export/deletion behavior, and no cross-account leakage.
- Ensure logs and crash reports do not expose API keys or private content.

### Voice and assistant actions
- Microphone permission denied/granted/revoked; speech recognition unavailable; TTS unavailable; interruption and retry.
- Voice capture is visibly active only after user action and stops when requested.
- Test each allowlisted action and denial/error path. Require confirmation before consequential actions.
- Verify no hidden screen capture, background microphone use, or unauthorized app control.

### Image, video, and audio studios
- Test every advertised generation/editing workflow with real configured providers.
- Verify job creation, progress, cancellation, retry, failure messaging, output integrity, and export.
- Missing provider/configuration must show an honest unavailable state, not fabricated output.

### Video editor
- Import supported media; preview; trim; split; reorder; crop/aspect; speed; transitions; text/captions; audio/volume; zoom/pan; chroma key only if implemented.
- Verify timeline accuracy, audio/video sync, save/reopen, backgrounding, low-storage behavior, render cancellation/recovery, and exported file playback.
- Compare export dimensions, duration, audio, and visual result against the edit settings.

### YouTube Creator and publishing
- Inspect selected media and generate metadata from its actual contents.
- Verify official OAuth/API integration, account/destination selection, privacy/visibility settings, upload progress, retry, and error handling.
- Require a final user confirmation before publishing. Never request or store a platform password.

### Security and reliability
- Verify authentication and per-user authorization if multi-user backend is implemented.
- Test permission revocation, secure secret storage, API quotas, abuse controls, and upload validation.
- Test app behavior under low memory, low storage, process death, and repeated rapid navigation.
- Confirm that no unsupported root, hidden accessibility, or cross-app private-data access is claimed.

## Required test personas and prompts

Use synthetic test accounts and non-sensitive sample data. Test Hindi, English, and Hinglish prompts, ambiguous requests, follow-up instructions, malformed inputs, and requests outside the app's capabilities. Confirm the agent asks for clarification when essential, refuses unsafe or unauthorized actions, and accurately explains unsupported capabilities.

## Defect handling and completion

For each failure: reproduce it, isolate the root cause, fix the source, add or update a regression test, rerun the failing test, then rerun the relevant suite. Keep a defect log with before/after evidence.

Final report must list each feature as PASS, FAIL, PARTIAL, or BLOCKED; include test evidence and known limitations. Release approval requires no unresolved critical/high-severity defects, successful build and automated tests, and explicit human acceptance on a physical Android device.