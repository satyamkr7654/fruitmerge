package com.satyam.fruitmerge.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.satyam.fruitmerge.FruitMergeGame;
import com.satyam.fruitmerge.audio.AudioManager;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.effects.CameraShaker;
import com.satyam.fruitmerge.effects.ParticleManager;
import com.satyam.fruitmerge.entities.FruitArt;
import com.satyam.fruitmerge.entities.ObjectEntity;
import com.satyam.fruitmerge.entities.ObjectLevel;
import com.satyam.fruitmerge.input.InputManager;
import com.satyam.fruitmerge.managers.GameStateManager;
import com.satyam.fruitmerge.managers.ScoreManager;
import com.satyam.fruitmerge.merge.MergeManager;
import com.satyam.fruitmerge.physics.GameContactListener;
import com.satyam.fruitmerge.physics.PhysicsManager;
import com.satyam.fruitmerge.save.SaveManager;
import com.satyam.fruitmerge.spawn.SpawnManager;
import com.satyam.fruitmerge.ui.GameHud;

/**
 * GOAL (Module 4 scope):
 * Module 3 proved the merge/particle/save/spawn pipeline worked end to end,
 * but left three things explicitly for "later": a real ScoreManager, a real
 * Scene2D HUD (score was drawn with a placeholder BitmapFont line), and a
 * way to actually END a run (the danger line + GAME_OVER_DELAY_SECONDS
 * constants existed since Module 1/2 but nothing ever read them). This
 * module wires in all three:
 *   - ScoreManager   -> replaces the three raw ints from Module 3 with one
 *                       owned object GameHud/GameOverScreen can both read.
 *   - GameHud        -> Scene2D top bar (Score/Best/Coins/Next-up/Pause)
 *                       plus the Pause overlay (Resume/Restart/Main Menu).
 *   - Danger-line     -> if ANY live object stays above DANGER_LINE_Y for
 *     timeout            GAME_OVER_DELAY_SECONDS straight, the run ends and
 *                         GameOverScreen takes over.
 *
 * GOAL (Module 5 addition):
 * Wires in AudioManager for every trigger this screen was already the
 * natural home for: a drop clip on every successful spawn, a
 * pitch-scaled merge chime (bigger fanfare for the max-level bonus) from
 * the existing onMerge() callback, a "thud" for hard physics collisions
 * (via GameContactListener's newly-implemented postSolve threshold), a
 * pause/resume blip from the existing HudListener callbacks, and looping
 * background music that starts in show() and stops in dispose().
 *
 * NOT INCLUDED YET (coming in later modules):
 * - Camera shake/zoom juice, sprite art replacing flat circles -> Module 6
 * - Power-ups, achievements, leaderboard, Android launcher     -> Module 7
 */
public class GameScreen implements Screen, MergeManager.MergeListener, GameHud.HudListener {

    private final FruitMergeGame game;
    private final Viewport viewport;
    private final OrthographicCamera camera;
    private final ShapeRenderer shapeRenderer;

    private final PhysicsManager physicsManager;
    private final GameContactListener contactListener;
    private final InputManager inputManager;
    private final SpawnManager spawnManager;
    private final ParticleManager particleManager;
    private final MergeManager mergeManager;
    private final SaveManager saveManager;
    private final ScoreManager scoreManager;
    private final GameHud hud;
    private final AudioManager audioManager;

    private final Array<ObjectEntity> entities = new Array<>();
    private final Vector3 unprojectedTouch = new Vector3();

    // Decrements every frame; a thud is only allowed to play once this
    // reaches zero, then it resets - see GameConstants.THUD_SOUND_COOLDOWN_SECONDS
    // for why (prevents a pile-up of simultaneous hard collisions from
    // firing a dozen overlapping copies of the same clip in one frame).
    private float thudCooldownTimer = 0f;

    // Accumulates while ANY entity is above the danger line, resets to 0 the
    // instant none are. Once it crosses GAME_OVER_DELAY_SECONDS, the run is
    // over - see checkGameOver(). A short grace period (rather than an
    // instant kill the moment a body tips over the line) is deliberate: a
    // fruit can bounce briefly above the line and settle back down after a
    // merge shockwave, and instantly ending the run on that would feel
    // unfair - the delay is the same "grace period" every merge game gives.
    private float dangerTimer = 0f;
    private boolean gameOverTriggered = false;
    // Module 8 crash fix: true the instant this screen calls game.setScreen()
    // AND disposes itself (triggerGameOver / onRestartRequested /
    // onMainMenuRequested). Those disposals happen mid-render() - once set,
    // render() bails out immediately instead of going on to use the
    // now-disposed shapeRenderer/hud/physicsManager, which was crashing the
    // whole app the instant a run actually ended.
    private boolean screenTransitioning = false;

