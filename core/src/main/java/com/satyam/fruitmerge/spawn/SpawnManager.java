package com.satyam.fruitmerge.spawn;

import com.badlogic.gdx.math.MathUtils;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.entities.ObjectLevel;

/**
 * GOAL:
 * Decides which ObjectLevel the player drops next. In Module 2, GameScreen
 * picked a uniformly random early level inline (every level equally likely).
 * That felt wrong: SEED and INFINITY_FRUIT should NOT be equally common to
 * draw. SpawnManager replaces that with a WEIGHTED random pick (see
 * GameConstants.SPAWN_WEIGHTS) so small objects show up far more often -
 * this is what makes merge-puzzle games feel "fair" and keeps the container
 * from instantly flooding with big objects.
 *
 * WHY TRACK "current" AND "upcoming" INSTEAD OF JUST ONE LEVEL?
 * Almost every merge game shows the player a small "next up" preview icon
 * next to the drop preview, so they can plan ahead one move in advance.
 * By keeping two rolled values instead of one, Module 4's HUD can display
 * getUpcomingLevel() as a tiny icon with zero changes needed here later.
 *
 * REAL-LIFE ANALOGY:
 * Think of a gumball machine that's been pre-loaded to show you the gumball
 * you're about to get (through the little window) AND the one that will
 * queue up right behind it - not a total surprise, but not fully visible
 * either.
 */
public class SpawnManager {

    private final ObjectLevel[] spawnablePool;
    private final float[] weights;

    private ObjectLevel current;
    private ObjectLevel upcoming;

    public SpawnManager() {
        this.spawnablePool = ObjectLevel.earlySpawnableLevels();
        this.weights = GameConstants.SPAWN_WEIGHTS;

        if (weights.length != spawnablePool.length) {
            // Fail loudly at startup rather than silently mis-weighting spawns -
            // a mismatch here means someone edited one array but not the other.
            throw new IllegalStateException(
                    "GameConstants.SPAWN_WEIGHTS length (" + weights.length +
                    ") must match ObjectLevel.earlySpawnableLevels() length (" +
                    spawnablePool.length + ")"
            );
        }

        this.current = rollWeighted();
        this.upcoming = rollWeighted();
    }

    /** The level that will be dropped the NEXT time the player taps/clicks. */
    public ObjectLevel getCurrentLevel() {
        return current;
    }

    /** The level queued up after that - useful for a "next up" HUD icon (Module 4). */
    public ObjectLevel getUpcomingLevel() {
        return upcoming;
    }

    /**
     * Call this exactly once, at the moment a drop actually happens.
     * Returns the level that should be spawned right now, then advances
     * the queue (upcoming becomes current, and a brand new level is rolled
     * to become the new upcoming).
     */
    public ObjectLevel consumeAndAdvance() {
        ObjectLevel dropped = current;
        current = upcoming;
        upcoming = rollWeighted();
        return dropped;
    }

    /**
     * Weighted random selection using the "cumulative sum" technique:
     * imagine laying the weights end-to-end on a number line from 0 to 1
     * (e.g. SEED takes [0.00, 0.40), SPROUT takes [0.40, 0.68), ...) then
     * throwing a dart at a random point between 0 and 1 - whichever slice
     * the dart lands in wins. Bigger slices (higher weight) are simply
     * more likely to get hit, exactly like a bigger wedge on a spinner.
     */
    private ObjectLevel rollWeighted() {
        float roll = MathUtils.random();
        float cumulative = 0f;

        for (int i = 0; i < weights.length; i++) {
            cumulative += weights[i];
            if (roll <= cumulative) {
                return spawnablePool[i];
            }
        }

        // Floating point rounding could theoretically leave `roll` a hair
        // above the final cumulative sum - fall back to the last slice
        // instead of crashing.
        return spawnablePool[spawnablePool.length - 1];
    }
}
