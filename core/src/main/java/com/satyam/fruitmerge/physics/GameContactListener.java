package com.satyam.fruitmerge.physics;

import com.badlogic.gdx.physics.box2d.Contact;
import com.badlogic.gdx.physics.box2d.ContactImpulse;
import com.badlogic.gdx.physics.box2d.ContactListener;
import com.badlogic.gdx.physics.box2d.Manifold;
import com.badlogic.gdx.utils.Array;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.entities.ObjectEntity;

/**
 * GOAL:
 * Listens to every collision Box2D detects and figures out: "are these
 * two objects the SAME level, and neither is already merging?" If yes,
 * queue the pair for MergeManager to process (Module 3).
 *
 * WHY NOT MERGE DIRECTLY INSIDE beginContact()?
 * Box2D explicitly forbids creating/destroying bodies or fixtures while
 * the physics World is mid-step - beginContact() fires DURING world.step().
 * Doing so causes crashes or corrupted physics state. The safe pattern
 * (used by every production Box2D game) is:
 *   1. Collect "interesting" contacts into a list during the callback.
 *   2. After world.step() fully finishes, a separate manager (MergeManager,
 *      Module 3) reads that list and safely performs merges.
 *
 * For Module 2, we only detect and log the pairs to prove the pipeline
 * works end-to-end; actual merging/scoring is Module 3's job.
 */
public class GameContactListener implements ContactListener {

    /** Simple pair holder - Module 3's MergeManager will drain and process this list each frame. */
    public static class MergeCandidate {
        public final ObjectEntity a;
        public final ObjectEntity b;

        public MergeCandidate(ObjectEntity a, ObjectEntity b) {
            this.a = a;
            this.b = b;
        }
    }

    /**
     * Module 5: fired from postSolve (see the class comment below) so
     * GameScreen can play a "thud" sound without GameContactListener
     * needing to know anything about AudioManager itself - same
     * decoupled-callback pattern MergeManager.MergeListener already uses.
     */
    public interface HardCollisionListener {
        void onHardCollision();
    }

    private final Array<MergeCandidate> pendingMerges = new Array<>();
    private HardCollisionListener hardCollisionListener;

    /** GameScreen wires this once at construction time (Module 5). */
    public void setHardCollisionListener(HardCollisionListener listener) {
        this.hardCollisionListener = listener;
    }

    @Override
    public void beginContact(Contact contact) {
        Object userDataA = contact.getFixtureA().getUserData();
        Object userDataB = contact.getFixtureB().getUserData();

        if (!(userDataA instanceof ObjectEntity) || !(userDataB instanceof ObjectEntity)) {
            return; // one of them is a wall or something else non-mergeable
        }

        ObjectEntity entityA = (ObjectEntity) userDataA;
        ObjectEntity entityB = (ObjectEntity) userDataB;

        if (entityA.isMarkedForMerge() || entityB.isMarkedForMerge()) {
            return; // already queued this frame - avoid double-processing
        }

        if (entityA.getLevel() == entityB.getLevel()) {
            entityA.markForMerge();
            entityB.markForMerge();
            pendingMerges.add(new MergeCandidate(entityA, entityB));
        }
    }

    @Override
    public void endContact(Contact contact) {
        // Not needed for Module 2/3's merge logic, kept empty intentionally.
    }

    @Override
    public void preSolve(Contact contact, Manifold oldManifold) {
        // Reserved for future use (e.g. disabling collision response temporarily during merge animation).
    }

    @Override
    public void postSolve(Contact contact, ContactImpulse impulse) {
        // Module 5: this is the exact use case Module 2's comment reserved
        // this callback for. Most settling/resting collisions produce a
        // small normal impulse and should stay silent - only a genuinely
        // hard impact (a heavy object dropped from height, a chain-reaction
        // shove) should trigger the "thud" sound.
        if (hardCollisionListener == null) {
            return;
        }
        float maxImpulse = 0f;
        for (float normalImpulse : impulse.getNormalImpulses()) {
            if (normalImpulse > maxImpulse) {
                maxImpulse = normalImpulse;
            }
        }
        if (maxImpulse >= GameConstants.HARD_COLLISION_IMPULSE_THRESHOLD) {
            hardCollisionListener.onHardCollision();
        }
    }

    /** MergeManager (Module 3) will call this once per frame, after physics step, and clear the list. */
    public Array<MergeCandidate> getPendingMerges() {
        return pendingMerges;
    }

    public void clearPendingMerges() {
        pendingMerges.clear();
    }
}
