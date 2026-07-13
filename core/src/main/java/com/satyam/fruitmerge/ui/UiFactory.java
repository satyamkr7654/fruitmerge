package com.satyam.fruitmerge.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.satyam.fruitmerge.constants.GameConstants;

/**
 * GOAL (Module 4 scope):
 * Every other placeholder in this project so far (ShapeRenderer circles for
 * objects, a default BitmapFont for text) has followed the same rule: don't
 * block gameplay-system work on art that doesn't exist yet. Scene2D's UI
 * widgets (TextButton, Window, ...) all need a Skin to know what to look
 * like - but a Skin is normally loaded from a `.json` + texture atlas that
 * an artist would hand-author. Since no such file has been dropped into
 * this project (that's explicitly Module 6's job - "art integration"), this
 * class instead BUILDS a tiny Skin entirely from code at startup: solid-
 * color Pixmaps turned into Textures turned into Drawables.
 *
 * WHY IS THIS OK / NOT A HACK?
 * Nothing downstream (GameHud, PauseOverlay, GameOverScreen, MainMenuScreen)
 * talks to Pixmaps or Textures directly - they only ever ask the Skin for
 * a named style ("default", "panel", ...), exactly like they would with a
 * real hand-authored skin.json. When real art arrives in Module 6, this
 * ENTIRE file gets deleted and replaced with `new Skin(Gdx.files.internal
 * ("ui/skin.json"))` - nothing in the four classes above needs to change,
 * because they only ever depended on style NAMES, never on how those
 * styles were built.
 */
public final class UiFactory {

    private UiFactory() {}

    /** Builds a fresh Skin. Caller owns disposal (Skin.dispose() also disposes every Texture registered into it). */
    public static Skin createSkin() {
        Skin skin = new Skin();

        BitmapFont font = new BitmapFont();
        font.getData().setScale(1.6f); // default font is tiny at 1x - Module 6's custom font file will replace this entirely
        skin.add("default-font", font, BitmapFont.class);

        BitmapFont titleFont = new BitmapFont();
        titleFont.getData().setScale(2.4f);
        skin.add("title-font", titleFont, BitmapFont.class);

        skin.add("white", solidDrawable(skin, "white-tex", color(GameConstants.UI_COLOR_TEXT_DARK), 4, 4), Drawable.class);
        skin.add("panel", solidDrawable(skin, "panel-tex", color(GameConstants.UI_COLOR_PANEL), 4, 4), Drawable.class);
        skin.add("panel-dim", solidDrawable(skin, "panel-dim-tex", color(GameConstants.UI_COLOR_PANEL_DIM), 4, 4), Drawable.class);
        skin.add("button-up", solidDrawable(skin, "button-up-tex", color(GameConstants.UI_COLOR_BUTTON), 4, 4), Drawable.class);
        skin.add("button-down", solidDrawable(skin, "button-down-tex", color(GameConstants.UI_COLOR_BUTTON_DOWN), 4, 4), Drawable.class);
        skin.add("circle", circleDrawable(skin, "circle-tex", 48), Drawable.class);

        Label.LabelStyle labelStyle = new Label.LabelStyle(font, Color.valueOf("40332A"));
        skin.add("default", labelStyle);

        Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, Color.valueOf("40332A"));
        skin.add("title", titleStyle);

        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.up = skin.getDrawable("button-up");
        buttonStyle.down = skin.getDrawable("button-down");
        buttonStyle.over = skin.getDrawable("button-down");
        buttonStyle.font = font;
        buttonStyle.fontColor = Color.WHITE;
        skin.add("default", buttonStyle);

        return skin;
    }

    /** A tiny tintable circle drawable - used for the "next up" preview icon (level color changes each roll). */
    private static Drawable circleDrawable(Skin skin, String textureKey, int diameter) {
        Pixmap pixmap = new Pixmap(diameter, diameter, Pixmap.Format.RGBA8888);
        pixmap.setColor(1f, 1f, 1f, 1f);
        pixmap.fillCircle(diameter / 2, diameter / 2, diameter / 2 - 1);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        // Registering the raw Texture under its own key (not just wrapped in
        // a Drawable) means Skin.dispose() - which only walks resources it
        // recognizes as Texture.class - actually frees the GPU memory later.
        skin.add(textureKey, texture, Texture.class);
        return new TextureRegionDrawable(new TextureRegion(texture));
    }

    private static Drawable solidDrawable(Skin skin, String textureKey, Color color, int width, int height) {
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        skin.add(textureKey, texture, Texture.class);
        return new TextureRegionDrawable(new TextureRegion(texture));
    }

    private static Color color(float[] rgba) {
        return new Color(rgba[0], rgba[1], rgba[2], rgba[3]);
    }
}
