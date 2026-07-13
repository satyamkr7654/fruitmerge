package com.satyam.fruitmerge.entities;

import com.badlogic.gdx.graphics.Color;

/**
 * GOAL:
 * Defines our OWN original 12-level progression theme. Instead of copying
 * any existing game's fruit theme, we use a "plant growth" theme - a seed
 * growing all the way into a cosmic life-form. This keeps the mechanic
 * (merge two identical -> next level) while being visually/thematically
 * original, as required.
 *
 * Radius and color are placeholders (flat colors via ShapeRenderer) since
 * real art assets come in Module 3 (Assets & Visual Polish). Replacing
 * these placeholder circles with sprites later requires touching ONLY
 * this enum + the render() method in ObjectEntity - nowhere else -
 * because every other system (physics, merge, scoring) only depends on
 * the `level` ordinal, not on how it's drawn.
 */
public enum ObjectLevel {
    SEED(30f, new Color(0.55f, 0.35f, 0.20f, 1f)),
    SPROUT(38f, new Color(0.60f, 0.70f, 0.25f, 1f)),
    LEAF(47f, new Color(0.30f, 0.65f, 0.25f, 1f)),
    BUD(57f, new Color(0.85f, 0.55f, 0.65f, 1f)),
    FLOWER(68f, new Color(0.95f, 0.45f, 0.60f, 1f)),
    FRUIT(80f, new Color(0.95f, 0.55f, 0.15f, 1f)),
    GOLDEN_FRUIT(93f, new Color(1.0f, 0.84f, 0.2f, 1f)),
    CRYSTAL_FRUIT(107f, new Color(0.55f, 0.85f, 0.95f, 1f)),
    MYTHIC_FRUIT(122f, new Color(0.65f, 0.35f, 0.90f, 1f)),
    GALAXY_FRUIT(138f, new Color(0.25f, 0.20f, 0.55f, 1f)),
    COSMIC_FRUIT(155f, new Color(0.15f, 0.10f, 0.35f, 1f)),
    INFINITY_FRUIT(175f, new Color(0.95f, 0.95f, 1.0f, 1f));

    private final float radius;
    private final Color color;

    ObjectLevel(float radius, Color color) {
        this.radius = radius;
        this.color = color;
    }

    public float getRadius() {
        return radius;
    }

    public Color getColor() {
        return color;
    }

    /** Returns the next evolution stage, or null if this is already the max level (Module 3 uses this on merge). */
    public ObjectLevel next() {
        int nextOrdinal = this.ordinal() + 1;
        ObjectLevel[] values = values();
        if (nextOrdinal >= values.length) {
            return null; // already at INFINITY_FRUIT - Module 3 will award a special bonus here
        }
        return values[nextOrdinal];
    }

    /** Used by SpawnManager (Module 3) to only spawn "early" levels, never advanced ones directly. */
    public static ObjectLevel[] earlySpawnableLevels() {
        // Only the first 5 levels are ever spawned randomly - later levels only appear via merging.
        return new ObjectLevel[] { SEED, SPROUT, LEAF, BUD, FLOWER };
    }
}
