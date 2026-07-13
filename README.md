# Fruit Merge Game — Module 5: AudioManager & Sound Triggers

An original, physics-based merge puzzle game (LibGDX + Box2D + Java 21).
NOT a clone of any existing game — custom architecture, own theme, own balancing.

## How to open this project (IntelliJ IDEA)

1. Unzip this folder anywhere on your machine.
2. Gradle Wrapper (version 8.7) is already included (`gradlew`, `gradlew.bat`,
   `gradle/wrapper/`) — you do **not** need Gradle installed globally.
   This pins the project to Gradle 8.7 regardless of what Gradle version
   (if any) is installed on your system, avoiding version-mismatch errors.
3. Open IntelliJ IDEA → **Open** → select the `FruitMergeGame` folder.
4. IntelliJ will detect `build.gradle` and prompt "Import Gradle Project" — click **OK**.
5. **Important:** When IntelliJ asks which Gradle to use ("Use Gradle from: ..."),
   choose **'gradle-wrapper.properties' file** (NOT "specified location" /
   your global Gradle install). This makes it use the pinned Gradle 8.7.
6. Wait for Gradle to sync — first sync will download Gradle 8.7 itself
   (one-time, cached forever after) plus LibGDX 1.12.1 + Box2D natives from
   Maven Central, so you need internet for this one-time step. This can
   take 3-10 minutes depending on your connection — that's normal.
7. Run configuration: set main class to
   `com.satyam.fruitmerge.desktop.DesktopLauncher`, module = `desktop`.
8. Run it. The Main Menu now has looping music the moment it opens, and
   the Sound/Music buttons actually do something — toggle Music off and
   the track mutes instantly. Click Play and every drop, merge, hard
   collision thud, pause, and button click has its own sound; a big
   merge into the max-level INFINITY_FRUIT bonus gets its own fanfare,
   and losing plays a descending "game over" phrase.

## What's implemented so far (Modules 1–5)

**Module 1 — Project Setup & Core Architecture**
- Multi-module Gradle project (`core` + `desktop`)
- `FruitMergeGame` — main Game class (Screen switcher)
- `MainMenuScreen` → `GameScreen` transition
- `GameStateManager` — singleton tracking MENU/RUNNING/PAUSED/GAME_OVER
- `GameAssetManager` — asset-loading infrastructure (empty queue for now)
- `GameConstants` — single source of truth for all tunable numbers

**Module 2 — Physics & Input**
- `PhysicsManager` — owns the Box2D `World`, fixed-timestep accumulator,
  container walls, safe queued body destruction
- `ObjectEntity` / `ObjectLevel` — the 12-stage "seed → cosmic life-form"
  progression, physics-backed, placeholder ShapeRenderer circles
- `GameContactListener` — detects same-level collisions, queues merge candidates
- `InputManager` — cross-platform (mouse/touch) drag-to-aim, tap-to-drop

**Module 3 — Merge, Particles, Save & Spawn Systems**
- `MergeManager` — drains `GameContactListener`'s queued pairs every frame,
  destroys the two source objects safely, spawns the next-level object at
  their midpoint, and reports score/coins through a `MergeListener` callback
  (max-level `INFINITY_FRUIT` + `INFINITY_FRUIT` merges award a bonus instead
  of spawning anything further)
- `ParticleManager` / `Particle` — pooled (no per-merge allocation), radial
  particle bursts on every merge, a bigger burst reserved for max-level merges
- `SpawnManager` — weighted random spawning (`GameConstants.SPAWN_WEIGHTS`)
  instead of Module 2's uniform pick, plus a `current` + `upcoming` queue
- `SaveManager` — wraps LibGDX `Preferences` for high score, coins, and
  sound/music toggles; auto-saves on new high scores and on `pause()`

**Module 4 — ScoreManager, Scene2D UI, HUD & Pause/Game Over**
- `ScoreManager` — owns the live session score/coins/high-score/"new high
  score this session" state
- `UiFactory` — builds a code-generated Scene2D `Skin` (solid-color
  Pixmap→Texture→Drawable panels/buttons + a scaled default `BitmapFont`)
  so every screen looks consistent with zero external asset files
- `GameHud` — a Scene2D `Stage` layered on top of `GameScreen`'s world
  rendering: a persistent top bar (Score / Best / Coins / "next up" icon /
  Pause button) plus a Pause overlay (Resume/Restart/Main Menu)
- Danger-line Game Over — `PhysicsManager.isAboveDangerLine()` is read
  every frame; a sustained breach ends the run
- `GameOverScreen` — final score, best score, coins, "NEW HIGH SCORE!"
  badge, Restart / Main Menu buttons
- `MainMenuScreen` — title, persisted best score, Play button, Sound/Music
  toggle buttons wired into `SaveManager`

