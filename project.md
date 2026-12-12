# PROJECT.md --- Planetary Defense

## 1. Project overview

**Working title:** Planetary Defense\
**Platform:** Android\
**Language:** Kotlin\
**Rendering:** `GLSurfaceView` + OpenGL ES + custom GLSL shaders\
**Genre:** 2D space strategy / tower defense / planet defense\
**Primary mode:** Single-player campaign with at least 500 progressively
harder levels.

Build an original mobile game inspired by the planetary-defense genre.
The player protects a home planet (or moon) from waves of hostile
objects approaching from space. The player deploys defensive and support
spacecraft, upgrades the defense network, and adapts to different enemy
compositions and attack patterns.

The game must feel polished: smooth motion, readable combat, responsive
touch controls, satisfying impact effects, clear progression, and
attractive selection/deployment cards.

This document is the product and technical source of truth. Implement
the project in small, testable stages. Do not silently replace the
required rendering architecture or introduce third-party dependencies.

## 2. Non-negotiable technical constraints

1.  Use **Kotlin** for all application and game code.
2.  The game scene must be rendered through Android's
    **`GLSurfaceView`** using **OpenGL ES** and custom **GLSL shaders**.
3.  Do not use game engines or additional third-party
    frameworks/libraries. In particular, do not add Unity, Unreal,
    libGDX, Korge, Compose, or external physics/animation engines.
4.  Use Android SDK APIs and Kotlin/JDK standard libraries only. Gradle
    and the Android Gradle Plugin are build tooling, not runtime game
    frameworks.
5.  Keep the Android UI separate from the OpenGL game renderer. Native
    Android views may be used for menus, dialogs, HUD overlays, and
    cards; the actual gameplay scene is rendered by `GLSurfaceView`.
6.  Prefer a data-driven design: levels, enemy definitions, defender
    stats, waves, rewards, and balance parameters must be represented as
    Kotlin data/configuration rather than hard-coded into rendering
    logic.
7.  The game must support a minimum of **500 playable campaign levels**
    at launch. Do not implement only a handful of levels and label the
    rest as planned.
8.  Target smooth, stable gameplay at 60 FPS on a reasonable range of
    Android devices. Adapt rendering quality when required by device
    capability.
9.  Avoid blocking the UI thread or OpenGL render thread with file I/O,
    expensive calculations, or level generation.
10. Do not use network access, analytics SDKs, ads SDKs, or online
    services unless explicitly requested in a later product decision.

## 3. Core gameplay

### 3.1 Main objective

Protect the central home world from incoming threats. Enemies enter from
the outer area of the scene and attempt to collide with, bombard, orbit,
or otherwise damage the protected world.

The player builds a defense formation by selecting available units from
cards and placing them into valid orbital/defense slots. Units attack
automatically according to their weapon type, range, cooldown, target
priority, and special abilities.

The player wins by surviving all waves and meeting the level's victory
conditions. The player loses when the planet's health reaches zero or a
special defeat condition is met.

### 3.2 Core gameplay loop

1.  Show level briefing: threat types, wave count, recommended defense
    hints, and rewards.
2.  Present the defender selection cards.
3.  Let the player deploy available defenders into valid slots around
    the planet.
4.  Start the incoming enemy waves.
5.  Defenders automatically acquire and attack targets.
6.  Player uses limited tactical abilities, if available.
7.  Enemies are destroyed, blocked, diverted, or reach the planet.
8.  Resolve victory/defeat, calculate rewards, and show progression.
9.  Unlock new defenders, upgrades, enemy types, and the next levels.

### 3.3 Controls

-   Tap a defender card to select it.
-   Tap a valid deployment slot to place the selected defender.
-   Drag a deployed defender to another valid slot when the game rules
    permit it.
-   Tap a deployed defender to show its information and available
    actions.
-   Use clear visual feedback for selected cards, valid slots, invalid
    placements, range, cooldown, and insufficient resources.