    // ---------------- Module 6: Camera & Object Juice ----------------
    private final CameraShaker cameraShaker = new CameraShaker();
    // 0 = no punch, ramps up instantly on merge then eases back down to 0 -
    // camera.zoom is set to (1f - zoomPunch) each frame, so a positive
    // zoomPunch value means "zoomed in slightly further than normal".
    private float zoomPunch = 0f;
    // Counts down from MAX_LEVEL_FLASH_DURATION_SECONDS whenever the rare
    // INFINITY_FRUIT+INFINITY_FRUIT bonus merge happens - draw() uses this
    // to fade a full-screen white flash out over that window.
    private float maxLevelFlashTimer = 0f;

    public GameScreen(FruitMergeGame game) {
        this.game = game;
        this.camera = new OrthographicCamera();
        this.viewport = new FitViewport(
                GameConstants.VIEWPORT_WIDTH,
                GameConstants.VIEWPORT_HEIGHT,
                camera
        );
        this.shapeRenderer = new ShapeRenderer();

        this.physicsManager = new PhysicsManager();
        this.contactListener = new GameContactListener();
        this.physicsManager.setContactListener(contactListener);
        this.audioManager = AudioManager.getInstance();
        this.contactListener.setHardCollisionListener(this::onHardCollision);

        this.inputManager = new InputManager(camera);
        this.spawnManager = new SpawnManager();
        this.particleManager = new ParticleManager();
        this.saveManager = SaveManager.getInstance();
        this.scoreManager = new ScoreManager(saveManager);

        // `this` is passed as the MergeListener - see onMerge() below for
        // what happens when a merge completes.
        this.mergeManager = new MergeManager(physicsManager, contactListener, particleManager, this);

        // `this` is also the HudListener - see onPauseRequested()/etc below.
        this.hud = new GameHud(scoreManager, this);
    }

    @Override
    public void show() {
        GameStateManager.getInstance().setState(GameStateManager.State.RUNNING);
        scoreManager.reset();
        hud.setPaused(false);
        audioManager.playMusic(GameConstants.AUDIO_MUSIC_GAME);

        // The Stage needs to receive clicks (Pause button, and later the
        // Pause-overlay buttons), while InputManager (Module 2) still polls
        // raw Gdx.input directly for drop detection - see isTouchOverHud()
        // for how the two are kept from double-firing on the same tap.
        Gdx.input.setInputProcessor(hud.getStage());
    }

    @Override
    public void render(float delta) {
        if (GameStateManager.getInstance().isRunning()) {
            handleInput(delta);
            physicsManager.update(delta);

            // MergeManager reads the pairs GameContactListener queued up during
            // the physics step above, and mutates `entities` in place (removes
            // the two that merged, adds the resulting one). This MUST happen
            // after physicsManager.update(delta) - see PhysicsManager's
            // "fix your timestep" comment for why.
            mergeManager.update(entities);

            // Module 6: advance every live entity's spawn-pop animation clock.
            for (ObjectEntity entity : entities) {
                entity.update(delta);
            }

            particleManager.update(delta);
            checkGameOver(delta);

            // Module 8 crash fix: triggerGameOver() may have just called
            // dispose() on this exact screen (shapeRenderer, physicsManager,
            // hud all torn down). Do NOT fall through to draw()/hud.render()
            // below - that was the crash.
            if (screenTransitioning) {
                return;
            }

            if (thudCooldownTimer > 0f) {
                thudCooldownTimer -= delta;
            }
        }

        updateCameraJuice(delta);
        camera.update();
        draw();

        hud.update(delta, spawnManager.getUpcomingLevel());

        // Module 8 crash fix: hud.update() just ran Stage.act(), which is
        // exactly where a Restart/Main-Menu button click fires its listener
        // - and both of those also call dispose() on this screen. Same bail-
        // out as above, so hud.render() below never touches a disposed Stage.
        if (screenTransitioning) {
            return;
        }

        hud.render();
    }

