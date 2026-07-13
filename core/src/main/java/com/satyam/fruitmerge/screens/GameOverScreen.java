package com.satyam.fruitmerge.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.satyam.fruitmerge.FruitMergeGame;
import com.satyam.fruitmerge.audio.AudioManager;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.managers.GameStateManager;
import com.satyam.fruitmerge.ui.UiFactory;

/**
 * GOAL (Module 4 scope):
 * The other half of the "Pause/GameOver screens" line item from Module 3's
 * README. Unlike Pause (which freezes GameScreen in place - the player is
 * coming right back to the SAME container of objects), Game Over ends the
 * run entirely, so it earns its own full Screen, exactly like MainMenuScreen
 * and GameScreen do - not just an overlay on top of a screen that no longer
 * makes sense to keep alive.
 *
 * WHO DECIDES A RUN IS OVER, AND WHY ISN'T THAT LOGIC IN HERE?
 * GameScreen owns that decision (it already tracks every live entity and
 * PhysicsManager.isAboveDangerLine() - Module 2 added that helper
 * specifically so a future module could use it for this). By the time
 * GameOverScreen is constructed, the decision has already been made -
 * this class's only job is to DISPLAY the outcome (final score, whether
 * it's a new high score) and offer "Restart" / "Main Menu".
 *
 * GOAL (Module 5 addition): GameScreen already played the "game over"
 * SFX and stopped the run's music the instant it decided to end (see
 * GameScreen.triggerGameOver()) - this screen only needs its own Restart/
 * Main Menu buttons to play a click SFX, same as every other button in
 * the game.
 */
public class GameOverScreen implements Screen {

    private final FruitMergeGame game;
    private final Viewport viewport;
    private final OrthographicCamera camera;
    private final Stage stage;
    private final Skin skin;
    private final AudioManager audioManager;

    private final int finalScore;
    private final int highScore;
    private final int coins;
    private final boolean isNewHighScore;

    public GameOverScreen(FruitMergeGame game, int finalScore, int highScore, int coins, boolean isNewHighScore) {
        this.game = game;
        this.finalScore = finalScore;
        this.highScore = highScore;
        this.coins = coins;
        this.isNewHighScore = isNewHighScore;

        this.camera = new OrthographicCamera();
        this.viewport = new FitViewport(GameConstants.VIEWPORT_WIDTH, GameConstants.VIEWPORT_HEIGHT, camera);
        this.skin = UiFactory.createSkin();
        this.stage = new Stage(viewport);
        this.audioManager = AudioManager.getInstance();

        buildUi();
    }

    private void buildUi() {
        Table root = new Table();
        root.setFillParent(true);

        Label title = new Label("GAME OVER", skin, "title");
        root.add(title).padBottom(20).row();

        if (isNewHighScore) {
            Label banner = new Label("NEW HIGH SCORE!", skin);
            root.add(banner).padBottom(20).row();
        }

        root.add(new Label("Score: " + finalScore, skin)).padBottom(8).row();
        root.add(new Label("Best: " + highScore, skin)).padBottom(8).row();
        root.add(new Label("Coins: " + coins, skin)).padBottom(40).row();

        TextButton restartButton = new TextButton("Restart", skin);
        restartButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                audioManager.playButtonClick();
                game.setScreen(new GameScreen(game));
                dispose();
            }
        });
        root.add(restartButton).width(GameConstants.PANEL_BUTTON_WIDTH).height(GameConstants.PANEL_BUTTON_HEIGHT).padBottom(20).row();

        TextButton menuButton = new TextButton("Main Menu", skin);
        menuButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                audioManager.playButtonClick();
                game.setScreen(new MainMenuScreen(game));
                dispose();
            }
        });
        root.add(menuButton).width(GameConstants.PANEL_BUTTON_WIDTH).height(GameConstants.PANEL_BUTTON_HEIGHT);

        stage.addActor(root);
    }

    @Override
    public void show() {
        GameStateManager.getInstance().setState(GameStateManager.State.GAME_OVER);
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.98f, 0.94f, 0.86f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        camera.update();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        stage.dispose();
        skin.dispose();
    }
}
