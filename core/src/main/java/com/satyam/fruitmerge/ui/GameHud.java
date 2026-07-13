package com.satyam.fruitmerge.ui;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.entities.ObjectLevel;
import com.satyam.fruitmerge.managers.ScoreManager;

/**
 * GOAL (Module 4 scope):
 * This is the "real HUD" every Module 1-3 comment has been pointing to
 * ("still drawn with the placeholder font - a real HUD is Module 4's job").
 * It owns its own Stage (Scene2D's UI scene graph) layered on top of
 * GameScreen's ShapeRenderer/SpriteBatch world rendering, and is
 * responsible for three things:
 *   1. A persistent top bar: Score / Best / Coins labels + a live
 *      "next up" preview icon (color-matched to SpawnManager's upcoming
 *      ObjectLevel) + a Pause button.
 *   2. A Pause overlay: a dimmed backdrop + a small panel with
 *      Resume / Restart / Main Menu buttons, shown only while paused.
 *   3. Exposing which world-space Y band counts as "HUD territory" so
 *      GameScreen can avoid treating a tap on the Pause button as also
 *      being a drop (see GameScreen.isTouchOverHud()).
 *
 * WHY ONE STAGE FOR BOTH THE BAR AND THE OVERLAY (NOT TWO)?
 * They never need independent input processors and sharing one Stage
 * means z-ordering (overlay drawn ON TOP of the bar) falls out for free
 * from actor-add order, instead of needing two stage.draw() calls and
 * two act() calls kept carefully in sync.
 */
public class GameHud {

    /** Callbacks GameScreen implements so GameHud never needs to know Screen-switching details itself. */
    public interface HudListener {
        void onPauseRequested();
        void onResumeRequested();
        void onRestartRequested();
        void onMainMenuRequested();
    }

    private final Skin skin;
    private final Stage stage;
    private final ScoreManager scoreManager;

    private final Label scoreValueLabel;
    private final Label bestValueLabel;
    private final Label coinsValueLabel;
    private final Image nextUpIcon;

    private final Group pauseOverlay;

