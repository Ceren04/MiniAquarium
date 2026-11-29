package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;

/**
 * The sharp font of the games and the trophy road: Poppins Bold baked at 64 px
 * ({@code assets/games/common/poppins-bold.fnt}). Big texts stay sharp because the font is drawn
 * smaller than it was made, never bigger. Without the file the skin's font is used.
 */
public final class SharpFont {

    private static final String STYLE = "games";
    private static final String FONT_FILE = "games/common/poppins-bold.fnt";
    private static final String FONT_SIZE = "games-size";
    private static final float BAKED_SIZE = 64f;
    private static final float FALLBACK_SIZE = 15f;

    private SharpFont() {
    }

    /** Adds the font to the skin once (the skin disposes it). */
    public static void install(Skin skin) {
        if (skin.has(STYLE, Label.LabelStyle.class)) {
            return;
        }
        FileHandle file = Gdx.files.internal(FONT_FILE);
        if (file.exists()) {
            Texture page = new Texture(file.sibling(file.nameWithoutExtension() + ".png"), true);
            page.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            BitmapFont font = new BitmapFont(file, new TextureRegion(page), false);
            font.setUseIntegerPositions(false);
            skin.add(STYLE, font);
            skin.add(STYLE + "-page", page);
            skin.add(STYLE, new Label.LabelStyle(font, Color.WHITE));
            skin.add(FONT_SIZE, BAKED_SIZE, Float.class);
        } else {
            skin.add(STYLE, new Label.LabelStyle(skin.getFont("default"), Color.WHITE));
            skin.add(FONT_SIZE, FALLBACK_SIZE, Float.class);
        }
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
        label.setFontScale(size / skin.get(FONT_SIZE, Float.class));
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
