package com.satyam.fruitmerge.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * GOAL (Module 7 scope, revised):
 * Gives each of the 12 ObjectLevels a visually DISTINCT silhouette, drawn
 * entirely from ShapeRenderer primitives (circles, ellipses, triangles,
 * lines) - no external image/sprite files exist yet, so this follows the
 * same "procedural art" approach UiFactory already used for the Scene2D
 * Skin (Module 4): build the look from code instead of blocking on art
 * that doesn't exist.
 *
 * REVISION NOTE: the original Module 7 version drew every fruit as one
 * flat base color + a single highlight ellipse, which read as flat/plasticky
 * next to shaded, cel-style reference art. This version adds a consistent
 * 4-layer shading recipe (dark rim -> base fill -> soft bottom shadow ->
 * glossy top-left highlight) applied to every shape, which is what
 * actually sells "rounded and glossy" instead of "flat colored disc" -
 * cheap to fake with ShapeRenderer (no shader/gradient support needed),
 * same trick real 2D mobile games use for flat-shaded fruit/gem art.
 *
 * WHY DOES BOX2D PHYSICS NOT CHANGE AT ALL?
 * Every level still collides as a plain CircleShape (see
 * ObjectEntity.create()) - a hexagonal "crystal" or a flower with petals
 * still physically behaves as a perfect circle for collision purposes.
 * This is a deliberate simplification: matching an irregular visual
 * shape's ACTUAL collision polygon would be far more expensive to
 * simulate (and Box2D's stability guarantees are strongest for circles/
 * convex polygons, not concave flower/star shapes) for a visual
 * difference most players would never consciously notice mid-game.
 *
 * WHY A SEPARATE CLASS INSTEAD OF INLINE IN ObjectEntity.render()?
 * A switch across 12 hand-drawn shapes is a lot of drawing code - keeping
 * it here means ObjectEntity itself stays focused on "bridge to Box2D".
 * If real sprite art arrives later, THIS is the only file that needs to
 * be deleted/replaced (a future SpriteBatch-based version could swap in
 * `batch.draw(textureRegion, ...)` calls here and nothing in ObjectEntity
 * or anywhere else needs to change). GameScreen's drop-preview piece also
 * calls straight into this class now, so the piece you're aiming with
 * looks identical to the piece that lands - no separate "flat placeholder
 * circle" code path to keep in sync anymore.
 */
public final class FruitArt {

    private static final Color STEM_BROWN = new Color(0.42f, 0.27f, 0.15f, 1f);
    private static final Color LEAF_GREEN = new Color(0.30f, 0.62f, 0.25f, 1f);
    private static final Color LEAF_VEIN_GREEN = new Color(0.18f, 0.40f, 0.15f, 1f);
    private static final Color HIGHLIGHT_WHITE = new Color(1f, 1f, 1f, 0.55f);
    private static final Color HIGHLIGHT_WHITE_SOFT = new Color(1f, 1f, 1f, 0.28f);
    private static final Color SHADOW_TINT = new Color(0f, 0f, 0f, 0.16f);

    private static final Color scratchDark = new Color();
    private static final Color scratchLight = new Color();

    private FruitArt() {}

    /** Draws the given level's silhouette centered at (x, y) with the given (already spawn-animation-scaled) radius. */
    public static void draw(ShapeRenderer r, ObjectLevel level, float x, float y, float radius) {
        switch (level) {
            case SEED:           drawSeed(r, x, y, radius); break;
            case SPROUT:         drawSprout(r, x, y, radius); break;
            case LEAF:           drawLeaf(r, x, y, radius); break;
            case BUD:            drawBud(r, x, y, radius); break;
            case FLOWER:         drawFlower(r, x, y, radius); break;
            case FRUIT:          drawRoundFruit(r, x, y, radius, level.getColor(), false); break;
            case GOLDEN_FRUIT:   drawRoundFruit(r, x, y, radius, level.getColor(), true); break;
            case CRYSTAL_FRUIT:  drawCrystal(r, x, y, radius); break;
            case MYTHIC_FRUIT:   drawMythic(r, x, y, radius); break;
            case GALAXY_FRUIT:   drawGalaxy(r, x, y, radius); break;
            case COSMIC_FRUIT:   drawCosmic(r, x, y, radius); break;
            case INFINITY_FRUIT: drawInfinity(r, x, y, radius); break;
        }
    }

