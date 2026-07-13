package com.satyam.fruitmerge.constants;

/**
 * Central place for every tunable "magic number" in the game.
 *
 * WHY THIS CLASS EXISTS (Best Practice):
 * Hardcoding numbers like 9.8f or 720 directly inside game logic classes
 * makes balancing painful later (you'd have to hunt through 20 files).
 * Keeping them here means designers/you can tune gameplay feel by
 * editing ONE file.
 */
public final class GameConstants {

    // Prevent instantiation - this is a pure constants holder
    private GameConstants() {}

    // ---------- Virtual Screen (resolution-independent design) ----------
    public static final float VIEWPORT_WIDTH = 720f;   // world units, not pixels
    // Module 7 fix: was 1280f. The HUD top bar (HUD_BAR_HEIGHT = 150) is
    // anchored to the TOP of the screen, and SPAWN_Y (where the next piece
    // hovers before being dropped) is anchored to the CONTAINER's top edge.
    // At 1280 those two zones overlapped - the HUD bar's opaque background
    // was drawn on top of GameScreen's world rendering every frame, so the
    // piece about to be dropped was rendered but then literally painted
    // over and invisible until it was already falling. Growing the
    // viewport taller only adds empty headroom ABOVE the container (the
    // container itself stays anchored to the bottom via CONTAINER_BOTTOM_Y,
    // and the HUD bar stays anchored to the new, higher top) - that
    // headroom is exactly the clear, unobstructed zone the preview piece
    // now hovers in.
    public static final float VIEWPORT_HEIGHT = 1460f; // portrait orientation

    // ---------- Physics World ----------
    public static final float WORLD_GRAVITY_Y = -9.8f;
    public static final float BOX2D_TIME_STEP = 1 / 60f; // fixed timestep for determinism
    public static final int VELOCITY_ITERATIONS = 6;
    public static final int POSITION_ITERATIONS = 2;
    public static final float PIXELS_TO_METERS = 100f; // Box2D likes small numbers (meters)

    // ---------- Container / Danger Line ----------
    public static final float CONTAINER_WIDTH = 600f;
    public static final float CONTAINER_HEIGHT = 900f;
    public static final float DANGER_LINE_Y = 1100f;   // objects above this = danger
    public static final float GAME_OVER_DELAY_SECONDS = 3f; // countdown grace period

    // ---------- Container Geometry (derived, used by Module 2 physics walls) ----------
    public static final float CONTAINER_MARGIN_X = (VIEWPORT_WIDTH - CONTAINER_WIDTH) / 2f;
    public static final float CONTAINER_LEFT_X = CONTAINER_MARGIN_X;
    public static final float CONTAINER_RIGHT_X = CONTAINER_MARGIN_X + CONTAINER_WIDTH;
    public static final float CONTAINER_BOTTOM_Y = 100f; // gap from screen bottom (for UI/HUD later)
    public static final float CONTAINER_TOP_Y = CONTAINER_BOTTOM_Y + CONTAINER_HEIGHT;
    public static final float WALL_THICKNESS = 20f;

    // ---------- Container Border Design ----------
    // Purely cosmetic (Box2D's walls stay simple rectangles - only the
    // ShapeRenderer outline drawn on top gets the rounded-corner layered
    // border treatment) - see GameScreen.drawContainerBorder().
    // Module 8 design pass: three rings instead of two (warm orange accent,
    // a thin gold highlight sitting between the accent and the crisp inner
    // line) so the border reads as a deliberate frame instead of a flat
    // tinted outline, and a soft multi-layer shadow instead of one flat one.
    public static final float CONTAINER_CORNER_RADIUS = 34f;
    public static final float CONTAINER_OUTER_BORDER_WIDTH = 7f;
    public static final float CONTAINER_MID_BORDER_WIDTH = 4f;
    public static final float CONTAINER_INNER_BORDER_WIDTH = 3f;
    public static final float CONTAINER_BORDER_GAP = 6f; // gap between each ring
    // Warm orange - matches the HUD's Pause button / FRUIT-level color, so
    // the frame feels like part of the same palette instead of a random blue.
    public static final float[] CONTAINER_BORDER_OUTER_COLOR = { 0.93f, 0.50f, 0.16f, 1f };
    // Thin gold highlight ring between the accent and the crisp inner line.
    public static final float[] CONTAINER_BORDER_MID_COLOR = { 1.0f, 0.84f, 0.35f, 1f };
    public static final float[] CONTAINER_BORDER_INNER_COLOR = { 0.25f, 0.20f, 0.16f, 1f };
    // Soft shadow built from several progressively larger, fainter layers
    // (ShapeRenderer has no blur primitive - stacking low-alpha rects is the
    // cheap approximation) rather than one flat hard-edged shadow rect.
    public static final int CONTAINER_SHADOW_LAYERS = 5;
    public static final float CONTAINER_SHADOW_MAX_OFFSET = 16f;
    public static final float CONTAINER_SHADOW_ALPHA_PER_LAYER = 0.05f;