    /**
     * Module 6: decays the shake trauma and zoom-punch every frame
     * (regardless of RUNNING/PAUSED state, so a shake already in progress
     * when the player pauses finishes settling rather than freezing
     * mid-jitter), then applies both to the actual OrthographicCamera.
     */
    private void updateCameraJuice(float delta) {
        cameraShaker.update(delta);

        if (zoomPunch > 0f) {
            zoomPunch = Math.max(0f, zoomPunch - GameConstants.ZOOM_PUNCH_DECAY_PER_SECOND * delta);
        }
        if (maxLevelFlashTimer > 0f) {
            maxLevelFlashTimer = Math.max(0f, maxLevelFlashTimer - delta);
        }

        com.badlogic.gdx.math.Vector2 shakeOffset = cameraShaker.getOffset();
        camera.position.set(
                GameConstants.VIEWPORT_WIDTH / 2f + shakeOffset.x,
                GameConstants.VIEWPORT_HEIGHT / 2f + shakeOffset.y,
                0
        );
        camera.zoom = 1f - zoomPunch;
    }

    /**
     * Reads PhysicsManager.isAboveDangerLine() (a helper that has existed,
     * unused, since Module 2) for every live entity. As soon as nothing is
     * above the line, the timer resets - only a SUSTAINED breach ends the run.
     */
    private void checkGameOver(float delta) {
        if (gameOverTriggered) {
            return;
        }

        boolean anyAboveDangerLine = false;
        for (ObjectEntity entity : entities) {
            if (physicsManager.isAboveDangerLine(entity)) {
                anyAboveDangerLine = true;
                break;
            }
        }

        if (anyAboveDangerLine) {
            dangerTimer += delta;
        } else {
            dangerTimer = 0f;
        }

        if (dangerTimer >= GameConstants.GAME_OVER_DELAY_SECONDS) {
            triggerGameOver();
        }
    }

    private void triggerGameOver() {
        gameOverTriggered = true;
        screenTransitioning = true;
        scoreManager.finalizeSession();
        audioManager.stopMusic();
        audioManager.playGameOver();
        game.setScreen(new GameOverScreen(
                game,
                scoreManager.getScore(),
                scoreManager.getHighScore(),
                scoreManager.getCoins(),
                scoreManager.isNewHighScoreThisSession()
        ));
        dispose();
    }

    private void handleInput(float delta) {
        inputManager.update(delta);

        if (isTouchOverHud()) {
            return; // a tap on the Pause button (or anywhere in the top bar) must never also register as a drop
        }

        if (inputManager.isDropRequested()) {
            ObjectLevel levelToDrop = spawnManager.getCurrentLevel();
            float dropX = inputManager.getPreviewX(levelToDrop.getRadius());
            spawnObject(dropX, GameConstants.SPAWN_Y, levelToDrop);
            spawnManager.consumeAndAdvance(); // rolls the next upcoming level
            audioManager.playDrop();
        }
    }

    /**
     * True if the current touch/click point falls inside the HUD's top bar
     * (world-space Y above GameHud.getHudZoneMinY()). InputManager (Module 2)
     * has no concept of Screen input processors - it polls Gdx.input
     * directly every frame - so without this check, clicking Pause would
     * simultaneously be read as "drop an object at this X" by InputManager.
     * This mirrors the same camera.unproject() pattern InputManager itself
     * uses for getPreviewX(), just checking Y instead of clamping X.
     */
    private boolean isTouchOverHud() {
        if (!Gdx.input.isTouched() && !Gdx.input.justTouched()) {
            return false;
        }
        unprojectedTouch.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        camera.unproject(unprojectedTouch);
        return unprojectedTouch.y >= hud.getHudZoneMinY();
    }

    /**
     * GameContactListener.HardCollisionListener callback - see
     * GameConstants.THUD_SOUND_COOLDOWN_SECONDS for why this is gated by
     * a cooldown timer instead of playing on every single qualifying hit.
     */
    private void onHardCollision() {
        if (thudCooldownTimer > 0f) {
            return;
        }
        audioManager.playThud();
        thudCooldownTimer = GameConstants.THUD_SOUND_COOLDOWN_SECONDS;
        cameraShaker.addTrauma(GameConstants.SHAKE_TRAUMA_PER_HARD_COLLISION); // Module 6: small jolt, independent of the merge shake above
    }

