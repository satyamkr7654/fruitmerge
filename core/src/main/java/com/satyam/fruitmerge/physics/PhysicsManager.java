package com.satyam.fruitmerge.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.entities.ObjectEntity;

/**
 * GOAL:
 * Single owner of the Box2D World. Nothing else in the codebase should
 * create a World or call world.step() directly - this keeps physics
 * timing centralized and consistent.
 *
 * THEORY - Why an accumulator instead of stepping with raw delta time?
 * If we did `world.step(delta, ...)` directly, a single lag spike (say,
 * delta = 0.3s because the OS paused our process for a moment) would
 * make Box2D simulate a huge unstable jump - fast-moving objects could
 * pass straight through container walls ("tunneling"). Instead we
 * accumulate real time and only step physics in small FIXED chunks
 * (1/60s each), running multiple steps in one frame if needed, and
 * carrying over any leftover fraction to the next frame. This is the
 * textbook "fix your timestep" pattern used by virtually every physics
 * game.
 */
public class PhysicsManager {

    private final World world;
    private float accumulator = 0f;

    // Bodies queued for destruction are NOT destroyed immediately - Box2D
    // forbids destroying bodies while the world is mid-step (e.g. inside
    // a contact callback). We collect them here and flush after step().
    private final Array<Body> pendingDestroy = new Array<>();

    public PhysicsManager() {
        boolean doSleep = true; // let resting bodies "sleep" (skip simulation) - big perf win
        this.world = new World(new Vector2(0, GameConstants.WORLD_GRAVITY_Y), doSleep);
        createContainerWalls();
    }

    /** Call once per frame from GameScreen.render(delta). */
    public void update(float rawDelta) {
        // Clamp so an extreme lag spike can't force many steps at once
        // (a "spiral of death" where physics can never catch up).
        float delta = Math.min(rawDelta, 0.25f);
        accumulator += delta;

        while (accumulator >= GameConstants.BOX2D_TIME_STEP) {
            world.step(
                    GameConstants.BOX2D_TIME_STEP,
                    GameConstants.VELOCITY_ITERATIONS,
                    GameConstants.POSITION_ITERATIONS
            );
            accumulator -= GameConstants.BOX2D_TIME_STEP;
        }

        flushPendingDestroy();
    }

    /**
     * Builds static edge-shape walls around the container using our
     * pixel-space constants (converted to Box2D meters). Left, right,
     * and bottom only - the top is open so objects can be dropped in
     * and can also spill over the danger line.
     */
    private void createContainerWalls() {
        float ptm = GameConstants.PIXELS_TO_METERS;

        BodyDef wallDef = new BodyDef();
        wallDef.type = BodyDef.BodyType.StaticBody;
        Body wallBody = world.createBody(wallDef);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.friction = 0.3f;
        fixtureDef.restitution = 0.1f;

        EdgeShape leftWall = new EdgeShape();
        leftWall.set(
                GameConstants.CONTAINER_LEFT_X / ptm, GameConstants.CONTAINER_BOTTOM_Y / ptm,
                GameConstants.CONTAINER_LEFT_X / ptm, GameConstants.CONTAINER_TOP_Y / ptm
        );
        fixtureDef.shape = leftWall;
        wallBody.createFixture(fixtureDef);
        leftWall.dispose();

        EdgeShape rightWall = new EdgeShape();
        rightWall.set(
                GameConstants.CONTAINER_RIGHT_X / ptm, GameConstants.CONTAINER_BOTTOM_Y / ptm,
                GameConstants.CONTAINER_RIGHT_X / ptm, GameConstants.CONTAINER_TOP_Y / ptm
        );
        fixtureDef.shape = rightWall;
        wallBody.createFixture(fixtureDef);
        rightWall.dispose();

        EdgeShape floor = new EdgeShape();
        floor.set(
                GameConstants.CONTAINER_LEFT_X / ptm, GameConstants.CONTAINER_BOTTOM_Y / ptm,
                GameConstants.CONTAINER_RIGHT_X / ptm, GameConstants.CONTAINER_BOTTOM_Y / ptm
        );
        fixtureDef.shape = floor;
        wallBody.createFixture(fixtureDef);
        floor.dispose();
    }

    /** Register the contact listener built in Module 2's GameContactListener. */
    public void setContactListener(ContactListener listener) {
        world.setContactListener(listener);
    }

    /**
     * Safe way to remove a body - never call world.destroyBody() directly
     * from callbacks.
     *
     * MODULE 3 ADDITION: the body is deactivated (setActive(false))
     * immediately rather than waiting for the next flush. Deactivating is
     * allowed here because, by the time MergeManager calls this, world.step()
     * for the current frame has already fully finished (the world is
     * unlocked) - only DURING a step (e.g. inside beginContact()) is Box2D
     * strict about not mutating bodies. Deactivating removes the body from
     * collision/simulation instantly, so a just-merged object can never be
     * hit by, or hit, anything else during the one-frame gap before
     * flushPendingDestroy() actually deletes it next frame.
     */
    public void queueDestroy(Body body) {
        if (!pendingDestroy.contains(body, true)) {
            body.setActive(false);
            pendingDestroy.add(body);
        }
    }

    private void flushPendingDestroy() {
        for (Body body : pendingDestroy) {
            // A body could theoretically be queued twice in edge cases (two
            // simultaneous contacts) - guard with isActive-like check via user data.
            world.destroyBody(body);
        }
        pendingDestroy.clear();
    }

    /**
     * Convenience helper - used by GameScreen to detect if an object crossed the danger line.
     *
     * IMPROVEMENT (Module 7): originally compared only the object's CENTER
     * against DANGER_LINE_Y. That meant a large object could visually be
     * poking well above the drawn red line (its top half clearly across
     * it) while this method still said "not above yet" - confusing for
     * the player watching the line. Comparing the object's TOP EDGE
     * (center + radius) instead makes "crossed the line" match exactly
     * what the eye sees touching the line.
     */
    public boolean isAboveDangerLine(ObjectEntity entity) {
        float topEdgeY = entity.getPixelPosition().y + entity.getLevel().getRadius();
        return topEdgeY > GameConstants.DANGER_LINE_Y;
    }

    public World getWorld() {
        return world;
    }

    public void dispose() {
        world.dispose();
    }
}
