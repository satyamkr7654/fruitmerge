package com.satyam.fruitmerge.managers;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.audio.Music;

/**
 * GOAL:
 * Wraps LibGDX's own com.badlogic.gdx.assets.AssetManager so the rest of
 * our codebase never talks to raw file paths directly. This is named
 * "GameAssetManager" (not "AssetManager") to avoid clashing with the
 * LibGDX class of the same name - a common beginner naming mistake.
 *
 * WHY WRAP INSTEAD OF USING GDX's AssetManager DIRECTLY?
 * - Central place to register every asset the game needs (so nothing is
 *   forgotten and typos in file paths are caught in one place).
 * - Later, we can add a loading-screen progress bar by just polling
 *   this class's update() method.
 *
 * NOTE: Actual texture/sound file paths get queued once we bring in real
 * art (Module 6) and audio (Module 5) files. For now, this class only
 * sets up the loading INFRASTRUCTURE - Module 3 keeps using flat
 * ShapeRenderer circles and console-logged particle effects, no real
 * assets yet.
 */
public class GameAssetManager {

    private static GameAssetManager instance;
    private final AssetManager assetManager;

    private GameAssetManager() {
        assetManager = new AssetManager();
    }

    public static GameAssetManager getInstance() {
        if (instance == null) {
            instance = new GameAssetManager();
        }
        return instance;
    }

    /** Call once per frame from the loading screen until isFinished() is true. */
    public boolean update() {
        return assetManager.update();
    }

    /**
     * Blocks until every queued asset has finished loading (Module 5:
     * AudioManager calls this once at startup for its handful of small
     * WAV clips). Fine for a small, fixed set of audio files loaded once
     * up front - a real loading-screen progress bar (polling update()
     * every frame instead) only becomes worth building once Module 6
     * adds sizeable sprite/atlas assets.
     */
    public void finishLoadingBlocking() {
        assetManager.finishLoading();
    }

    public float getProgress() {
        return assetManager.getProgress();
    }

    public void queueAsset(String path, Class<?> type) {
        assetManager.load(path, type);
    }

    public Texture getTexture(String path) {
        return assetManager.get(path, Texture.class);
    }

    public Sound getSound(String path) {
        return assetManager.get(path, Sound.class);
    }

    public Music getMusic(String path) {
        return assetManager.get(path, Music.class);
    }

    public void dispose() {
        assetManager.dispose();
    }
}