    private void spawnObject(float x, float y, ObjectLevel level) {
        ObjectEntity entity = ObjectEntity.create(physicsManager.getWorld(), x, y, level);
        entities.add(entity);
    }

    /**
     * MergeManager.MergeListener callback - fires once per completed merge.
     * ScoreManager now owns all the score/coin/high-score bookkeeping that
     * used to live directly in this method as three int mutations.
     */
    @Override
    public void onMerge(ObjectLevel resultingLevel, float x, float y, int scoreAwarded, int coinsAwarded) {
        scoreManager.registerMerge(scoreAwarded, coinsAwarded);

        // Module 6: bigger resulting objects shake the camera a bit more -
        // a SPROUT-level merge barely registers, but a late-game merge
        // (or the rare max-level bonus) should feel like a real impact.
        float trauma = GameConstants.SHAKE_TRAUMA_PER_MERGE;
        if (resultingLevel != null) {
            trauma += resultingLevel.ordinal() * 0.02f;
        } else {
            trauma += GameConstants.SHAKE_TRAUMA_MAX_LEVEL_BONUS;
        }
        cameraShaker.addTrauma(trauma);
        zoomPunch = GameConstants.ZOOM_PUNCH_AMOUNT;

        if (resultingLevel != null) {
            audioManager.playMerge(resultingLevel.ordinal(), GameConstants.MAX_OBJECT_LEVEL - 1);
        } else {
            audioManager.playMaxLevelMerge();
            maxLevelFlashTimer = GameConstants.MAX_LEVEL_FLASH_DURATION_SECONDS;
        }

        String label = (resultingLevel != null) ? resultingLevel.name() : "INFINITY BONUS";
        Gdx.app.log("Merge", label + " at (" + (int) x + ", " + (int) y + ") +" + scoreAwarded + " score, +" + coinsAwarded + " coins");
    }

    // ---------------- GameHud.HudListener ----------------

    @Override
    public void onPauseRequested() {
        GameStateManager.getInstance().setState(GameStateManager.State.PAUSED);
        hud.setPaused(true);
        saveManager.reportScore(scoreManager.getScore());
        audioManager.playPause();
    }

    @Override
    public void onResumeRequested() {
        GameStateManager.getInstance().setState(GameStateManager.State.RUNNING);
        hud.setPaused(false);
        audioManager.playButtonClick();
    }

    @Override
    public void onRestartRequested() {
        audioManager.playButtonClick();
        screenTransitioning = true;
        game.setScreen(new GameScreen(game));
        dispose();
    }

    @Override
    public void onMainMenuRequested() {
        audioManager.playButtonClick();
        screenTransitioning = true;
        audioManager.stopMusic();
        game.setScreen(new MainMenuScreen(game));
        dispose();
    }

    /**
     * Dashed vertical line from just below the hovering preview piece down
     * to the container's top rim, so the drop COLUMN is obvious even
     * before anything falls - manually dashed because ShapeRenderer has no
     * built-in dashed-line primitive.
     */
    private void drawAimLine(float x, float topY) {
        float bottomY = GameConstants.CONTAINER_TOP_Y;
        if (topY <= bottomY) {
            return; // preview radius alone already reaches the rim - nothing to draw
        }
        shapeRenderer.setColor(0.25f, 0.25f, 0.3f, GameConstants.AIM_LINE_ALPHA);
        float step = GameConstants.AIM_LINE_DASH_LENGTH + GameConstants.AIM_LINE_GAP_LENGTH;
        for (float y = topY; y > bottomY; y -= step) {
            float dashBottom = Math.max(y - GameConstants.AIM_LINE_DASH_LENGTH, bottomY);
            shapeRenderer.rectLine(x, y, x, dashBottom, GameConstants.AIM_LINE_WIDTH);
        }
    }