    // ---------------- Shared shading recipe ----------------

    private static Color darken(Color base, float amount) {
        scratchDark.set(base);
        scratchDark.r *= (1f - amount);
        scratchDark.g *= (1f - amount);
        scratchDark.b *= (1f - amount);
        scratchDark.a = base.a;
        return scratchDark;
    }

    private static Color lighten(Color base, float amount) {
        scratchLight.set(base);
        scratchLight.r = scratchLight.r + (1f - scratchLight.r) * amount;
        scratchLight.g = scratchLight.g + (1f - scratchLight.g) * amount;
        scratchLight.b = scratchLight.b + (1f - scratchLight.b) * amount;
        scratchLight.a = base.a;
        return scratchLight;
    }

    /**
     * The core "make a flat circle look rounded and glossy" recipe, reused
     * by every round-bodied stage:
     *   1. Dark rim - a slightly larger, darkened disc drawn first, so a
     *      thin dark edge peeks out all around (fakes an outline/stroke
     *      without ever leaving ShapeType.Filled).
     *   2. Base fill - the actual level color, inset a few percent inside the rim.
     *   3. Bottom shadow - a darkened, semi-transparent ellipse hugging the
     *      lower edge, suggesting the underside is turned away from the light.
     *   4. Top-left gloss - a bright, semi-transparent ellipse suggesting a
     *      light source above-left, plus a tiny hard sparkle for "wet/shiny".
     */
    private static void drawShadedDisc(ShapeRenderer r, float x, float y, float radius, Color baseColor, int segments) {
        r.setColor(darken(baseColor, 0.35f));
        r.circle(x, y, radius, segments);

        r.setColor(baseColor);
        r.circle(x, y, radius * 0.94f, segments);

        r.setColor(SHADOW_TINT);
        r.ellipse(x - radius * 0.62f, y - radius * 0.82f, radius * 1.24f, radius * 0.85f, segments);

        r.setColor(HIGHLIGHT_WHITE_SOFT);
        r.ellipse(x - radius * 0.55f, y + radius * 0.05f, radius * 0.75f, radius * 0.9f, Math.max(segments / 2, 10));

        r.setColor(HIGHLIGHT_WHITE);
        r.ellipse(x - radius * 0.38f, y + radius * 0.32f, radius * 0.30f, radius * 0.42f, Math.max(segments / 2, 8));
    }

    // ---------------- Early growth stages ----------------

    private static void drawSeed(ShapeRenderer r, float x, float y, float radius) {
        Color base = ObjectLevel.SEED.getColor();
        // A teardrop: a tall ellipse body with rim + gloss - reads as a small polished seed/pip.
        r.setColor(darken(base, 0.35f));
        r.ellipse(x - radius * 0.85f, y - radius * 1.05f, radius * 1.7f, radius * 2.1f, 20);
        r.setColor(base);
        r.ellipse(x - radius * 0.78f, y - radius * 0.98f, radius * 1.56f, radius * 1.96f, 20);
        r.setColor(HIGHLIGHT_WHITE);
        r.ellipse(x - radius * 0.35f, y + radius * 0.15f, radius * 0.5f, radius * 0.7f, 12);
    }

    private static void drawSprout(ShapeRenderer r, float x, float y, float radius) {
        drawShadedDisc(r, x, y, radius, ObjectLevel.SPROUT.getColor(), 22);
        // one small curved sprig poking out the top
        r.setColor(LEAF_GREEN);
        r.ellipse(x - radius * 0.1f, y + radius * 0.7f, radius * 0.5f, radius * 0.9f, 12);
        r.setColor(lighten(LEAF_GREEN, 0.3f));
        r.ellipse(x - radius * 0.02f, y + radius * 0.85f, radius * 0.18f, radius * 0.4f, 8);
    }

    private static void drawLeaf(ShapeRenderer r, float x, float y, float radius) {
        Color base = ObjectLevel.LEAF.getColor();
        // elongated ellipse for the leaf blade, with rim + gloss for depth
        r.setColor(darken(base, 0.35f));
        r.ellipse(x - radius * 1.05f, y - radius * 0.7f, radius * 2.1f, radius * 1.4f, 26);
        r.setColor(base);
        r.ellipse(x - radius, y - radius * 0.65f, radius * 2f, radius * 1.3f, 26);
        r.setColor(HIGHLIGHT_WHITE_SOFT);
        r.ellipse(x - radius * 0.7f, y - radius * 0.05f, radius * 0.9f, radius * 0.55f, 16);
        // center vein
        r.setColor(LEAF_VEIN_GREEN);
        r.rectLine(x - radius * 0.9f, y, x + radius * 0.9f, y, Math.max(radius * 0.08f, 1f));
    }