    // ---------- Spawn / Drop ----------
    public static final float SPAWN_Y = CONTAINER_TOP_Y + 150f; // hover point above container
    public static final float DROP_COOLDOWN_SECONDS = 0.4f; // prevents spam-dropping

    // Module 7: a dashed vertical "aim line" from the hovering preview piece
    // down to the container's rim - purely cosmetic (Box2D physics doesn't
    // know or care about it), but it's what actually makes "where is this
    // about to drop" unambiguous at a glance, on top of simply un-hiding
    // the preview piece itself.
    public static final float AIM_LINE_DASH_LENGTH = 14f;
    public static final float AIM_LINE_GAP_LENGTH = 12f;
    public static final float AIM_LINE_WIDTH = 3f;
    public static final float AIM_LINE_ALPHA = 0.35f;

    // ---------- Object Progression ----------
    public static final int MAX_OBJECT_LEVEL = 12; // Seed -> Infinity Fruit (12 levels)

    // ---------- Score ----------
    public static final int BASE_MERGE_SCORE = 10; // multiplied by resulting level

    // ---------- Preferences keys (Module 3: Save System) ----------
    public static final String PREFS_NAME = "fruitmerge_prefs";
    public static final String KEY_HIGH_SCORE = "high_score";
    public static final String KEY_COINS = "coins";
    public static final String KEY_SOUND_ENABLED = "sound_enabled";
    public static final String KEY_MUSIC_ENABLED = "music_enabled";

    // ---------- Spawn Weights (Module 3: SpawnManager) ----------
    // Must be in the same order as ObjectLevel.earlySpawnableLevels() and sum to 1.0.
    // Lower levels are heavily favored so the container fills up gradually and
    // early merges feel frequent/rewarding rather than rare.
    public static final float[] SPAWN_WEIGHTS = { 0.40f, 0.28f, 0.17f, 0.10f, 0.05f };

    // ---------- Merge Scoring (Module 3: MergeManager) ----------
    // Coins are a simple secondary reward currency - Module 7 (power-ups/shop)
    // will be the first system that actually spends them.
    public static final int COINS_PER_MERGE = 1;
    // Awarded when two INFINITY_FRUITs merge (there's no "next level" to
    // produce, so the player gets a big score/coin payout instead).
    public static final int MAX_LEVEL_MERGE_BONUS_SCORE = 500;
    public static final int MAX_LEVEL_MERGE_BONUS_COINS = 25;

    // ---------- Particles (Module 3: ParticleManager) ----------
    public static final int PARTICLES_PER_MERGE = 14;
    public static final int PARTICLES_PER_MAX_LEVEL_BURST = 40;
    public static final float PARTICLE_MIN_SPEED = 60f;   // pixels/second
    public static final float PARTICLE_MAX_SPEED = 220f;  // pixels/second
    public static final float PARTICLE_MIN_LIFETIME = 0.35f; // seconds
    public static final float PARTICLE_MAX_LIFETIME = 0.65f; // seconds
    public static final float PARTICLE_MIN_RADIUS = 3f;
    public static final float PARTICLE_MAX_RADIUS = 7f;

    // ---------- UI / HUD (Module 4: Scene2D UI system) ----------
    // Height (in world/virtual units, same space as VIEWPORT_HEIGHT) of the
    // top HUD bar. Any touch/click whose Y falls inside this strip is
    // treated as a UI interaction, never a "drop" - see GameScreen's
    // isTouchOverHud(). Keeping this as a named constant (rather than a
    // magic number sprinkled across GameHud + GameScreen) is the same
    // "single source of truth" reasoning GameConstants already exists for.
    public static final float HUD_BAR_HEIGHT = 150f;
    public static final float HUD_PADDING = 20f;

    // Pause / Game Over overlay panel sizing (Scene2D Window content size).
    public static final float PANEL_WIDTH = 520f;
    public static final float PANEL_BUTTON_WIDTH = 360f;
    public static final float PANEL_BUTTON_HEIGHT = 90f;