-   Provide pause, resume, restart, and speed controls if supported by
    the current game mode.
-   All interactive targets must be comfortable to use on a phone
    screen.

### 3.4 Resources and economy

Use a simple, understandable economy: - **Energy / credits:** earned
from destroying enemies and completing waves. - **Deployment cost:**
each defender has a cost. - **Upgrade cost:** increases with level and
upgrade tier. - **Reward:** credits, unlock progress, and optional stars
based on performance.

The exact values must be data-driven and balanced through configuration.
Avoid pay-to-win mechanics. The initial version should be fully playable
offline.

## 4. Defenders: support and protection spacecraft

Create a varied roster of spacecraft. Each unit must have a distinct
silhouette, role, weapon behavior, stats, and upgrade path. Start with a
practical roster and design the data model so more units can be added
without rewriting combat code.

Suggested initial roster:

  -----------------------------------------------------------------------
  Unit                    Role                    Primary behavior
  ----------------------- ----------------------- -----------------------
  Interceptor             Fast defense            Rapidly attacks small,
                                                  fast targets

  Guardian                General-purpose defense Balanced range, damage,
                                                  and fire rate

  Heavy Cannon            Heavy defense           Slow, powerful shots
                                                  against large targets

  Missile Frigate         Guided attack           Launches homing
                                                  missiles at selected
                                                  enemies

  Laser Platform          Precision defense       Continuous or pulsed
                                                  beam with high accuracy

  Flak Cruiser            Area defense            Explodes near groups of
                                                  small enemies

  Shield Ship             Protection support      Projects a shield that
                                                  absorbs incoming damage

  Repair Ship             Planet support          Repairs a limited
                                                  amount of planet health
                                                  over time

  Radar / Scout Ship      Detection support       Reveals stealth units
                                                  and increases targeting
                                                  range

  EMP Ship                Control support         Temporarily disables or
                                                  slows selected enemies

  Carrier                 Tactical support        Launches small
                                                  autonomous interceptor
                                                  drones

  Gravity Ship            Control support         Creates a field that
                                                  slows or redirects
                                                  enemies
  -----------------------------------------------------------------------

Each defender should define: - Stable unique ID and display name. - Role
and rarity/tier, if used. - Cost and unlock requirement. - Health,
armor, and/or shield values. - Attack range and targeting rules. -
Damage, fire rate, projectile speed, and cooldown. - Special ability and
its cooldown/cost. - Upgrade levels and stat scaling. - Visual asset
identifiers, animation parameters, and sound identifiers (sound can be
added later). - Card description and concise tactical recommendation.

Defender behavior must be implemented through reusable components or
strategies, not a large chain of unit-specific conditionals.

### 4.1 Defender upgrades

Allow upgrades to improve selected attributes such as damage, range,
fire rate, shield capacity, repair rate, or ability cooldown. Upgrade
effects must be visible in the unit card and in gameplay.

Do not make every unit a simple damage-per-second variation. Preserve
meaningful tactical trade-offs.

## 5. Enemy roster

Enemies must differ in size, speed, durability, behavior, threat level,
and the way they interact with the planet and defenders.

### 5.1 Asteroids and space debris

Include multiple asteroid classes: - Small, fast asteroid. - Medium
asteroid. - Large, slow, high-health asteroid. - Armored / metallic
asteroid with damage resistance. - Volatile asteroid that explodes into
fragments. - Fragmenting asteroid that splits into smaller asteroids
when destroyed. - Ice asteroid that applies a temporary slowing or
freezing effect to a defense unit or area. - Radioactive / toxic
asteroid that causes damage over time after impact. - Crystal asteroid
that grants bonus resources when destroyed. - Cluster or asteroid swarm
consisting of many small objects.

Asteroid size must be visually readable and correspond to collision
radius and durability. Use controlled randomness for rotation,
trajectory, and spawn variation without making levels unfair or
impossible.

### 5.2 Other celestial bodies