**Module 5 — AudioManager & Sound Triggers (this drop)**
- `AudioManager` — the singleton the last two modules' Javadocs kept
  pointing to (`GameAssetManager`'s `getSound()`/`getMusic()` since
  Module 1, `MainMenuScreen`'s Sound/Music toggle buttons since Module 4,
  `GameContactListener`'s empty `postSolve` since Module 2). Owns every
  SFX/music trigger and checks `SaveManager.isSoundEnabled()` /
  `isMusicEnabled()` fresh on every call, so flipping either toggle takes
  effect immediately — no restart required.
- Placeholder audio — nine short, procedurally-synthesized WAV clips
  (`core/src/main/resources/audio/`) generated in Python with plain sine/
  square waves and simple envelopes, the same "no real art yet"
  philosophy Modules 1-4 used for flat ShapeRenderer circles and a
  code-generated `Skin`. Swapping these for hand-recorded/composed audio
  later only touches `GameConstants`' `AUDIO_*` path constants — nothing
  else in the codebase changes.
- `GameAssetManager.finishLoadingBlocking()` — a new one-line wrapper
  around LibGDX's `AssetManager.finishLoading()`; `FruitMergeGame.create()`
  queues every audio clip through `AudioManager.queueAssets()` and blocks
  on this once at startup, before the Main Menu ever shows — no loading
  screen needed yet for a handful of small clips.
- Sound triggers wired in:
  - **Drop** — `GameScreen.handleInput()` plays a soft thump the instant a
    piece is actually dropped (respects `InputManager`'s existing cooldown)
  - **Merge** — `GameScreen.onMerge()` plays a chime, pitch-shifted by how
    advanced the resulting level is (`GameConstants.MERGE_PITCH_MIN/MAX`),
    so a late-game merge audibly sounds bigger than merging two `SEED`s
  - **Max-level bonus** — the `INFINITY_FRUIT` + `INFINITY_FRUIT` payout
    gets its own bigger fanfare clip instead of a pitch-shifted merge chime
  - **Hard collisions** — `GameContactListener.postSolve()` (reserved,
    unused, since Module 2) now checks each contact's normal impulse
    against `GameConstants.HARD_COLLISION_IMPULSE_THRESHOLD` and fires a
    `HardCollisionListener` callback; `GameScreen` plays a "thud", gated
    by a short cooldown so a pile-up doesn't fire a dozen overlapping copies
  - **Pause / Resume / Restart / Main Menu** — every button across
    `GameHud`, `MainMenuScreen`, and `GameOverScreen` plays a click SFX
  - **Game Over** — `GameScreen.triggerGameOver()` stops the run's music
    and plays a descending "game over" phrase the instant the danger-line
    timeout fires
  - **Background music** — a calm loop on the Main Menu, a slightly more
    energetic loop during a run; `AudioManager.playMusic()` won't restart
    a track that's already playing (e.g. Restarting a run doesn't cut the
    game music), and `refreshMusicVolume()` lets the Main Menu's Music
    toggle mute/resume the currently-playing track instantly

## Not yet implemented (upcoming modules)

| Module | Contents |
|---|---|
| 6 | Camera juice (shake/zoom), object progression art integration, real skin.json/font, real SFX/music replacing Module 5's synthesized placeholders |
| 7 | Power-ups, achievements, leaderboard, Android launcher |

Batao "Module 6 shuru karo" jab ready ho.

## Graphics & drop-zone visibility fix (this drop)

Two problems, fixed together since they were both about the piece you're
about to drop:

1. **The drop preview was hidden behind the top HUD bar.** The HUD bar
   (`GameConstants.HUD_BAR_HEIGHT`) is anchored to the top of the screen,
   and the piece hovers at `SPAWN_Y`, anchored to the container's top edge
   — at the old `VIEWPORT_HEIGHT` those two zones overlapped, so the piece
   about to drop was rendered but then painted over by the HUD's opaque
   background every frame. Fixed by growing `VIEWPORT_HEIGHT` (720→1460
   world units tall) — this only adds empty headroom between the
   container and the HUD bar (both stay anchored where they were), which
   is exactly the clear zone the preview piece now hovers in, fully
   visible.
2. **The preview piece was a flat, undetailed circle**, unlike every
   landed piece (which already got glow rings + full `FruitArt` shape
   detail). `GameScreen.draw()` now renders the preview with the exact
   same glow + `FruitArt.draw()` call as a landed piece, plus a dashed
   vertical "aim line" down to the container rim so the drop column is
   unmistakable at a glance.
3. **`FruitArt` itself got a shading pass.** Every shape used to be one
   flat base color + a single highlight ellipse (read as a flat sticker).
   It now goes through a shared 4-layer recipe — dark rim (fakes an
   outline), inset base fill, a soft bottom shadow, and a glossy top-left
   highlight — applied consistently across all 12 growth stages, so
   pieces read as rounded and glossy instead of flat, matching the
   reference video's production-value bar while staying entirely within
   this project's own original "seed → cosmic life-form" theme (no assets
   or character designs copied from any other game).

#   F r u i t m i x g a m e  
 #   F r u i t m i x g a m e  
 #   F r u i t m i x g a m e  
 #   f r u i t m e r g e  
 #   f r u i t m e r g e  
 