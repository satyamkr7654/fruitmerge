package com.satyam.fruitmerge;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.satyam.fruitmerge.audio.AudioManager;
import com.satyam.fruitmerge.managers.GameAssetManager;
import com.satyam.fruitmerge.screens.MainMenuScreen;

/**
 * GOAL:
 * This is the ONE class every platform launcher (Desktop, Android) points
 * to. It extends com.badlogic.gdx.Game, which internally already implements
 * ApplicationListener and just delegates create()/render()/dispose() calls
 * to whichever Screen is currently active via setScreen().
 *
 * REAL-LIFE ANALOGY (recap):
 * This class is the TV remote. It doesn't know how to "be" a channel
 * (Screen), it just knows how to switch between them.
 *
 * A single shared SpriteBatch lives here because creating a SpriteBatch
 * is expensive (it allocates GPU buffers) - so every Screen borrows this
 * ONE instance instead of creating its own (Best Practice - avoids GC
 * churn and redundant GPU allocations).
 */
public class FruitMergeGame extends Game {

    private SpriteBatch batch;

    @Override
    public void create() {
        batch = new SpriteBatch();

        // Module 5: queue every SFX/music clip AudioManager needs, then
        // block until they're all in memory. A handful of short WAV files
        // load fast enough that a real progress-bar loading screen isn't
        // worth building yet (see GameAssetManager.finishLoadingBlocking's
        // Javadoc) - that becomes worth it once Module 6 adds real sprite
        // art/atlases.
        AudioManager.getInstance().queueAssets();
        GameAssetManager.getInstance().finishLoadingBlocking();

        setScreen(new MainMenuScreen(this));
    }

    public SpriteBatch getBatch() {
        return batch;
    }

    @Override
    public void render() {
        // Game.render() already calls screen.render(delta) for us.
        super.render();
    }

    @Override
    public void dispose() {
        // Dispose the currently active screen first, then shared resources.
        if (getScreen() != null) {
            getScreen().dispose();
        }
        batch.dispose();
        GameAssetManager.getInstance().dispose();
    }
}