    private static void drawBud(ShapeRenderer r, float x, float y, float radius) {
        Color base = ObjectLevel.BUD.getColor();
        r.setColor(darken(base, 0.35f));
        r.ellipse(x - radius * 0.82f, y - radius * 1.05f, radius * 1.64f, radius * 2.1f, 22);
        r.setColor(base);
        r.ellipse(x - radius * 0.75f, y - radius * 0.98f, radius * 1.5f, radius * 1.96f, 22);
        r.setColor(HIGHLIGHT_WHITE_SOFT);
        r.ellipse(x - radius * 0.4f, y - radius * 0.1f, radius * 0.55f, radius * 0.8f, 14);
        // a petal-tip peeking out the top of the still-closed bud
        r.setColor(new Color(0.95f, 0.7f, 0.78f, 1f));
        r.triangle(
                x, y + radius * 0.9f,
                x - radius * 0.35f, y + radius * 0.3f,
                x + radius * 0.35f, y + radius * 0.3f
        );
    }

    private static void drawFlower(ShapeRenderer r, float x, float y, float radius) {
        Color petalColor = ObjectLevel.FLOWER.getColor();
        int petalCount = 6;
        float petalRadius = radius * 0.5f;
        for (int i = 0; i < petalCount; i++) {
            float angle = i * (360f / petalCount) * MathUtils.degreesToRadians;
            float px = x + MathUtils.cos(angle) * radius * 0.55f;
            float py = y + MathUtils.sin(angle) * radius * 0.55f;
            r.setColor(darken(petalColor, 0.3f));
            r.circle(px, py, petalRadius, 18);
            r.setColor(petalColor);
            r.circle(px, py, petalRadius * 0.88f, 18);
            r.setColor(HIGHLIGHT_WHITE_SOFT);
            r.circle(px - petalRadius * 0.2f, py + petalRadius * 0.2f, petalRadius * 0.35f, 10);
        }
        r.setColor(darken(new Color(0.98f, 0.85f, 0.35f, 1f), 0.25f));
        r.circle(x, y, radius * 0.46f, 18); // flower center rim
        r.setColor(new Color(0.98f, 0.85f, 0.35f, 1f));
        r.circle(x, y, radius * 0.42f, 18);
        r.setColor(HIGHLIGHT_WHITE);
        r.circle(x - radius * 0.1f, y + radius * 0.1f, radius * 0.12f, 8);
    }

    // ---------------- Fruit-family stages (share one base "apple" silhouette) ----------------

    private static void drawRoundFruit(ShapeRenderer r, float x, float y, float radius, Color bodyColor, boolean golden) {
        drawShadedDisc(r, x, y, radius, bodyColor, 30);

        // stem
        r.setColor(STEM_BROWN);
        r.rectLine(x, y + radius * 0.9f, x, y + radius * 1.25f, Math.max(radius * 0.12f, 1.5f));

        // small leaf beside the stem
        r.setColor(darken(LEAF_GREEN, 0.25f));
        r.ellipse(x + radius * 0.03f, y + radius * 0.92f, radius * 0.54f, radius * 0.34f, 14);
        r.setColor(LEAF_GREEN);
        r.ellipse(x + radius * 0.05f, y + radius * 0.95f, radius * 0.5f, radius * 0.3f, 14);

        if (golden) {
            drawSparkle(r, x + radius * 0.55f, y + radius * 0.5f, radius * 0.28f, Color.WHITE);
            drawSparkle(r, x - radius * 0.5f, y - radius * 0.35f, radius * 0.16f, new Color(1f, 1f, 0.85f, 0.9f));
        }
    }

    // ---------------- Advanced / "cosmic" tier stages ----------------

