package com.satyam.fruitmerge.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL:
 * Wraps LibGDX's Gdx.app.getPreferences(...) so nothing else in the
 * codebase touches raw Preferences or hardcodes key strings - exactly the
 * same "wrap the platform API" pattern GameAssetManager already uses for
 * assets. Preferences is LibGDX's cross-platform key-value save file: on
 * Desktop it's a small file on disk, on Android it's backed by
 * SharedPreferences - we never need to care which, because LibGDX picks
 * the right implementation for us automatically.
 *
 * WHY A SINGLETON (same reasoning as GameStateManager)?
 * There should be exactly one save file for the whole app, so exactly one
 * manager should own reading/writing it - having two independent instances
 * risk one overwriting the other's unsaved changes.
 *
 * WHY CALL flush() EXPLICITLY INSTEAD OF AFTER EVERY SINGLE put()?
 * Preferences.putX() only stages a change in memory; flush() is what
 * actually writes it to disk, and disk writes are relatively slow. If we
 * flushed after every tiny change (e.g. every single coin earned), a
 * busy merge streak could hitch the game. Instead, each public "setter"
 * method here stages its value(s) and then flushes once at the end of
 * that call - a small, deliberate compromise between "always saved" and
 * "never blocks the frame for long".
 */
public class SaveManager {

    private static SaveManager instance;

    private final Preferences prefs;

    private SaveManager() {
        prefs = Gdx.app.getPreferences(GameConstants.PREFS_NAME);
    }

    public static SaveManager getInstance() {
        if (instance == null) {
            instance = new SaveManager();
        }
        return instance;
    }

    // ---------------- High Score ----------------

    public int getHighScore() {
        return prefs.getInteger(GameConstants.KEY_HIGH_SCORE, 0);
    }

    /**
     * Only overwrites the stored high score if the new score actually beats
     * it - callers don't need to check this themselves before calling.
     * Returns true if a new high score was set (handy for MergeManager's
     * caller to show a "NEW HIGH SCORE!" banner in a later module).
     */
    public boolean reportScore(int score) {
        if (score > getHighScore()) {
            prefs.putInteger(GameConstants.KEY_HIGH_SCORE, score);
            prefs.flush();
            return true;
        }
        return false;
    }

    // ---------------- Coins ----------------

    public int getCoins() {
        return prefs.getInteger(GameConstants.KEY_COINS, 0);
    }

    public void addCoins(int amount) {
        if (amount <= 0) {
            return; // negative/zero amounts would be a caller bug - silently ignore rather than corrupt the total
        }
        prefs.putInteger(GameConstants.KEY_COINS, getCoins() + amount);
        prefs.flush();
    }

    /**
     * Returns true and deducts if the player could afford it, false (and
     * does nothing) otherwise - a future shop (Module 7) will call this
     * before unlocking a power-up.
     */
    public boolean spendCoins(int amount) {
        int current = getCoins();
        if (amount <= 0 || current < amount) {
            return false;
        }
        prefs.putInteger(GameConstants.KEY_COINS, current - amount);
        prefs.flush();
        return true;
    }

    // ---------------- Settings toggles ----------------

    public boolean isSoundEnabled() {
        return prefs.getBoolean(GameConstants.KEY_SOUND_ENABLED, true); // sound ON by default
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.putBoolean(GameConstants.KEY_SOUND_ENABLED, enabled);
        prefs.flush();
    }

    public boolean isMusicEnabled() {
        return prefs.getBoolean(GameConstants.KEY_MUSIC_ENABLED, true); // music ON by default
    }

    public void setMusicEnabled(boolean enabled) {
        prefs.putBoolean(GameConstants.KEY_MUSIC_ENABLED, enabled);
        prefs.flush();
    }
}
