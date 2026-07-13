package com.satyam.fruitmerge.gwt;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.gwt.GwtApplication;
import com.badlogic.gdx.backends.gwt.GwtApplicationConfiguration;
import com.satyam.fruitmerge.FruitMergeGame;

/**
 * GOAL:
 * The GWT/browser equivalent of desktop's DesktopLauncher - same job
 * (configure a canvas, hand control to FruitMergeGame), just compiled to
 * JavaScript by the GWT cross-compiler instead of run on the JVM. No game
 * logic lives here, same rule as DesktopLauncher.
 */
public class HtmlLauncher extends GwtApplication {

    @Override
    public GwtApplicationConfiguration getConfig() {
        // Fixed canvas size matching our virtual portrait resolution's
        // aspect ratio - the CSS in index.html scales the canvas element
        // to fit the browser window on top of this.
        GwtApplicationConfiguration cfg = new GwtApplicationConfiguration(450, 800);
        cfg.padVertical = 0;
        cfg.padHorizontal = 0;
        return cfg;
    }

    @Override
    public ApplicationListener createApplicationListener() {
        return new FruitMergeGame();
    }
}