    // Shared UI palette - keeps every Module 4 screen/overlay visually
    // consistent without hunting down colors in five different files.
    public static final float[] UI_COLOR_PANEL = { 0.98f, 0.94f, 0.86f, 0.97f }; // matches menu's cream
    public static final float[] UI_COLOR_PANEL_DIM = { 0.10f, 0.10f, 0.14f, 0.55f }; // dim backdrop behind overlays
    public static final float[] UI_COLOR_BUTTON = { 0.95f, 0.55f, 0.15f, 1f }; // matches FRUIT orange
    public static final float[] UI_COLOR_BUTTON_DOWN = { 0.80f, 0.42f, 0.08f, 1f };
    public static final float[] UI_COLOR_TEXT_DARK = { 0.25f, 0.20f, 0.15f, 1f };

    // Game Over trigger: how many consecutive seconds an object must remain
    // above the danger line before the run actually ends (reuses the
    // GAME_OVER_DELAY_SECONDS constant declared above with the container
    // section - not duplicated here, just referenced by GameScreen).

    // ---------- Audio (Module 5: AudioManager) ----------
    // All placeholder, procedurally-synthesized WAV clips (same "no real
    // art yet" philosophy Modules 1-4 used for ShapeRenderer circles and
    // a code-generated Skin) - swapping these for hand-authored SFX/music
    // later only touches this file, exactly like UiFactory's comment
    // about Module 6's real skin.json.
    public static final String AUDIO_DROP = "audio/drop.wav";
    public static final String AUDIO_MERGE = "audio/merge.wav";
    public static final String AUDIO_MERGE_MAX = "audio/merge_max.wav";
    public static final String AUDIO_BUTTON = "audio/button.wav";
    public static final String AUDIO_PAUSE = "audio/pause.wav";
    public static final String AUDIO_GAME_OVER = "audio/game_over.wav";
    public static final String AUDIO_THUD = "audio/thud.wav";
    public static final String AUDIO_MUSIC_MENU = "audio/music_menu.wav";
    public static final String AUDIO_MUSIC_GAME = "audio/music_game.wav";

    // ---------- Camera & Object Juice (Module 6) ----------
    // Trauma added per event - a normal merge shakes gently, higher levels
    // (bigger objects merging) add proportionally more via a multiplier in
    // GameScreen, and hard collisions add just a touch.
    public static final float SHAKE_TRAUMA_PER_MERGE = 0.18f;
    public static final float SHAKE_TRAUMA_PER_HARD_COLLISION = 0.10f;
    public static final float SHAKE_TRAUMA_MAX_LEVEL_BONUS = 0.45f;
    public static final float SHAKE_TRAUMA_DECAY_PER_SECOND = 1.6f; // how fast trauma drains back to 0
    public static final float SHAKE_MAX_OFFSET_PIXELS = 22f;        // max camera jitter at full trauma

    // Zoom "punch" - camera briefly zooms in slightly on merge, then eases back to 1.0
    public static final float ZOOM_PUNCH_AMOUNT = 0.035f;      // fraction zoomed in at peak (e.g. 0.035 = 3.5%)
    public static final float ZOOM_PUNCH_DECAY_PER_SECOND = 3.2f;

    // "Pop-in" spawn animation - every new object grows from 0 to 1 scale
    // with a slight overshoot (see ObjectEntity.getSpawnScale()'s ease-out-back formula)
    public static final float SPAWN_ANIM_DURATION_SECONDS = 0.18f;

    // Soft glow rings drawn behind every object (concentric circles, fading alpha outward)
    public static final int GLOW_RING_COUNT = 3;
    public static final float GLOW_RING_SPACING = 6f;   // pixels each ring extends beyond the object radius
    public static final float GLOW_RING_MAX_ALPHA = 0.18f; // alpha of the innermost (closest) glow ring

    // Full-screen color flash on the rare max-level (INFINITY_FRUIT+INFINITY_FRUIT) merge
    public static final float MAX_LEVEL_FLASH_DURATION_SECONDS = 0.4f;

    public static final float SFX_VOLUME = 0.85f;
    public static final float MUSIC_VOLUME = 0.35f;

    // Merge sounds are pitch-shifted by how "advanced" the resulting level
    // is, so a late-game merge audibly sounds bigger than merging two SEEDs
    // - purely a Sound.setPitch() call, no extra audio files needed.
    public static final float MERGE_PITCH_MIN = 0.85f;
    public static final float MERGE_PITCH_MAX = 1.6f;

    // GameContactListener's postSolve (reserved since Module 2) fires the
    // "hard collision" thud only when a contact's normal impulse crosses
    // this threshold - most gentle settling collisions stay silent.
    public static final float HARD_COLLISION_IMPULSE_THRESHOLD = 3.5f;
    // Minimum real-time gap between two thud sounds, so a pile-up of
    // simultaneous hard collisions in one frame doesn't fire a dozen
    // overlapping copies of the same clip.
    public static final float THUD_SOUND_COOLDOWN_SECONDS = 0.08f;
}
