package com.satyam.fruitmerge.managers;

import com.satyam.fruitmerge.save.SaveManager;

/**
 * GOAL (Module 4 scope):
 * Module 3's GameScreen had three raw ints (score, coins, highScore) sitting
 * directly on the Screen class, updated inline inside onMerge(). That was a
 * deliberate placeholder - this class is the "real ScoreManager" the
 * Module 3 README explicitly promised.
 *
 * WHY PULL THIS OUT OF GameScreen INSTEAD OF LEAVING IT INLINE?
 * Two reasons:
 *  1. GameHud (Module 4) needs to read the current score/coins/high-score
 *     every frame to keep its labels in sync. Reading three private ints
 *     off GameScreen would mean either making them public (bad
 *     encapsulation) or writing three getters on a class that's already
 *     doing a lot (rendering, input, physics wiring). A dedicated manager
 *     is the natural home.
 *  2. GameOverScreen (Module 4) needs the FINAL score/coins/high-score
 *     snapshot to display, even after GameScreen itself has been disposed.
 *     Reading them out of ScoreManager right before switching screens is
 *     cleaner than reaching into a Screen that's about to die.
 *
 * SaveManager (Module 3) is still the only class that ever touches
 * Preferences/disk - ScoreManager just decides WHEN to ask SaveManager to
 * persist something, and keeps the in-memory "this play session" numbers.
 */
public class ScoreManager {

    private final SaveManager saveManager;

    private int score;
    private int coins;
    private int highScore;

    // True for the rest of THIS session once the player's live score beats
    // whatever high score was on disk when the session started - GameHud
    // and GameOverScreen both use this to show a "NEW HIGH SCORE!" badge.
    private boolean newHighScoreThisSession;

    public ScoreManager(SaveManager saveManager) {
        this.saveManager = saveManager;
        reset();
    }

    /** Call once, from GameScreen.show() - starts a fresh session at 0, loading whatever was persisted before. */
    public void reset() {
        this.score = 0;
        this.coins = saveManager.getCoins();
        this.highScore = saveManager.getHighScore();
        this.newHighScoreThisSession = false;
    }

    /**
     * Call from MergeManager.MergeListener#onMerge. Updates the live
     * session totals, persists the coin total immediately (small, cheap
     * writes - see SaveManager's flush() reasoning), and promotes
     * highScore/newHighScoreThisSession if this merge just broke the
     * previous record.
     */
    public void registerMerge(int scoreAwarded, int coinsAwarded) {
        score += scoreAwarded;
        coins += coinsAwarded;

        if (coinsAwarded > 0) {
            saveManager.addCoins(coinsAwarded);
        }

        if (saveManager.reportScore(score)) {
            highScore = score;
            newHighScoreThisSession = true;
        }
    }

    /**
     * Call when the run ends (danger-line timeout) so the final score is
     * guaranteed to be on disk even if this exact score never triggered
     * registerMerge's reportScore check (e.g. it already matched, not
     * exceeded, the stored high score).
     */
    public void finalizeSession() {
        saveManager.reportScore(score);
    }

    public int getScore() {
        return score;
    }

    public int getCoins() {
        return coins;
    }

    public int getHighScore() {
        return highScore;
    }

    public boolean isNewHighScoreThisSession() {
        return newHighScoreThisSession;
    }
}
