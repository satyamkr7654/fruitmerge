package com.satyam.fruitmerge.managers;

/**
 * GOAL:
 * Tracks the current high-level state of the application (not to be confused
 * with Screens). A Screen is a "page", but GameState is the underlying
 * status - e.g. GameScreen itself can be in RUNNING or PAUSED state without
 * switching to a different Screen at all.
 *
 * REAL-LIFE ANALOGY:
 * Think of a video call app. The "screen" you see (Call Screen) doesn't
 * change when you mute yourself - but the underlying STATE changes
 * (unmuted -> muted). Same idea here: GameScreen stays the same Screen,
 * but GameState flips between RUNNING / PAUSED / GAME_OVER.
 *
 * This is a simple singleton because exactly one GameStateManager should
 * exist for the whole application lifecycle.
 */
public class GameStateManager {

    public enum State {
        MENU,
        RUNNING,
        PAUSED,
        GAME_OVER
    }

    private static GameStateManager instance;

    private State currentState;

    private GameStateManager() {
        this.currentState = State.MENU;
    }

    public static GameStateManager getInstance() {
        if (instance == null) {
            instance = new GameStateManager();
        }
        return instance;
    }

    public State getCurrentState() {
        return currentState;
    }

    public void setState(State newState) {
        // In later modules we will fire events here (e.g. AudioManager reacting
        // to PAUSED by ducking music volume). For now, a simple assignment.
        this.currentState = newState;
    }

    public boolean isRunning() {
        return currentState == State.RUNNING;
    }

    public boolean isPaused() {
        return currentState == State.PAUSED;
    }

    public boolean isGameOver() {
        return currentState == State.GAME_OVER;
    }
}
