# REALITY AI AGENT — Product and Technical Architecture

## Product definition

REALITY AI AGENT is intended to be a permission-based personal AI work agent and creator workspace, not merely a chatbot. It should combine conversation, task planning, specialist tools, project workspaces, media production, and user-confirmed actions.

This is a target architecture. Components described here are not necessarily implemented; see [FEATURE_STATUS.md](FEATURE_STATUS.md) for the audited implementation status.

## Core architecture

### 1. Agent orchestrator
- Accept a user request and classify it as conversation, research, coding, media, device action, or publishing.
- Build a bounded plan and identify required permissions, providers, files, and costs.
- Route tasks to specialist agents/tools.
- Track each step as queued, running, succeeded, failed, cancelled, or awaiting approval.
- Verify output artifacts and report evidence rather than assuming success.

### 2. Specialist agents
- **Conversation / reasoning:** multilingual Hindi, English, and Hinglish dialogue.
- **Coding:** inspect repositories, edit files, run tests/builds through an isolated worker, and package outputs.
- **Vision:** inspect user-selected images/video frames and explain visible content.
- **Video editing:** turn an edit brief into a non-destructive timeline and render/export it.
- **Image generation:** create and revise images through a real image provider.
- **Video generation:** submit jobs to real providers, poll job state, retrieve outputs, and expose failures.
- **Audio:** speech recognition, speech synthesis, music/audio processing, and generation where licensed and supported.
- **Research:** retrieve current information with source tracking.
- **Device actions:** execute only registered actions after permission and confirmation checks.
- **Verification:** check files, build results, media outputs, and action outcomes.

### 3. Provider adapter and model router
Use provider-neutral interfaces rather than hard-coding one vendor. Separate capabilities:
- Text/reasoning and tool calling
- Code generation/review
- Image understanding
- Image generation/editing
- Video generation/editing
- Speech-to-text
- Real-time speech conversation
- Text-to-speech
- Search/retrieval

Routing must consider capability, latency, quality, availability, region, user configuration, quota, and price. Model names are configuration, not promises. A provider adapter must expose supported features and structured errors. Retry only transient failures; do not endlessly retry quota, policy, invalid-input, or unavailable-model errors.

### 4. Android permission broker
- Ask only for permissions needed by the current task.
- Explain why before the Android permission prompt.
- Keep microphone off unless the user activates voice.
- For screen observation, use Android's user-visible MediaProjection consent flow and show active capture state.
- Use Accessibility only as a separately explained, optional feature if a legitimate supported use case requires it; never use it to bypass app security or automate sensitive actions without confirmation.
- Respect Android sandbox boundaries. Ordinary apps cannot silently inspect every other app's private data or gain total control of the device.
- Provide revocation and a visible activity history.

### 5. Creator media pipeline
A real video editor requires:
- Media picker/import and project asset management
- Timeline with tracks, trim, split, reorder, crop, aspect ratio, speed, transitions, text/captions, audio, volume, keyframes, zoom/pan, and preview
- Chroma key only when the rendering implementation supports it
- Non-destructive edit decision list / project format
- Background rendering with progress, cancellation, recoverable failures, and storage checks
- Export presets and an actual playable output file
- A test suite for timeline math, audio/video sync, rotation, frame rate, and export integrity

AI-assisted editing should first inspect user-selected media, propose an edit plan, and ask for approval when the plan changes the source or adds effects. The editor should support manual editing as well as AI automation.

### 6. Publishing pipeline
- Integrate official OAuth and publishing APIs where the platform permits.
- Let the agent inspect the selected final video and draft platform-specific title, description, hashtags, and tags.
- Show the exact account, destination, visibility, caption, and media before the user confirms upload.
- Track upload/processing status and return the platform URL only after confirmed success.
- Do not request or store social account passwords.

### 7. Coding execution infrastructure
- Keep project files in a scoped workspace.
- Run builds/tests in an isolated remote worker, not by executing arbitrary model-generated shell commands inside the Android app.
- Enforce CPU, memory, time, network, disk, and output limits.
- Return logs, exit code, artifact metadata, and test results.
- Require confirmation before destructive file operations or publishing generated code.
- Validate archives and paths against traversal and secret leakage.

### 8. Privacy, security, and public service
- Local app storage is not equivalent to public multi-user authentication.
- A public service requires backend authentication, server-side per-user authorization, encrypted storage, secret management, audit logs, abuse controls, quotas, deletion/export workflows, and incident response.
- Keep provider keys on a secure backend for shared service use; never embed shared secrets in the APK.
- Clearly disclose which content leaves the device and which provider receives it.
- Keep optional memory user-controlled and editable/deletable.
- Defensive security tools must not claim device-wide protection or attacker attribution without evidence.

## Cost and reliability policy

- Keep the app itself free to use where feasible, but do not promise unlimited third-party inference, video generation, storage, or rendering.
- Use transparent fair-use limits, local processing where practical, provider free tiers where available, and optional user-owned keys where appropriate.
- Show estimated or actual usage/cost before expensive jobs when provider data permits.
- Make failed generation jobs visible, preserve user inputs, and offer safe retry or alternate-provider options.
- Never claim "generation cannot fail"; external providers, networks, quotas, and content rules can fail.

## Delivery sequence

1. Stabilize and verify the existing Android baseline and APK installation.
2. Establish truthful feature registry, architecture boundaries, provider interfaces, and task state.
3. Implement a real orchestrator and provider routing with secure configuration.
4. Complete reliable chat and user-controlled voice.
5. Build permission broker and narrowly scoped Android actions.
6. Add isolated coding build/test worker and verified project export.
7. Build the manual non-destructive video editor first; then AI edit-plan execution.
8. Add image/video/audio generation adapters and real artifact handling.
9. Add official social publishing integrations with explicit final approval.
10. Add authenticated multi-user backend, quotas, observability, privacy controls, and production hardening.

Each stage requires automated tests and a visible user-verifiable deliverable before it is called complete.
