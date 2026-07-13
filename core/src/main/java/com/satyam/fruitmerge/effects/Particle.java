package com.satyam.fruitmerge.effects;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;

/**
 * GOAL:
 * A single "spark" in a merge burst - just a position, a velocity, a color,
 * and a countdown timer. Deliberately dumb (no behavior beyond "move and
 * fade") because juice effects like this are cheap to fake: the player's
 * eye only needs a quick flash of motion and color to read "something
 * satisfying just happened", not a physically accurate simulation.
 *
 * WHY A PLAIN OBJECT INSTEAD OF ANOTHER Box2D BODY?
 * Giving every particle a real Box2D body would mean 10-40 EXTRA physics
 * bodies created and destroyed on every single merge - wasteful, and
 * pointless since particles never need to collide with anything. Simple
 * hand-rolled position += velocity * delta math is standard practice for
 * purely cosmetic effects.
 */
class Particle {

    private final Vector2 position = new Vector2();
    private final Vector2 velocity = new Vector2();
    private final Color color = new Color();
    private float radius;

    private float lifetime;     // total seconds this particle lives for
    private float age;          // seconds elapsed since spawn

    /** Re-initializes this particle for reuse - see ParticleManager's pooling comment for why. */
    void reset(float x, float y, float vx, float vy, float radius, float lifetime, Color color) {
        this.position.set(x, y);
        this.velocity.set(vx, vy);
        this.radius = radius;
        this.lifetime = lifetime;
        this.age = 0f;
        this.color.set(color);
    }

    /** Returns false once this particle's time is up and it should be recycled. */
    boolean update(float delta) {
        age += delta;
        position.mulAdd(velocity, delta);
        // Gentle deceleration so bursts feel like they're "settling", not
        // flying forever in a straight line.
        velocity.scl(0.90f);
        return age < lifetime;
    }

    float getX() {
        return position.x;
    }

    float getY() {
        return position.y;
    }

    float getRadius() {
        // Shrinks linearly to 0 over its lifetime - a particle that's about
        // to disappear should visibly be getting smaller, not popping out
        // of existence at full size.
        float lifeRatio = 1f - (age / lifetime);
        return radius * Math.max(lifeRatio, 0f);
    }

    Color getColor() {
        // Fade alpha out over the particle's life (same lifeRatio idea as radius).
        float lifeRatio = 1f - (age / lifetime);
        color.a = Math.max(lifeRatio, 0f);
        return color;
    }
}
