package com.satyam.fruitmerge.merge;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.effects.ParticleManager;
import com.satyam.fruitmerge.entities.ObjectEntity;
import com.satyam.fruitmerge.entities.ObjectLevel;
import com.satyam.fruitmerge.physics.GameContactListener;
import com.satyam.fruitmerge.physics.PhysicsManager;

/**
 * GOAL:
 * This is the class GameContactListener's class-level Javadoc has been
 * pointing to since Module 2: "Module 3's MergeManager will drain and
 * process this list each frame." Every frame, AFTER physics has stepped,
 * MergeManager reads GameContactListener's queued same-level pairs and
 * turns each pair into: two objects destroyed, one new (next-level)
 * object created at their midpoint, a particle burst, and a score/coin
 * reward reported back to whoever is listening.
 *
 * WHY DOES GameScreen STILL OWN THE `entities` ARRAY INSTEAD OF MergeManager?
 * GameScreen is the only place that also SPAWNS new objects (from player
 * drops) and renders them - splitting "the list of live objects" across
 * two owners would invite bugs (which one is the source of truth?).
 * Instead, MergeManager is hand the SAME array each frame and mutates it
 * in place (removing the two merged objects, adding the result) - one
 * single owner (GameScreen), one single list, everyone who needs to touch
 * it is simply given a reference to it.
 *
 * WHY A LISTENER INTERFACE FOR SCORE/COINS INSTEAD OF MergeManager TALKING
 * TO SaveManager DIRECTLY?
 * MergeManager's job is "figure out what a merge produces" - it shouldn't
 * also need to know HOW that result gets displayed on-screen (that's
 * Module 4's ScoreManager/HUD) or persisted (that's SaveManager). Keeping
 * it decoupled behind a small callback means Module 4 can plug in a real
 * running-score HUD later by implementing this same interface - nothing
 * in MergeManager will need to change.
 */
public class MergeManager {

    /** Implemented by whoever wants to react to a completed merge (score, sound, haptics, ...). */
    public interface MergeListener {
        /**
         * @param resultingLevel the new object's level, or null if this was a
         *                       max-level (INFINITY_FRUIT + INFINITY_FRUIT) merge
         *                       with no further level to produce
         * @param x, y           world/pixel position where the merge happened
         * @param scoreAwarded   points earned from this merge
         * @param coinsAwarded   coins earned from this merge
         */
        void onMerge(ObjectLevel resultingLevel, float x, float y, int scoreAwarded, int coinsAwarded);
    }

    private final PhysicsManager physicsManager;
    private final GameContactListener contactListener;
    private final ParticleManager particleManager;
    private final MergeListener listener;

    // Reused every call instead of allocating a new Vector2 per merge -
    // merges can happen in quick bursts during a chain reaction.
    private final Vector2 midpoint = new Vector2();

    public MergeManager(PhysicsManager physicsManager,
                         GameContactListener contactListener,
                         ParticleManager particleManager,
                         MergeListener listener) {
        this.physicsManager = physicsManager;
        this.contactListener = contactListener;
        this.particleManager = particleManager;
        this.listener = listener;
    }

    /**
     * Call once per frame from GameScreen.render(delta), AFTER
     * physicsManager.update(delta) has finished stepping the world for
     * this frame (world must be unlocked - see PhysicsManager's timestep
     * comment for why nothing may touch bodies mid-step).
     */
    public void update(Array<ObjectEntity> entities) {
        Array<GameContactListener.MergeCandidate> pending = contactListener.getPendingMerges();
        if (pending.size == 0) {
            return;
        }

        for (GameContactListener.MergeCandidate candidate : pending) {
            processMerge(candidate, entities);
        }

        contactListener.clearPendingMerges();
    }

    private void processMerge(GameContactListener.MergeCandidate candidate, Array<ObjectEntity> entities) {
        ObjectEntity a = candidate.a;
        ObjectEntity b = candidate.b;

        Vector2 posA = a.getPixelPosition();
        Vector2 posB = b.getPixelPosition();
        midpoint.set((posA.x + posB.x) / 2f, (posA.y + posB.y) / 2f);

        // Remove both source objects - from our own render/tracking list
        // immediately, and from the physics world via the safe queued-
        // destroy path (see PhysicsManager.queueDestroy's Javadoc - Box2D
        // forbids destroying bodies right now, mid-callback-adjacent code).
        removeEntity(a, entities);
        removeEntity(b, entities);

        ObjectLevel resultLevel = a.getLevel().next();

        if (resultLevel == null) {
            // Two INFINITY_FRUITs merged - there's nowhere further to go,
            // so reward the player generously instead of spawning anything.
            particleManager.spawnMaxLevelBurst(midpoint.x, midpoint.y, a.getLevel().getColor());
            notifyListener(null, GameConstants.MAX_LEVEL_MERGE_BONUS_SCORE, GameConstants.MAX_LEVEL_MERGE_BONUS_COINS);
            return;
        }

        ObjectEntity merged = ObjectEntity.create(physicsManager.getWorld(), midpoint.x, midpoint.y, resultLevel);
        entities.add(merged);

        particleManager.spawnMergeBurst(midpoint.x, midpoint.y, resultLevel.getColor());

        // Bigger fruit = bigger reward - multiplying by (ordinal + 1) means
        // merging into SPROUT (ordinal 1) is worth 2x base, LEAF is 3x, etc.,
        // so late-game merges meaningfully out-score early ones.
        int scoreAwarded = GameConstants.BASE_MERGE_SCORE * (resultLevel.ordinal() + 1);
        notifyListener(resultLevel, scoreAwarded, GameConstants.COINS_PER_MERGE);
    }

    private void removeEntity(ObjectEntity entity, Array<ObjectEntity> entities) {
        entities.removeValue(entity, true); // true = compare by reference (==), not equals()
        physicsManager.queueDestroy(entity.getBody());
    }

    private void notifyListener(ObjectLevel resultingLevel, int score, int coins) {
        if (listener != null) {
            listener.onMerge(resultingLevel, midpoint.x, midpoint.y, score, coins);
        }
    }
}