    /**
     * Draws the container's layered rounded border: a warm-orange outer
     * accent ring, a thin gold highlight ring between it and the container,
     * then a crisp dark inner ring hugging the actual rect - reads as a
     * deliberate picture-frame instead of a single flat-colored outline.
     * Must be called inside a ShapeRenderer ShapeType.Line begin/end block
     * (see draw()).
     */
    private void drawContainerBorder() {
        float x = GameConstants.CONTAINER_LEFT_X;
        float y = GameConstants.CONTAINER_BOTTOM_Y;
        float w = GameConstants.CONTAINER_WIDTH;
        float h = GameConstants.CONTAINER_HEIGHT;
        float r = GameConstants.CONTAINER_CORNER_RADIUS;
        float gap = GameConstants.CONTAINER_BORDER_GAP;

        float[] outerColor = GameConstants.CONTAINER_BORDER_OUTER_COLOR;
        shapeRenderer.setColor(outerColor[0], outerColor[1], outerColor[2], outerColor[3]);
        drawRoundedRectOutline(
                x - gap * 2f, y - gap * 2f, w + gap * 4f, h + gap * 4f,
                r + gap * 2f, GameConstants.CONTAINER_OUTER_BORDER_WIDTH
        );

        float[] midColor = GameConstants.CONTAINER_BORDER_MID_COLOR;
        shapeRenderer.setColor(midColor[0], midColor[1], midColor[2], midColor[3]);
        drawRoundedRectOutline(
                x - gap, y - gap, w + gap * 2f, h + gap * 2f,
                r + gap, GameConstants.CONTAINER_MID_BORDER_WIDTH
        );

        float[] innerColor = GameConstants.CONTAINER_BORDER_INNER_COLOR;
        shapeRenderer.setColor(innerColor[0], innerColor[1], innerColor[2], innerColor[3]);
        drawRoundedRectOutline(x, y, w, h, r, GameConstants.CONTAINER_INNER_BORDER_WIDTH);
    }

    /**
     * Draws a rounded-rectangle outline as four straight edges (inset by
     * the corner radius) plus four 90-degree corner arcs. ShapeRenderer has
     * no built-in rounded-rect primitive, so this composes it from its
     * existing rectLine() and arc() calls - same "no external asset needed"
     * philosophy as FruitArt's procedural faces.
     */
    private void drawRoundedRectOutline(float x, float y, float w, float h, float r, float lineWidth) {
        shapeRenderer.rectLine(x + r, y, x + w - r, y, lineWidth);           // bottom edge
        shapeRenderer.rectLine(x + r, y + h, x + w - r, y + h, lineWidth);   // top edge
        shapeRenderer.rectLine(x, y + r, x, y + h - r, lineWidth);           // left edge
        shapeRenderer.rectLine(x + w, y + r, x + w, y + h - r, lineWidth);   // right edge

        shapeRenderer.arc(x + r, y + r, r, 180, 90, 20);             // bottom-left corner
        shapeRenderer.arc(x + w - r, y + r, r, 270, 90, 20);         // bottom-right corner
        shapeRenderer.arc(x + w - r, y + h - r, r, 0, 90, 20);       // top-right corner
        shapeRenderer.arc(x + r, y + h - r, r, 90, 90, 20);          // top-left corner
    }