Include hostile moons and planets: - Small hostile moon with moderate
health. - Fast moon with an unusual trajectory. - Armored moon with high
durability. - Hostile planet that requires sustained fire. - Planet with
a protective shield that must be disabled first. - Multi-stage planet
that releases smaller threats when damaged or destroyed. - Comet-like
body with a tail and high speed.

Large celestial enemies should feel different from asteroids: distinct
movement, health presentation, attack patterns, and encounter pacing.

### 5.3 Alien invaders and destroyers

Include several alien enemy classes: - Scout: fast, weak, and difficult
to hit. - Fighter: attacks defenders and can change direction. - Bomber:
targets the planet with high-impact attacks. - Destroyer: heavily
armored large enemy. - Carrier: deploys smaller alien craft. - Shield
Drone: protects nearby enemies. - Repair Drone: restores enemy health. -
Stealth Invader: periodically becomes hard to target; countered by
radar/scout support. - Saboteur: temporarily disables a defender. -
Boss: multi-phase enemy with distinct attack patterns and clear
telegraphs.

Alien enemies should have recognizable silhouettes and readable attack
cues. Avoid visual effects that hide important gameplay information.

### 5.4 Enemy behavior model

Each enemy definition should support: - Health, armor, shield, speed,
and collision radius. - Movement/path behavior. - Targeting or attack
behavior. - Damage dealt to the planet and/or defenders. - Resistances
and vulnerabilities. - Spawn weight and level unlock. - Reward value. -
Visual and animation parameters. - Optional phases, splitting, spawning,
stealth, shielding, or status effects.

Use a reusable behavior system (for example, movement, attack, defense,
and special-ability components) so new enemies can be added through data
and small behavior implementations.

## 6. Campaign: minimum 500 levels

Implement at least **500 complete levels**, divided into themed sectors.
Difficulty must rise gradually, with occasional easier recovery levels
and milestone boss encounters.

Suggested campaign structure:

  ------------------------------------------------------------------------
  Sector                                      Levels Theme / progression
  --------------------- ---------------------------- ---------------------
  1\. Inner Orbit                              1--50 Tutorials, basic
                                                     asteroids, simple
                                                     defense

  2\. Debris Belt                            51--100 Faster and larger
                                                     asteroid combinations

  3\. Frozen Expanse                        101--150 Ice hazards, slowing
                                                     effects, mixed waves

  4\. Rogue Moons                           151--200 Hostile moons,
                                                     armored celestial
                                                     bodies

  5\. Alien Frontier                        201--250 Scout, fighter,
                                                     bomber, and shield
                                                     enemies

  6\. Nebula Conflict                       251--300 Visibility
                                                     challenges, stealth,
                                                     mixed threats

  7\. Destroyer Armada                      301--350 Heavy alien ships,
                                                     carriers, coordinated
                                                     attacks

  8\. Planetfall                            351--400 Hostile planets,
                                                     multi-stage enemies,
                                                     complex waves

  9\. Deep Space Siege                      401--450 Elite combinations,
                                                     resource pressure,
                                                     advanced bosses

  10\. Final Frontier                       451--500 Full roster,
                                                     demanding
                                                     compositions, final
                                                     boss sequence
  ------------------------------------------------------------------------

### 6.1 Level requirements

Every level must contain: - Unique level ID and campaign position. -
Sector/theme. - Difficulty rating. - Starting resources. - Defender
availability or restrictions, if any. - One or more waves with defined
spawn groups. - Spawn intervals and pacing. - Victory and defeat
conditions. - Reward definition. - Optional performance objectives for
one to three stars. - Optional boss or special encounter configuration.

### 6.2 Difficulty progression

Difficulty must be controlled by a combination of: - Enemy health,
speed, armor, and damage. - Number and composition of enemies. - Number
of simultaneous threats. - Spawn intervals and wave duration. - Enemy
synergies and special abilities. - Starting resources and deployment
restrictions. - Boss phases and environmental hazards.

Do not scale every enemy stat linearly. Introduce mechanics gradually,
then combine previously introduced mechanics in later levels.

