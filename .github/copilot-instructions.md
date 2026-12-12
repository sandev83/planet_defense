# Planet Defense development instructions

## Product and architecture

- Treat the root `project.md` as the authoritative product and technical specification.
- This is an offline, single-player Android space-defense game. The released campaign must contain at least 500 complete, playable levels; never describe planned or generated-but-unvalidated levels as complete.
- Write application and game code in Kotlin. Use Android SDK APIs, Kotlin/JDK standard libraries, Gradle, and the Android Gradle Plugin only. Do not add a game engine, runtime framework, third-party library, online service, analytics, or ads SDK without an explicit product decision.
- Keep the gameplay scene in Android `GLSurfaceView` using OpenGL ES 2.0 as the baseline and custom GLSL shaders. Native Android views may host menus, cards, and HUD; do not render game-world objects in those views.
- Preserve the established architecture. Keep game rules and data independent of rendering; render from game state, and send UI/touch commands to the GL thread with `queueEvent` or an equivalent thread-safe queue.
- Prefer focused packages and classes for app, UI, game, input, world/entities, systems, rendering, content, progression, storage, audio, and debug features. Create these as needed; do not add empty scaffolding.
- Keep levels, waves, enemy/defender definitions, rewards, and balance values data-driven. Build reusable behavior strategies/systems rather than growing unit-specific conditional chains.

## Android and rendering requirements

- Keep all OpenGL calls and GL resource creation/destruction on the GL thread. Reload all GL resources in `onSurfaceCreated`; handle resize, context loss, pause, and resume.
- Use a consistent world coordinate system and the same camera/projection mapping for rendering and touch conversion. Keep portrait orientation unless device testing justifies a documented change.
- Use delta-time animation, clamp frame deltas after interruptions, and ensure pause/resume does not advance simulation unexpectedly. Avoid blocking the UI or render thread and avoid per-frame allocations.
- Validate shader compile/link status and report readable errors. Keep shader source in project resources. Use alpha blending and reusable geometry/buffers where appropriate.
- Maintain responsive layouts, safe-area awareness, comfortable touch targets, readable contrast, and accessibility-ready text/resources.

## Implementation and quality workflow

- Before changing a subsystem, inspect its existing code and nearby call sites; preserve useful work and integrate unrelated worktree changes.
- Work in small, compiling vertical slices. Implement real behavior rather than completion-shaped placeholders.
- Add focused tests for new game logic, campaign validation, lifecycle/input behavior, and persistence when those features are introduced. Do not add a testing library without approval.
- Validate with the smallest relevant Gradle build/test command and report failures or unavailable device/runtime verification honestly. Do not claim runtime behavior solely because code compiles.
- For campaign completion, provide catalog validation for unique IDs, 500+ levels, valid references, non-empty waves, reachable unlocks, nonnegative costs/rewards, and feasible starting resources. Test that levels can actually be played through results and progression.
- Keep `DEVELOPMENT_LOG.md` current with implemented phases, files, actual validation results, limitations, and next work. Never mark a phase complete until its acceptance criteria are verified.
- Do not silently relax the specification or change core architecture. Record conflicts, assumptions, and technical risks, then choose the smallest compliant solution.
