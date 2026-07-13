package com.satyam.fruitmerge.effects;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL:
 * Owns every cosmetic burst effect in the game (currently: merge sparks).
 * MergeManager calls spawnMergeBurst(...) whenever two objects combine;
 * GameScreen calls update(delta) and render(shapeRenderer) once per frame,
 * the same way it already drives PhysicsManager.
 *
 * WHY POOL PARTICLES INSTEAD OF `new Particle()` EVERY BURST?
 * A single merge can spawn 14-40 particles, and merges can happen several
 * times per second during a busy game. Allocating (and then garbage-
 * collecting) dozens of tiny objects every second is exactly the kind of
 * churn that causes visible stutter on Android - the GC pausing the app
 * to clean up is much more noticeable on a phone than on a desktop dev
 * machine. Instead, we pre-allocate a fixed pool of Particle objects once
 * and just REUSE the dead ones (reset() overwrites old data) - the same
 * "object pool" pattern LibGDX itself encourages for anything spawned
 * frequently and briefly.
 *
 * REAL-LIFE ANALOGY:
 * Like a restaurant with a fixed set of trays instead of buying a new tray
 * for every customer and throwing it away after - you wash and reuse the
 * same trays constantly instead of generating tray-shaped trash all day.
 */
public class ParticleManager {

    // Generous fixed pool size - comfortably covers several simultaneous
    // max-level bursts (40 particles each) without ever needing to grow.
    private static final int POOL_SIZE = 300;

    private final Array<Particle> pool = new Array<>(false, POOL_SIZE);
    private final Array<Particle> active = new Array<>(false, POOL_SIZE);

    public ParticleManager() {
        for (int i = 0; i < POOL_SIZE; i++) {
            pool.add(new Particle());
        }
    }

    /** Standard burst used for every normal merge (see GameConstants.PARTICLES_PER_MERGE). */
    public void spawnMergeBurst(float x, float y, Color color) {
        spawnBurst(x, y, color, GameConstants.PARTICLES_PER_MERGE);
    }

    /** Bigger, showier burst reserved for the rare INFINITY_FRUIT + INFINITY_FRUIT merge. */
    public void spawnMaxLevelBurst(float x, float y, Color color) {
        spawnBurst(x, y, color, GameConstants.PARTICLES_PER_MAX_LEVEL_BURST);
    }

    private void spawnBurst(float x, float y, Color color, int count) {
        for (int i = 0; i < count; i++) {
            Particle particle = obtain();
            if (particle == null) {
                return; // pool exhausted (extremely unlikely) - just skip remaining sparks
            }

            // Spread particles in every direction ("radial burst") at a
            // randomized speed and lifetime so the effect reads as an
            // organic pop rather than a mechanical, identical ring.
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float speed = MathUtils.random(GameConstants.PARTICLE_MIN_SPEED, GameConstants.PARTICLE_MAX_SPEED);
            float vx = MathUtils.cos(angle) * speed;
            float vy = MathUtils.sin(angle) * speed;

            float radius = MathUtils.random(GameConstants.PARTICLE_MIN_RADIUS, GameConstants.PARTICLE_MAX_RADIUS);
            float lifetime = MathUtils.random(GameConstants.PARTICLE_MIN_LIFETIME, GameConstants.PARTICLE_MAX_LIFETIME);

            particle.reset(x, y, vx, vy, radius, lifetime, color);
            active.add(particle);
        }
    }

    /** Call once per frame, before render(), from GameScreen.render(delta). */
    public void update(float delta) {
        // Iterate backwards so we can remove-by-swap safely without
        // skipping the element that gets swapped into the current index.
        for (int i = active.size - 1; i >= 0; i--) {
            Particle particle = active.get(i);
            boolean stillAlive = particle.update(delta);
            if (!stillAlive) {
                active.removeIndex(i);
                pool.add(particle); // return it to the pool for reuse
            }
        }
    }

    /** Call once per frame inside an already-open ShapeRenderer.Filled batch. */
    public void render(ShapeRenderer renderer) {
        for (Particle particle : active) {
            renderer.setColor(particle.getColor());
            renderer.circle(particle.getX(), particle.getY(), particle.getRadius(), 12);
        }
    }

    private Particle obtain() {
        if (pool.size == 0) {
            return null;
        }
        return pool.pop();
    }
}