Suggested progression: - Levels 1--10: teach controls and core defense
concepts; only a few enemy types. - Levels 11--50: introduce basic
defender roles and simple mixed waves. - Levels 51--150: introduce
asteroid variants, support ships, and tactical choices. - Levels
151--250: introduce hostile moons and alien units. - Levels 251--350:
introduce stealth, shields, carriers, and enemy support synergies. -
Levels 351--450: introduce multi-stage threats, elite waves, and complex
combinations. - Levels 451--500: test mastery of the full roster and
culminate in a multi-phase final encounter.

### 6.3 Level data and validation

Store level definitions in local structured data (JSON is acceptable if
parsed using Android/Kotlin standard facilities; alternatively use
Kotlin data declarations). Do not require a third-party serialization
library.

Create a level validation utility that checks: - IDs are unique and
level count is at least 500. - Every referenced enemy and defender ID
exists. - Wave counts and spawn amounts are valid. - Rewards and costs
are non-negative. - No level is accidentally empty. - All required
unlock dependencies are reachable. - There are no impossible
deployment/resource configurations.

Create a difficulty review report or debug screen that exposes enemy
count, estimated threat, available resources, and progression metrics
per level.

## 7. Cards and game UI

The game must include polished cards for selecting, adding, inspecting,
and upgrading defenders.

### 7.1 Defender selection cards

Each card should show: - Ship illustration or rendered icon. - Name and
role. - Short tactical description. - Deployment cost. - Key stats (for
example damage, range, fire rate, shield/repair value). - Unlock state
and upgrade tier. - Selected, unavailable, locked, and
insufficient-resource states.

Cards should have smooth transitions and clear touch feedback. Use a
horizontal or vertical scrollable list that works on common phone aspect
ratios.

### 7.2 Deployment and inspection

-   Selected card is visually highlighted.
-   Valid deployment slots are highlighted in the game scene.
-   Invalid placement shows immediate feedback.
-   Tapping a deployed ship opens a compact detail card/panel.
-   Provide upgrade, move, and remove actions where allowed.
-   Show upgrade cost and before/after stat changes.

### 7.3 HUD and menus

Include: - Main menu. - Campaign / sector map and level selection. -
Level briefing. - In-game HUD: planet health, resources, wave progress,
pause, and speed. - Defender selection panel. - Defender detail/upgrade
panel. - Pause menu. - Victory and defeat screens. - Settings:
music/effects volume, vibration toggle, graphics quality, and
language-ready text resources. - Tutorial prompts for first-time
mechanics.

Use native Android UI for menus and panels if useful, but keep all world
objects, combat, projectiles, particles, and world-space effects in the
OpenGL scene. Avoid mixing Android view rendering into the OpenGL world
renderer.

## 8. Visual direction and animation

Create a polished 2D space aesthetic with layered depth: - Dark space
background with stars and subtle nebulae. - Central planet with animated
atmosphere, surface details, and a readable health indicator. - Distinct
orbital lanes or deployment slots. - Spacecraft with recognizable
silhouettes and smooth movement. - Asteroids with rotation and varied
surface details. - Alien units with distinct animation language. -
Projectiles, beams, explosions, shields, hit flashes, debris, and damage
indicators.

### 8.1 Animation requirements

-   Use delta-time-based animation; never tie movement to frame count.
-   Interpolate movement and transitions smoothly.
-   Use easing for card transitions, selection effects, panels, and
    deployment animations.
-   Add subtle idle motion to ships and the planet.
-   Animate projectiles and impacts with clear timing and readable
    trajectories.
-   Use particle effects for explosions, engine trails, shield hits, and
    debris.
-   Avoid excessive screen shake or flashing. Provide restrained effects
    and respect device performance.
-   Handle pause/resume without simulation time jumping.
-   Clamp or safely handle unusually large frame deltas after app
    backgrounding.

### 8.2 Visual consistency