    private static void drawCrystal(ShapeRenderer r, float x, float y, float radius) {
        // Low segment count (6) makes ShapeRenderer's circle() draw a visibly
        // faceted hexagon instead of a smooth circle - a cheap way to fake a "gem" cut.
        Color base = ObjectLevel.CRYSTAL_FRUIT.getColor();
        r.setColor(darken(base, 0.4f));
        r.circle(x, y, radius, 6);
        r.setColor(base);
        r.circle(x, y, radius * 0.9f, 6);
        // faceted inner triangle shading (fake cut-gem facets)
        r.setColor(lighten(base, 0.35f));
        r.triangle(x, y + radius * 0.85f, x - radius * 0.78f, y - radius * 0.5f, x + radius * 0.1f, y - radius * 0.1f);
        r.setColor(darken(base, 0.15f));
        r.triangle(x, y + radius * 0.85f, x + radius * 0.1f, y - radius * 0.1f, x + radius * 0.78f, y - radius * 0.5f);
        r.setColor(HIGHLIGHT_WHITE);
        r.triangle(
                x - radius * 0.3f, y + radius * 0.5f,
                x, y + radius * 0.1f,
                x + radius * 0.1f, y + radius * 0.6f
        );
    }

    private static void drawMythic(ShapeRenderer r, float x, float y, float radius) {
        // a faint swirling aura ring around the fruit body, drawn BEHIND it
        // (Module 6's own glow rings from ObjectEntity sit further out than this)
        r.setColor(new Color(0.85f, 0.6f, 1f, 0.45f));
        r.circle(x, y, radius * 1.08f, 30);
        drawRoundFruit(r, x, y, radius * 0.9f, ObjectLevel.MYTHIC_FRUIT.getColor(), false);
    }

    private static void drawGalaxy(ShapeRenderer r, float x, float y, float radius) {
        drawRoundFruit(r, x, y, radius * 0.85f, ObjectLevel.GALAXY_FRUIT.getColor(), false);
        r.setColor(Color.WHITE);
        for (int i = 0; i < 6; i++) {
            float angle = (i * 61.8f) * MathUtils.degreesToRadians; // deterministic golden-angle scatter (no per-frame randomness/flicker)
            float dist = radius * (0.45f + 0.45f * ((i * 37) % 10) / 10f);
            float sx = x + MathUtils.cos(angle) * dist;
            float sy = y + MathUtils.sin(angle) * dist;
            r.circle(sx, sy, radius * 0.045f, 6);
        }
    }

    private static void drawCosmic(ShapeRenderer r, float x, float y, float radius) {
        // back half of the ring (behind the fruit body)
        r.setColor(new Color(0.6f, 0.55f, 0.85f, 0.55f));
        r.ellipse(x - radius * 1.15f, y - radius * 0.18f, radius * 2.3f, radius * 0.36f, 30);
        drawRoundFruit(r, x, y, radius * 0.8f, ObjectLevel.COSMIC_FRUIT.getColor(), false);
        // front half accent so the ring reads as passing IN FRONT on the near side
        r.setColor(new Color(0.75f, 0.68f, 0.95f, 0.75f));
        r.ellipse(x - radius * 1.15f, y - radius * 0.3f, radius * 2.3f, radius * 0.2f, 30);
    }

    private static void drawInfinity(ShapeRenderer r, float x, float y, float radius) {
        drawRoundFruit(r, x, y, radius * 0.85f, ObjectLevel.INFINITY_FRUIT.getColor(), true);
        // an infinity symbol (two small filled loops side-by-side) floating just above the fruit
        r.setColor(new Color(0.5f, 0.7f, 1f, 0.9f));
        float loopRadius = radius * 0.22f;
        float loopY = y + radius * 1.15f;
        r.circle(x - loopRadius, loopY, loopRadius, 14);
        r.circle(x + loopRadius, loopY, loopRadius, 14);
        r.setColor(HIGHLIGHT_WHITE);
        r.circle(x - loopRadius, loopY + loopRadius * 0.25f, loopRadius * 0.35f, 8);
        r.circle(x + loopRadius, loopY + loopRadius * 0.25f, loopRadius * 0.35f, 8);
    }

    private static void drawSparkle(ShapeRenderer r, float x, float y, float size, Color color) {
        r.setColor(color);
        r.triangle(x - size, y, x, y - size * 0.3f, x, y + size * 0.3f);
        r.triangle(x, y - size, x - size * 0.3f, y, x + size * 0.3f, y);
    }
}
