package com.satyam.fruitmerge.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL:
 * Converts raw screen-pixel input (mouse on Desktop, finger on Android)
 * into a single "drop X position" our game understands, clamped so the
 * preview object never overlaps the container walls.
 *
 * WHY THIS WORKS IDENTICALLY FOR DESKTOP AND ANDROID:
 * LibGDX abstracts input: Gdx.input.getX()/getY() returns the mouse
 * position on desktop AND the primary touch/finger position on Android
 * automatically - we never need an if (isAndroid) branch here. This is
 * one of LibGDX's biggest productivity wins for cross-platform 2D games.
 *
 * REAL-LIFE ANALOGY:
 * Think of Gdx.input like a universal remote control adapter - whether
 * you plug in a "mouse" or a "touchscreen", it hands your game the same
 * simple signal: "here's a pointer, here's whether it's pressed."
 */
public class InputManager {

    private final OrthographicCamera camera;
    private final Vector3 touchPoint = new Vector3();

    private float dropCooldownTimer = 0f;

    public InputManager(OrthographicCamera camera) {
        this.camera = camera;
    }

    /** Call once per frame, BEFORE checking isDropRequested(), to advance the cooldown timer. */
    public void update(float delta) {
        if (dropCooldownTimer > 0f) {
            dropCooldownTimer -= delta;
        }
    }

    /**
     * Returns the X position (in world/pixel units) where the next object
     * should preview/hover, clamped inside the container so it never
     * visually overlaps a wall before being dropped.
     */
    public float getPreviewX(float objectRadius) {
        touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        camera.unproject(touchPoint); // converts screen pixels -> our world coordinates

        float minX = GameConstants.CONTAINER_LEFT_X + objectRadius;
        float maxX = GameConstants.CONTAINER_RIGHT_X - objectRadius;
        return MathUtils.clamp(touchPoint.x, minX, maxX);
    }

    /**
     * True exactly once on the frame the player releases a click/tap -
     * `justTouched()` on press instead of release feels less "commit-y"
     * for a drop mechanic (industry convention: drop-on-release feels
     * more deliberate than drop-on-press for drag-style controls).
     */
    public boolean isDropRequested() {
        if (dropCooldownTimer > 0f) {
            return false; // still cooling down from the last drop - prevents accidental spam
        }
        if (Gdx.input.justTouched()) {
            dropCooldownTimer = GameConstants.DROP_COOLDOWN_SECONDS;
            return true;
        }
        return false;
    }
}