Define a shared style guide for: - Color palette and faction colors. -
Shape language for each unit class. - UI typography and spacing. - Card
dimensions and hierarchy. - Health, shield, cooldown, and rarity
indicators. - Animation durations and easing curves.

Use generated procedural geometry or simple original vector-like shapes
initially; the architecture must allow replacing them with sprite
textures later without changing gameplay logic.

## 9. Rendering architecture: GLSurfaceView + OpenGL ES

### 9.1 Required Android rendering setup

-   Create a custom `GLSurfaceView`.
-   Implement `GLSurfaceView.Renderer`.
-   Request an OpenGL ES context supported by target devices; use
    **OpenGL ES 2.0 as the baseline** unless a documented device
    requirement justifies a higher version.
-   Implement custom vertex and fragment shaders in GLSL.
-   Keep rendering on the GL thread.
-   Use `queueEvent` or a thread-safe command/input queue to pass
    changes from the Android UI thread to the GL thread.
-   Handle surface creation, size changes, context loss, and resource
    reloading correctly.

### 9.2 Renderer responsibilities

The renderer should: - Clear the frame and establish projection/view
transforms. - Draw background layers. - Draw planet and
orbital/deployment guides. - Draw defenders and enemies. - Draw
projectiles and beams. - Draw particle effects. - Draw world-space
health bars, selection indicators, and effects. - Batch compatible
geometry where practical to reduce draw calls. - Maintain a clear render
order and avoid unnecessary state changes.

### 9.3 Shader and geometry approach

Use a small internal rendering toolkit: - Shader program
compilation/linking and error reporting. - Reusable vertex buffers. -
Basic textured and untextured geometry. - Alpha blending for particles
and effects. - Transform utilities for position, rotation, scale, and
camera mapping. - Primitive drawing for circles, rings, lines, polygons,
and simple sprites. - Optional framebuffer effects only when supported
and performant.

Write and maintain GLSL shader source files in the Android project
assets or raw resources. Validate shader compile/link status and log
readable errors. Provide a simple fallback shader/material if an
optional effect fails.

### 9.4 Coordinate system

Use a consistent world coordinate system independent of screen pixels.
Convert touch coordinates into world coordinates using the same
camera/projection transform used for rendering.

Support portrait and landscape only according to the final game design
decision; default to **portrait orientation** for one-handed mobile play
unless implementation testing shows a clear reason to change it. Keep
layout responsive to aspect ratio and safe areas.

### 9.5 Performance

-   Target 60 FPS.
-   Reuse buffers and objects; avoid per-frame allocations.
-   Use object pools for projectiles, enemies, and particles.
-   Cap particle counts and active object counts by quality level.
-   Use delta time and fixed-step simulation where needed for stable
    gameplay.
-   Separate simulation updates from draw calls.
-   Profile on a lower/mid-range Android device.
-   Expose debug metrics: FPS, frame time, entity counts, draw calls,
    and particle count.

## 10. Game architecture

Keep modules/classes focused and decoupled. Suggested package structure:

``` text
com.example.planetdefense/
  app/
    MainActivity.kt
    GameApplication.kt
  ui/
    MainMenuScreen.kt
    CampaignScreen.kt
    LevelBriefingScreen.kt
    GameHudView.kt
    DefenderCardView.kt
    DefenderDetailsView.kt
    ResultScreen.kt
    SettingsScreen.kt
  game/
    GameSurfaceView.kt
    GameRenderer.kt
    GameLoop.kt
    GameSession.kt
    GameState.kt
    GameConfig.kt
    input/
      InputHandler.kt
      TouchEvent.kt
    math/
      Vector2.kt
      Matrix4.kt
      Geometry.kt
    world/
      GameWorld.kt
      Planet.kt
      OrbitalSlot.kt
      Entity.kt
      Transform.kt
    entities/
      Defender.kt
      Enemy.kt
      Projectile.kt
      Particle.kt
    systems/
      MovementSystem.kt
      TargetingSystem.kt
      CombatSystem.kt
      CollisionSystem.kt
      WaveSystem.kt
      ResourceSystem.kt
      UpgradeSystem.kt
      ParticleSystem.kt
    abilities/
      ShieldAbility.kt
      RepairAbility.kt
      EmpAbility.kt
      GravityAbility.kt
    rendering/
      ShaderProgram.kt
      Mesh.kt
      SpriteBatch.kt
      TextureManager.kt
      Camera2D.kt
      RenderLayers.kt
      materials/
  content/
    DefenderCatalog.kt
    EnemyCatalog.kt
    CampaignCatalog.kt
    LevelDefinition.kt
    WaveDefinition.kt
  progression/
    PlayerProfile.kt
    ProgressionManager.kt
    RewardCalculator.kt
  storage/
    SaveRepository.kt
    LocalSaveStore.kt
  audio/
    AudioManager.kt
  debug/
    DebugOverlay.kt
    LevelValidator.kt
```

