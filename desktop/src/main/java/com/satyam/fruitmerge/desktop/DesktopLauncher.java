package com.satyam.fruitmerge.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.satyam.fruitmerge.FruitMergeGame;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL:
 * The ONLY class in the whole 'desktop' module. Its single job is to
 * configure a window and hand control over to FruitMergeGame (the core
 * module's Game class). No game logic should EVER live here - that's
 * what makes the core module portable to Android later.
 */
public class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Fruit Merge");
        // Keep window aspect ratio close to our virtual portrait resolution,
        // scaled down so it fits comfortably on a dev monitor.
        config.setWindowedMode(450, 800);
        config.useVsync(true);
        config.setForegroundFPS(60);
        config.setResizable(true);

        new Lwjgl3Application(new FruitMergeGame(), config);
    }
}
