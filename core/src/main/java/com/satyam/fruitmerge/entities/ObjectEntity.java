package com.satyam.fruitmerge.entities;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL:
 * Bridges "our game's idea of an object" (a Seed, a Fruit, etc.) with
 * "Box2D's idea of a body" (a mass point with a shape). Every dropped
 * object in the container is one ObjectEntity.
 *
 * WHY WRAP THE BODY INSTEAD OF USING Body DIRECTLY?
 * Box2D's Body class has no idea what "level" or "already merging" means -
 * it only knows physics. We attach an ObjectEntity to the Body's
 * setUserData() so that when a collision happens, GameContactListener
 * can ask "what game-level is this body?" - this is the standard LibGDX+
 * Box2D pattern for connecting physics bodies to game objects.
 */
public class ObjectEntity {

    private final Body body;
    private final ObjectLevel level;

    // Used by MergeManager (Module 3) to avoid double-merging the same
    // object twice in one frame if it touches two identical objects at once.
    private boolean markedForMerge = false;
    private boolean markedForDestroy = false;

    // Module 6: seconds elapsed since this object was created - drives the
    // "pop-in" spawn scale animation in getSpawnScale() below. Deliberately
    // owned here (not in GameScreen) because the animation is intrinsic to
    // the object itself, not to any one screen that happens to be drawing it.
    private float age = 0f;

    private ObjectEntity(Body body, ObjectLevel level) {
        this.body = body;
        this.level = level;
    }

    /**
     * Factory method: creates the Box2D body + fixture and wraps it.
     * A factory method (instead of a public constructor) is used here
     * because body creation involves several ordered steps (BodyDef ->
     * body -> Shape -> FixtureDef -> attach -> dispose shape) that must
     * never be done out of order - hiding that behind one static method
     * prevents mistakes when other classes want to spawn an object.
     */
    public static ObjectEntity create(World world, float x, float y, ObjectLevel level) {
        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.DynamicBody;
        bodyDef.position.set(x / GameConstants.PIXELS_TO_METERS, y / GameConstants.PIXELS_TO_METERS);
        bodyDef.linearDamping = 0.1f;    // slight air resistance so objects settle naturally
        bodyDef.angularDamping = 0.3f;
        bodyDef.fixedRotation = false;   // allow tumbling for a "juicy" physical feel

        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(level.getRadius() / GameConstants.PIXELS_TO_METERS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.4f;
        fixtureDef.restitution = 0.15f; // small bounce - satisfying but not chaotic

        Fixture fixture = body.createFixture(fixtureDef);
        shape.dispose(); // Shape geometry is copied into the fixture internally - safe (and required) to dispose here.

        ObjectEntity entity = new ObjectEntity(body, level);
        fixture.setUserData(entity); // lets ContactListener retrieve this entity from a Fixture
        body.setUserData(entity);    // also stored on the body itself for convenience

        return entity;
    }

    /** World-space pixel position (converts Box2D meters back to our pixel units). */
    public Vector2 getPixelPosition() {
        Vector2 meters = body.getPosition();
        return new Vector2(meters.x * GameConstants.PIXELS_TO_METERS, meters.y * GameConstants.PIXELS_TO_METERS);
    }

    public float getRotationDegrees() {
        return (float) Math.toDegrees(body.getAngle());
    }

    public ObjectLevel getLevel() {
        return level;
    }

    public Body getBody() {
        return body;
    }

    public boolean isMarkedForMerge() {
        return markedForMerge;
    }

    public void markForMerge() {
        this.markedForMerge = true;
    }

    public boolean isMarkedForDestroy() {
        return markedForDestroy;
    }

    public void markForDestroy() {
        this.markedForDestroy = true;
    }

    /** Call once per frame from GameScreen for every live entity - advances the spawn-pop animation clock. */
    public void update(float delta) {
        age += delta;
    }

    /**
     * Module 6: current visual scale (0..~1.05..1.0) for the "pop-in"
     * animation - grows from nothing with a slight overshoot ("ease out
     * back") instead of snapping straight to full size. This is a purely
     * VISUAL scale; the Box2D fixture's actual collision radius never
     * changes, so physics behavior is completely unaffected by the
     * animation (a newly-merged object collides at full size immediately,
     * it just visually "pops" into view).
     */
    private float getSpawnScale() {
        if (age >= GameConstants.SPAWN_ANIM_DURATION_SECONDS) {
            return 1f;
        }
        float t = age / GameConstants.SPAWN_ANIM_DURATION_SECONDS;
        // Standard "ease out back" formula: overshoots past 1.0 briefly
        // then settles - the classic satisfying "squishy pop" easing curve.
        float overshoot = 1.70158f;
        float tMinus1 = t - 1f;
        return tMinus1 * tMinus1 * ((overshoot + 1f) * tMinus1 + overshoot) + 1f;
    }

    /**
     * Placeholder rendering: a flat colored circle with soft glow rings
     * behind it, scaled by the spawn-pop animation. Module 7's real
     * sprite art (once produced) replaces just the body of this method -
     * nothing outside this class needs to change when that happens.
     *
     * MUST be called inside a ShapeRenderer.Filled batch with GL_BLEND
     * already enabled (see GameScreen.draw()) - otherwise the glow
     * rings' fading alpha has no visible effect.
     */
    public void render(ShapeRenderer renderer) {
        Vector2 pos = getPixelPosition();
        float scale = getSpawnScale();
        float radius = level.getRadius() * scale;

        // Soft glow: a few concentric rings behind the object, each
        // progressively larger and more transparent - cheap to fake with
        // ShapeRenderer (no actual radial-gradient shader needed) and
        // reads as a gentle "aura" rather than a hard-edged flat circle.
        for (int ring = GameConstants.GLOW_RING_COUNT; ring >= 1; ring--) {
            float ringRadius = radius + ring * GameConstants.GLOW_RING_SPACING;
            float ringAlpha = GameConstants.GLOW_RING_MAX_ALPHA * (1f - (ring - 1f) / GameConstants.GLOW_RING_COUNT);
            renderer.setColor(level.getColor().r, level.getColor().g, level.getColor().b, ringAlpha);
            renderer.circle(pos.x, pos.y, ringRadius, 24);
        }

        renderer.setColor(level.getColor());
        FruitArt.draw(renderer, level, pos.x, pos.y, radius);
    }

    /** Call this before removing the entity from the world's body list. */
    public void destroyFromWorld(World world) {
        world.destroyBody(body);
    }
}