This is a suggested logical structure, not a requirement to create empty
files for every item at the beginning. Add classes when their
responsibilities are needed.

### 10.1 Simulation model

Use an entity/system approach or another similarly modular design: -
Entities hold state and identity. - Systems update movement, targeting,
combat, collisions, waves, and effects. - Rendering reads state but does
not own gameplay rules. - UI sends commands; it must not directly mutate
world entities from the UI thread.

Use a deterministic or reproducible random seed per level where
practical, so bugs and balance issues can be reproduced.

### 10.2 Game states

Define explicit states, for example: - `MAIN_MENU` - `CAMPAIGN` -
`LEVEL_BRIEFING` - `DEPLOYMENT` - `WAVE_ACTIVE` - `PAUSED` - `VICTORY` -
`DEFEAT`

Prevent invalid state transitions. Pause must freeze simulation while
allowing menus and UI interaction.

## 11. Saving and offline behavior

The game must work offline. Persist: - Current campaign progress and
unlocked levels. - Completed level results and stars. - Player
currency/resources. - Unlocked defenders. - Defender upgrade levels. -
Settings. - Optional last selected loadout.

Use Android-supported local storage such as `SharedPreferences` or
standard file storage. Use a versioned save format and safe defaults.
Handle corrupt or outdated save data gracefully. Do not add a database
library unless explicitly approved.

## 12. Audio and haptics

Provide an audio abstraction even if the first prototype uses
placeholder sounds: - Background music. - Weapon fire. - Enemy impact
and destruction. - Planet damage warning. - Shield and support ability
effects. - UI selection and confirmation.

Use Android SDK audio APIs only. Include independent music/effects
volume controls and a mute option. Haptics should be subtle and
configurable.

## 13. Accessibility and usability

-   Use readable text and strong contrast.
-   Do not communicate enemy type or danger by color alone.
-   Provide clear selected/disabled states.
-   Avoid tiny touch targets.
-   Keep critical HUD information visible.
-   Support different screen sizes and density values.
-   Respect system bars and display cutouts.
-   Provide a way to reduce intense screen effects if practical.
-   Keep UI text in Android string resources to support future
    localization.

## 14. Testing and quality gates

Add tests using built-in Kotlin/JVM and Android test facilities
available in the project; do not add third-party testing libraries
unless approved.

Test at minimum: - Level catalog contains at least 500 valid levels. -
Level references and unlock chains are valid. - Wave spawning and
completion. - Enemy movement and collision. - Target acquisition and
weapon cooldowns. - Damage, shields, repairs, and planet health. -
Resource rewards and deployment costs. - Upgrade calculations. -
Save/load and corrupted save recovery. - Pause/resume and lifecycle
transitions. - Touch-to-world coordinate conversion. - Rendering on
surface creation, resize, and context recreation.

A level is not considered complete merely because it loads. It must be
playable from briefing through victory/defeat and correctly save its
result.

## 15. Development roadmap

Implement in vertical slices. Keep the app buildable after each stage.

### Phase 1 --- Android and OpenGL foundation

