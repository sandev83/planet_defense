# Planet Defense development log

Updated: 2026-12-12

## Repository onboarding and initial assessment

- The initial repository contained `project.md` and `.gitignore`; no Android module, Kotlin sources, build scripts, tests, assets, or pull request template were present.
- `project.md` is the authoritative specification. Core constraints are Kotlin, Android SDK, `GLSurfaceView` + OpenGL ES + custom GLSL, no runtime third-party dependencies, offline operation, and at least 500 playable campaign levels at release.
- Initial implementation assumes portrait orientation, as recommended by the specification. Revisit only with device evidence and a documented product decision.
- No Android SDK, Gradle executable, or `adb` was available on the initial PATH or standard checked locations. Gradle distribution provisioning was blocked by the execution-approval gate, and the Android SDK/Maven download host could not be resolved. The Gradle build therefore remains unverified; runtime/device acceptance also needs an Android emulator or device.
- The project pins Gradle 8.11.1 in `gradle/wrapper/gradle-wrapper.properties`, but wrapper launch scripts/JAR could not be generated without running Gradle. Use an installed Gradle 8.11.1 for now; add the standard wrapper once the required toolchain is authorized.
- No existing Android architecture or user changes were present to preserve. The initial code is kept intentionally small rather than adding unused packages.

## Implementation status

### Phase 1 — Android and OpenGL foundation

Status: Implementation present; build and runtime acceptance are still unverified.

Implemented in this onboarding change:

- Native Kotlin Android application scaffold with portrait `Activity` and `GLSurfaceView`.
- OpenGL ES 2.0 renderer with custom vertex/fragment GLSL resources, animated stars, shaded animated central planet, atmosphere, orbital lanes, and moving orbital markers.
- Tap-to-world conversion using the renderer's orthographic projection; taps trigger a visual pulse at the tapped world position.
- GL-thread shader/resource setup, context recreation through surface callbacks, and Activity pause/resume forwarding with frame-delta clamping.
- Android build configuration and permanent Copilot instructions.

Acceptance still to verify:

- Build from Gradle.
- Launch/render on an Android emulator or device; inspect resize, touch, background/resume, and context restoration.
- Confirm stable animation/performance on a representative lower/mid-range Android device.

### Phase 2 — Core combat prototype

Status: Implementation present; Gradle/test/device acceptance is blocked on the unavailable Android toolchain.

Implemented in this change:

- Added independent combat definitions and a deterministic `GameSession` with a pre-deployed Guardian, one asteroid wave, timed spawning, targeting, homing projectiles, collision, planet damage, credits/rewards, victory/defeat, pause, and restart.
- Added reusable enemy and projectile pools, generation checks for stale projectile targets, delta-time clamping, and deterministic seeded spawns.
- Connected the simulation to the GL thread and rendered the defender, asteroids, and projectiles in the OpenGL scene.
- Added native Android HUD controls for starting, pausing/resuming, and restarting the encounter; HUD shows planet health, credits, active enemy count, and measured FPS.
- Added standalone JVM combat checks and wired them into Gradle's `check` lifecycle without adding a test framework dependency.

Acceptance still to verify:

- Compile/build the Android app and execute `runCoreCombatChecks` / `check`.
- Play the encounter on an Android device/emulator and verify timing, rendering, UI-thread/GL-thread handoff, and pause/resume behavior.

### Detailed implementation roadmap

| Phase | Scope | Exit criteria |
| --- | --- | --- |
| 1. Android/OpenGL foundation | Kotlin app, GLSurfaceView, GLES2 renderer, shaders, background, planet/orbits, touch mapping, lifecycle | Gradle build succeeds; scene renders and animates; touch conversion, resize, pause/resume, and context recreation are verified. |
| 2. Core combat prototype | Modular world/session state; one defender, asteroid, projectiles, movement/targeting/combat/collision, waves, health/resources, result states, pooling and diagnostics | A deterministic encounter can be deployed, played to victory/defeat, paused/resumed, and tested. |
| 3. Cards and deployment | Native defender selection cards, valid orbital slots, selection/placement feedback, inspection, move/remove rules, basic upgrades | Player can select, deploy, inspect, move/remove where allowed, and upgrade with clear costs and state feedback. |
| 4. Entity and combat expansion | Data-driven defender/enemy catalogs; reusable attack, movement, defense, support, and special-ability behaviors; visual feedback | Initial roster and broad enemy families have distinct, testable behavior without rendering-owned game rules. |
| 5. Campaign and progression | Ten sectors, 500+ complete level definitions, waves/rewards/unlocks/stars, economy, progression, versioned offline saves, validation and difficulty review | Validator confirms 500+ playable levels, valid references/unlock chains/resources; campaign can be completed and results persist. |
| 6. Polish and optimization | Effects, transitions, audio/haptics, graphics/accessibility settings, profiling and balancing | Stable target performance and lifecycle behavior across device classes; no critical defects; complete quality gates pass. |

### Technical risks and open configuration

- **Build environment:** No SDK/Gradle/adb was detected initially. A later Gradle provisioning attempt was again blocked by the execution-approval gate; Android SDK/Maven hosts were unreachable, and the checked-in wrapper configuration still lacks its launcher scripts/JAR. Build reproducibility depends on completing that setup and making an Android SDK available in CI/developer environments.
- **Runtime verification:** GLSL and Android lifecycle code cannot be confirmed by JVM compilation alone. Emulator/device coverage is not configured yet.
- **Campaign scope:** The repository contains no campaign, progression, or save implementation. Producing 500 genuinely playable levels is a major future content and validation task; no level count is claimed at this phase.
- **Architecture growth:** The new combat session keeps rules independent of rendering. Preserve that boundary as deployment, broader content, persistence, and progression systems are added.
- **Rendering/context loss:** GLES resources are context-bound and must be recreated on each surface creation. Validate shader failures and ensure no GL work leaks onto the UI thread.
- **Touch and aspect ratio:** The renderer uses a portrait-oriented world projection. Test narrow, tall, cutout, and resized surfaces to keep touch coordinates aligned with world geometry.
- **Performance:** Star count, overdraw, effects, and later entity/particle counts need profiling on lower/mid-range hardware; add quality controls only when measurements justify them.
- **Platform policy/configuration:** Target SDK and minimum Android version are initially set conservatively in Gradle; review them against current Play requirements and actual device support before release.
- **Quality gates:** Standalone combat checks now run through `:app:runCoreCombatChecks` and are wired to `check`, but neither can execute until Gradle and the Android SDK are available. No CI workflow or emulator configuration exists yet.

## Validation record

- Initial inventory: only `.gitignore` and `project.md` were tracked.
- Initial onboarding XML parsing and `git diff --check`: passed before Phase 2 changes.
- Current Gradle build and combat checks: not run; provisioning the Gradle distribution was blocked by the execution-approval gate. No Gradle executable or Android SDK is installed.
- Android runtime/emulator checks: not run; no `adb`, emulator, or Android SDK is available.
