package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;

/**
 * Labels in the bold weight of the game's typeface ({@link UiFonts}) at any pixel size, for big
 * numbers, card titles and the games. Big texts stay sharp because the font is drawn smaller than
 * it was baked, never bigger.
 *
 * <p>{@code Label.setFontScale} is an absolute scale in libGDX, so code that sizes a label itself
 * must use {@link #scaleFor} instead of a number.
 */
public final class SharpFont {

    private static final String STYLE = "games";
    private static final String FONT_SIZE = "games-size";

    private SharpFont() {
    }

    /** Adds the font to the skin once (the skin disposes it). {@link UiSkin#create()} already does this. */
    public static void install(Skin skin) {
        if (skin.has(STYLE, Label.LabelStyle.class)) {
            return;
        }
        UiFonts.Face face = UiFonts.bold();
        BitmapFont font = face.create(skin, face.bakedSize());
        skin.add(STYLE, font);
        skin.add(STYLE, new Label.LabelStyle(font, Color.WHITE));
        skin.add(FONT_SIZE, face.bakedSize(), Float.class);
    }

    /** The font scale that draws text {@code size} pixels high. */
    public static float scaleFor(Skin skin, float size) {
        install(skin);
        return size / skin.get(FONT_SIZE, Float.class);
    }

    /** A centered label, {@code size} pixels high. */
    public static Label label(Skin skin, String text, float size, Color color) {
        install(skin);
        Label label = new Label(text, skin, STYLE);
        label.setFontScale(scaleFor(skin, size));
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }

    /** A label that shrinks its text so it fits in {@code width}. */
    public static Label fitting(Skin skin, String text, float size, Color color, float width) {
        Label label = label(skin, text, size, color);
        float textWidth = label.getPrefWidth();
        if (textWidth > width) {
            label.setFontScale(label.getFontScaleX() * width / textWidth);
        }
        return label;
    }
}
