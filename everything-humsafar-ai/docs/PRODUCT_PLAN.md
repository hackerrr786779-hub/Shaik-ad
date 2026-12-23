# Product plan

## Product principle
Build a real, permission-respecting assistant. Never claim a capability is implemented until its code exists and it has been tested.

## Main Agent first
- Conversation experience: text first, then voice.
- Agent orchestration: classify intent, plan, ask for confirmation when needed, execute only supported actions, and report outcomes.
- Provider layer: configurable cloud model adapter; secrets supplied outside source control.
- Safety and privacy: user-visible permissions, least privilege, no hidden device control.

## Later modules
- Coding Agent: workspace-scoped file operations and controlled build/test workflows.
- Research Agent: sourced web research and transparent uncertainty.
- Creative Studio: video, image, and audio modules, built only after the Main Agent foundation.

## Device baseline
Android 10+ is the initial target. Resource-heavy model inference should be cloud-backed unless device capability is explicitly measured.