    private void draw() {
        Gdx.gl.glClearColor(0.85f, 0.95f, 0.98f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // IMPROVEMENT (Module 6): this was missing before - without blending
        // enabled, ShapeRenderer ignores alpha entirely and draws everything
        // fully opaque. That meant ParticleManager's fade-out-over-lifetime
        // effect (Module 3) was silently NOT visible - particles popped out
        // at full opacity instead of fading, and Module 6's new glow rings/
        // flash overlay would have had the same problem. Enabling this once,
        // here, fixes all three at once.
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(camera.combined);

        // --- Container drop shadow (Module 8 design pass: several
        // progressively larger, fainter layers approximate a soft blur -
        // ShapeRenderer has no real blur primitive - instead of one flat
        // hard-edged shadow rect) ---
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int layer = GameConstants.CONTAINER_SHADOW_LAYERS; layer >= 1; layer--) {
            float offset = GameConstants.CONTAINER_SHADOW_MAX_OFFSET * layer / GameConstants.CONTAINER_SHADOW_LAYERS;
            shapeRenderer.setColor(0.15f, 0.20f, 0.30f, GameConstants.CONTAINER_SHADOW_ALPHA_PER_LAYER);
            shapeRenderer.rect(
                    GameConstants.CONTAINER_LEFT_X - offset / 2f,
                    GameConstants.CONTAINER_BOTTOM_Y - offset,
                    GameConstants.CONTAINER_WIDTH + offset,
                    GameConstants.CONTAINER_HEIGHT + offset
            );
        }

        // --- Container walls (filled shapes for readability) ---
        shapeRenderer.setColor(1f, 1f, 1f, 1f);
        shapeRenderer.rect(
                GameConstants.CONTAINER_LEFT_X, GameConstants.CONTAINER_BOTTOM_Y,
                GameConstants.CONTAINER_WIDTH, GameConstants.CONTAINER_HEIGHT
        );

        // --- Danger line (flashes redder the longer it's been breached) ---
        float dangerPulse = Math.min(dangerTimer / GameConstants.GAME_OVER_DELAY_SECONDS, 1f);
        shapeRenderer.setColor(0.9f, 0.3f - 0.2f * dangerPulse, 0.3f - 0.2f * dangerPulse, 1f);
        shapeRenderer.rectLine(
                GameConstants.CONTAINER_LEFT_X, GameConstants.DANGER_LINE_Y,
                GameConstants.CONTAINER_RIGHT_X, GameConstants.DANGER_LINE_Y,
                3f
        );

        // --- All live objects ---
        for (ObjectEntity entity : entities) {
            entity.render(shapeRenderer);
        }

        // --- Merge particle bursts (drawn on top of objects, below preview) ---
        particleManager.render(shapeRenderer);

        // --- Preview object (hovering above container, following input) ---
        // Module 7 fix: this used to be a single flat shapeRenderer.circle()
        // call with no glow/shading, AND it hovered inside the HUD bar's
        // Y-range (see GameConstants.VIEWPORT_HEIGHT's comment) - so the
        // piece about to be dropped was both under-detailed and literally
        // painted over by the HUD. It now shares the exact same glow +
        // FruitArt rendering as a landed object (so aiming shows you
        // precisely what you're about to drop), plus a dashed aim line
        // down to the container rim so the drop column is unambiguous.
        if (GameStateManager.getInstance().isRunning()) {
            ObjectLevel previewLevel = spawnManager.getCurrentLevel();
            float previewX = inputManager.getPreviewX(previewLevel.getRadius());
            float previewRadius = previewLevel.getRadius();

            drawAimLine(previewX, GameConstants.SPAWN_Y - previewRadius);

            for (int ring = GameConstants.GLOW_RING_COUNT; ring >= 1; ring--) {
                float ringRadius = previewRadius + ring * GameConstants.GLOW_RING_SPACING;
                float ringAlpha = GameConstants.GLOW_RING_MAX_ALPHA * (1f - (ring - 1f) / GameConstants.GLOW_RING_COUNT);
                shapeRenderer.setColor(previewLevel.getColor().r, previewLevel.getColor().g, previewLevel.getColor().b, ringAlpha);
                shapeRenderer.circle(previewX, GameConstants.SPAWN_Y, ringRadius, 24);
            }

            shapeRenderer.setColor(previewLevel.getColor());
            FruitArt.draw(shapeRenderer, previewLevel, previewX, GameConstants.SPAWN_Y, previewRadius);
        }

        shapeRenderer.end();

        // --- Module 6: max-level merge celebration flash (drawn last, on top of everything) ---
        if (maxLevelFlashTimer > 0f) {
            float flashAlpha = 0.6f * (maxLevelFlashTimer / GameConstants.MAX_LEVEL_FLASH_DURATION_SECONDS);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(1f, 1f, 1f, flashAlpha);
            shapeRenderer.rect(0, 0, GameConstants.VIEWPORT_WIDTH, GameConstants.VIEWPORT_HEIGHT);
            shapeRenderer.end();
        }

        // --- Container border (line mode, drawn on top for a crisp border) ---
        // Module 8 design pass: warm-orange accent ring + thin gold
        // highlight ring + crisp dark inner ring, rounded corners - reads as
        // a deliberate picture-frame instead of one flat-colored outline.
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        drawContainerBorder();
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        hud.resize(width, height);
    }

    @Override
    public void pause() {
        // Desktop/Android lifecycle pause (app backgrounded/killed) - distinct
        // from the player-requested Pause button (onPauseRequested above),
        // but both should freeze gameplay and persist progress the same way.
        if (GameStateManager.getInstance().isRunning()) {
            onPauseRequested();
        } else {
            saveManager.reportScore(scoreManager.getScore());
        }
    }

    @Override
    public void resume() {
        // Deliberately does NOT auto-resume gameplay - the player must
        // press Resume on the Pause overlay themselves (industry-standard
        // behavior: nobody wants a game to un-pause itself the instant
        // their phone screen comes back on).
    }

    @Override
    public void hide() {}

    @Override
    public void dispose() {
        shapeRenderer.dispose();
        physicsManager.dispose();
        hud.dispose();
    }
}
