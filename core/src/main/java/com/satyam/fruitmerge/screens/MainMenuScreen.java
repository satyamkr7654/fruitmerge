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
import com.satyam.fruitmerge.save.SaveManager;
import com.satyam.fruitmerge.ui.UiFactory;

/**
 * GOAL (Module 4 scope):
 * Modules 1-3 kept this screen deliberately bare (a placeholder BitmapFont
 * line + "tap anywhere to start") specifically so Screen-switching could be
 * proven early without blocking on a real UI system. Now that Scene2D is
 * wired in (GameHud, GameOverScreen), this screen gets the "full UI" the
 * Module 3 README promised: a title, a real Play button, the persisted
 * best score (SaveManager has always tracked this - nothing displayed it
 * until now), and Sound/Music toggle buttons.
 *
 * WHY DO SOUND/MUSIC TOGGLES BELONG HERE ALREADY, IF AUDIO IS MODULE 5?
 * SaveManager.isSoundEnabled()/setSoundEnabled() (and the Music equivalents)
 * have existed since Module 3 specifically so a later module could read/
 * write them without touching SaveManager again. Wiring the ON/OFF buttons
 * back in Module 4 meant Module 5 only had to ask "is sound enabled?"
 * before playing a clip - see below, it never needed to build the
 * settings UI itself.
 *
 * GOAL (Module 5 addition): starts the looping menu music in show(), and
 * every button here (Play, Sound toggle, Music toggle) now plays a click
 * SFX through AudioManager - Music toggle also calls refreshMusicVolume()
 * so muting takes effect on the track already playing, instantly.
 */
public class MainMenuScreen implements Screen {

    private final FruitMergeGame game;
    private final Viewport viewport;
    private final OrthographicCamera camera;
    private final Stage stage;
    private final Skin skin;
    private final SaveManager saveManager;
    private final AudioManager audioManager;

    private TextButton soundButton;
    private TextButton musicButton;

    public MainMenuScreen(FruitMergeGame game) {
        this.game = game;
        this.camera = new OrthographicCamera();
        this.viewport = new FitViewport(
                GameConstants.VIEWPORT_WIDTH,
                GameConstants.VIEWPORT_HEIGHT,
                camera
        );
        this.skin = UiFactory.createSkin();
        this.stage = new Stage(viewport);
        this.saveManager = SaveManager.getInstance();
        this.audioManager = AudioManager.getInstance();

        buildUi();
    }

    private void buildUi() {
        Table root = new Table();
        root.setFillParent(true);

        Label title = new Label("FRUIT MERGE", skin, "title");
        root.add(title).padBottom(10).row();

        Label subtitle = new Label("Seed to Cosmic Life-form", skin);
        root.add(subtitle).padBottom(30).row();

        Label bestLabel = new Label("Best Score: " + saveManager.getHighScore(), skin);
        root.add(bestLabel).padBottom(50).row();

        TextButton playButton = new TextButton("Play", skin);
        playButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                audioManager.playButtonClick();
                game.setScreen(new GameScreen(game));
                dispose();
            }
        });
        root.add(playButton).width(GameConstants.PANEL_BUTTON_WIDTH).height(GameConstants.PANEL_BUTTON_HEIGHT).padBottom(30).row();

        Table togglesRow = new Table();

        soundButton = new TextButton(soundLabel(), skin);
        soundButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                saveManager.setSoundEnabled(!saveManager.isSoundEnabled());
                soundButton.setText(soundLabel());
                audioManager.playButtonClick(); // plays (or stays silent) per the NEW toggle state
            }
        });
        togglesRow.add(soundButton).width(220).height(70).padRight(20);

        musicButton = new TextButton(musicLabel(), skin);
        musicButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                saveManager.setMusicEnabled(!saveManager.isMusicEnabled());
                musicButton.setText(musicLabel());
                audioManager.playButtonClick();
                audioManager.refreshMusicVolume(); // mutes/resumes the already-playing menu track instantly
            }
        });
        togglesRow.add(musicButton).width(220).height(70);

        root.add(togglesRow);

        stage.addActor(root);
    }

    private String soundLabel() {
        return "Sound: " + (saveManager.isSoundEnabled() ? "ON" : "OFF");
    }

    private String musicLabel() {
        return "Music: " + (saveManager.isMusicEnabled() ? "ON" : "OFF");
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        audioManager.playMusic(GameConstants.AUDIO_MUSIC_MENU);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.98f, 0.94f, 0.86f, 1); // warm cream background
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
