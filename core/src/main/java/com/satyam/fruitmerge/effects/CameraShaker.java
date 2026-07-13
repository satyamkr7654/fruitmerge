package com.satyam.fruitmerge.effects;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL (Module 6 scope):
 * Gives the camera a satisfying "impact" jitter on merges and hard
 * collisions, without any external shake library or Perlin-noise texture.
 *
 * WHY "TRAUMA" INSTEAD OF DIRECTLY SETTING A SHAKE STRENGTH?
 * This is the standard technique from Squirrel Eiserloh's well-known GDC
 * talk "Juicing Your Cameras With Math": instead of the caller deciding
 * "shake at strength X for Y seconds" (which requires every caller to
 * pick good numbers and manage a timer), the caller just ADDS trauma
 * (0..1) whenever something impactful happens. CameraShaker itself:
 *   1. Decays trauma back toward 0 automatically every frame.
 *   2. Converts CURRENT trauma into an actual pixel offset using
 *      trauma SQUARED (not trauma directly).
 *
 * WHY SQUARE THE TRAUMA VALUE?
 * A linear mapping (offset = trauma * maxOffset) makes the shake feel
 * weirdly constant-strength right up until it abruptly stops. Squaring
 * it means: near-zero trauma barely shakes at all (quadratically small),
 * but the moment trauma spikes toward 1.0 (a big merge), the shake gets
 * disproportionately stronger - which matches how a REAL impact feels:
 * a sharp jolt that fades out quickly, not a constant wobble.
 *
 * REAL-LIFE ANALOGY:
 * Think of trauma like adrenaline after being startled - it spikes
 * instantly, then gradually fades. The shakier your hands are (higher
 * trauma), the more a NEW startle amplifies the shakiness rather than
 * just adding a fixed amount - that's exactly what squaring simulates.
 */
public class CameraShaker {

    private float trauma = 0f;

    /** Call whenever something impactful happens (merge, hard collision). Stacks, clamped to 1.0 max. */
    public void addTrauma(float amount) {
        trauma = MathUtils.clamp(trauma + amount, 0f, 1f);
    }

    /** Call once per frame, BEFORE getOffset(), regardless of whether trauma is currently zero. */
    public void update(float delta) {
        if (trauma > 0f) {
            trauma = Math.max(0f, trauma - GameConstants.SHAKE_TRAUMA_DECAY_PER_SECOND * delta);
        }
    }

    /**
     * Returns this frame's camera offset in pixels. Uses plain random
     * jitter (not Perlin noise) for simplicity - see the "Optimization"
     * notes for when upgrading to noise-based shake is worth it.
     */
    public Vector2 getOffset() {
        if (trauma <= 0f) {
            return Vector2.Zero;
        }
        float shake = trauma * trauma;
        float offsetX = GameConstants.SHAKE_MAX_OFFSET_PIXELS * shake * MathUtils.random(-1f, 1f);
        float offsetY = GameConstants.SHAKE_MAX_OFFSET_PIXELS * shake * MathUtils.random(-1f, 1f);
        return new Vector2(offsetX, offsetY);
    }

    public boolean isShaking() {
        return trauma > 0.001f;
    }
}