    public GameHud(ScoreManager scoreManager, HudListener listener) {
        this.scoreManager = scoreManager;
        this.skin = UiFactory.createSkin();

        Viewport viewport = new FitViewport(GameConstants.VIEWPORT_WIDTH, GameConstants.VIEWPORT_HEIGHT, new OrthographicCamera());
        this.stage = new Stage(viewport);

        // ---------------- Top bar ----------------
        Table bar = new Table();
        bar.setBackground(skin.getDrawable("panel"));
        bar.setSize(GameConstants.VIEWPORT_WIDTH, GameConstants.HUD_BAR_HEIGHT);
        bar.setPosition(0, GameConstants.VIEWPORT_HEIGHT - GameConstants.HUD_BAR_HEIGHT);
        bar.pad(GameConstants.HUD_PADDING);

        Label scoreLabel = new Label("SCORE", skin);
        scoreValueLabel = new Label("0", skin);
        Label bestLabel = new Label("BEST", skin);
        bestValueLabel = new Label("0", skin);
        Label coinsLabel = new Label("COINS", skin);
        coinsValueLabel = new Label("0", skin);

        nextUpIcon = new Image(skin.getDrawable("circle"));
        nextUpIcon.setSize(48, 48);

        TextButton pauseButton = new TextButton("II", skin);
        pauseButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                listener.onPauseRequested();
            }
        });

        Table scoreBlock = new Table();
        scoreBlock.add(scoreLabel).left().row();
        scoreBlock.add(scoreValueLabel).left();

        Table bestBlock = new Table();
        bestBlock.add(bestLabel).left().row();
        bestBlock.add(bestValueLabel).left();

        Table coinsBlock = new Table();
        coinsBlock.add(coinsLabel).left().row();
        coinsBlock.add(coinsValueLabel).left();

        Table nextBlock = new Table();
        nextBlock.add(new Label("NEXT", skin)).left().row();
        nextBlock.add(nextUpIcon).size(40, 40).left();

        bar.add(scoreBlock).expandX().left();
        bar.add(bestBlock).expandX().left();
        bar.add(coinsBlock).expandX().left();
        bar.add(nextBlock).expandX().left();
        bar.add(pauseButton).size(90, 90).right();

        stage.addActor(bar);

        // ---------------- Pause overlay ----------------
        pauseOverlay = buildPauseOverlay(listener);
        pauseOverlay.setVisible(false);
        stage.addActor(pauseOverlay);
    }

    /**
     * Builds the Pause overlay: a full-stage dim backdrop (so the frozen
     * game underneath still reads as "still there, just paused") plus a
     * small centered panel with Resume/Restart/Main Menu. Deliberately a
     * plain Group+Table combo rather than Scene2D's Window widget - Window
     * pulls in a title bar and drag-handling we don't want here, and this
     * project already has its own consistent panel look via UiFactory's
     * "panel" drawable, so nothing is lost by not using it.
     */
    private Group buildPauseOverlay(HudListener listener) {
        Group group = new Group();

        Image backdrop = new Image(skin.getDrawable("panel-dim"));
        backdrop.setSize(GameConstants.VIEWPORT_WIDTH, GameConstants.VIEWPORT_HEIGHT);
        backdrop.setPosition(0, 0);
        group.addActor(backdrop);

        Table panel = new Table();
        panel.setBackground(skin.getDrawable("panel"));
        panel.pad(40);

        Label titleLabel = new Label("PAUSED", skin, "title");
        panel.add(titleLabel).padBottom(30).row();

        TextButton resumeButton = new TextButton("Resume", skin);
        resumeButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                listener.onResumeRequested();
            }
        });
        panel.add(resumeButton).width(GameConstants.PANEL_BUTTON_WIDTH).height(GameConstants.PANEL_BUTTON_HEIGHT).padBottom(20).row();

        TextButton restartButton = new TextButton("Restart", skin);
        restartButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                listener.onRestartRequested();
            }
        });
        panel.add(restartButton).width(GameConstants.PANEL_BUTTON_WIDTH).height(GameConstants.PANEL_BUTTON_HEIGHT).padBottom(20).row();

        TextButton menuButton = new TextButton("Main Menu", skin);
        menuButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                listener.onMainMenuRequested();
            }
        });
        panel.add(menuButton).width(GameConstants.PANEL_BUTTON_WIDTH).height(GameConstants.PANEL_BUTTON_HEIGHT);

        panel.pack();
        panel.setPosition(
                (GameConstants.VIEWPORT_WIDTH - panel.getWidth()) / 2f,
                (GameConstants.VIEWPORT_HEIGHT - panel.getHeight()) / 2f
        );
        group.addActor(panel);

        return group;
    }

    /** Call once per frame from GameScreen, AFTER updating the score/coins totals for this frame. */
    public void update(float delta, ObjectLevel upcomingLevel) {
        scoreValueLabel.setText(String.valueOf(scoreManager.getScore()));
        bestValueLabel.setText(String.valueOf(scoreManager.getHighScore()));
        coinsValueLabel.setText(String.valueOf(scoreManager.getCoins()));
        nextUpIcon.setColor(upcomingLevel.getColor());
        stage.act(delta);
    }

    public void render() {
        stage.draw();
    }

    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    public void setPaused(boolean paused) {
        pauseOverlay.setVisible(paused);
    }

    public Stage getStage() {
        return stage;
    }

    /**
     * World-space Y coordinate above which a touch is considered "HUD
     * territory" (the top bar), not a container drop. See GameScreen's
     * isTouchOverHud() - this stays a plain float getter (not a full hit
     * test) because the top bar always spans the FULL width of the
     * screen, so an X check would never actually exclude anything extra.
     */
    public float getHudZoneMinY() {
        return GameConstants.VIEWPORT_HEIGHT - GameConstants.HUD_BAR_HEIGHT;
    }

    public void dispose() {
        stage.dispose();
        skin.dispose();
    }
}