-   Create the Android Kotlin project.
-   Add `GLSurfaceView` and `GLSurfaceView.Renderer`.
-   Render a background, planet, orbit, and simple shapes using custom
    shaders.
-   Add touch input and coordinate conversion.
-   Verify lifecycle, resize, and context restoration.

**Acceptance:** The app launches into a responsive OpenGL scene with a
planet and smooth animation.

### Phase 2 --- Core combat prototype

-   Add one defender, one asteroid enemy, projectiles, collision,
    health, and planet damage.
-   Add a basic wave controller and win/lose states.
-   Add object pooling and debug FPS display.

**Acceptance:** A complete small encounter can be played reliably.

### Phase 3 --- Cards and deployment

-   Build defender selection cards using native Android UI.
-   Add deployment slots and selection feedback.
-   Add defender detail panel and basic upgrade flow.

**Acceptance:** A player can select, deploy, inspect, move (if allowed),
and upgrade a defender.

### Phase 4 --- Entity and combat expansion

-   Add the initial defender roster.
-   Add asteroid variants, celestial enemies, and alien invaders.
-   Add support abilities, enemy behaviors, and visual feedback.

**Acceptance:** All initial unit types use reusable systems and have
distinguishable behavior.

### Phase 5 --- Campaign and progression

-   Implement sector structure and all 500 level definitions.
-   Add rewards, unlocks, upgrades, stars, and local saving.
-   Add validation and difficulty review tools.

**Acceptance:** The campaign catalog contains at least 500 valid,
playable levels with gradual difficulty progression.

### Phase 6 --- Polish and optimization

-   Improve shaders, particles, animation, UI transitions, audio, and
    haptics.
-   Profile on multiple device classes.
-   Add graphics quality settings and accessibility options.
-   Fix gameplay balance and lifecycle edge cases.

**Acceptance:** Stable performance, smooth interaction, no critical
crashes, and a coherent polished experience.

## 16. Definition of done

The first release is complete only when: - The Android app is written in
Kotlin. - The game scene runs in `GLSurfaceView` and is drawn with
OpenGL ES and GLSL shaders. - No unapproved third-party framework or
library is present. - At least 500 campaign levels are implemented,
validated, and playable. - The roster includes multiple
defensive/support spacecraft and all specified broad enemy families. -
Defender selection/deployment cards work and have polished interaction
states. - Animations are smooth and delta-time based. - The game has
working progression, rewards, upgrades, and offline saving. -
Pause/resume, orientation/layout, and Android lifecycle behavior are
robust. - Core gameplay and level validation tests pass. - The project
builds successfully from a clean checkout.

## 17. Instructions to the coding agent (Claude)

Work as a senior Android/Kotlin game engineer. Treat this file as the
authoritative project specification.

Before implementation: 1. Inspect the existing repository and identify
its current build system, package name, SDK configuration, and existing
code. 2. Preserve useful existing work. Do not overwrite or restructure
files without understanding their purpose. 3. Report a concise
implementation plan and any assumptions. 4. Confirm that no third-party
game engine or runtime library is being introduced.

During implementation: 1. Work in small, coherent stages and keep the
project compiling. 2. Implement real functionality; avoid placeholder
classes that merely imitate completion. 3. Do not claim all 500 levels
exist until the level catalog and validator confirm it. 4. Keep game
rules independent from OpenGL rendering. 5. Keep all OpenGL calls on the
GL thread. 6. Use data-driven catalogs and reusable behavior systems. 7.
Add comments only where they clarify non-obvious logic. 8. After each
stage, build the app and run relevant tests where the environment
allows. 9. If a requirement conflicts with the current repository or
Android platform constraints, explain the conflict and propose the
smallest compliant solution. Do not silently change the specification.

At the end of each stage, provide: - What was implemented. - Important
files created or changed. - Build/test results. - Known limitations and
next steps.

**Start with Phase 1. Do not attempt to generate the entire game in one
pass.**
