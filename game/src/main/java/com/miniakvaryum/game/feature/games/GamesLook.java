package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.ui.UiSkin;

/** Colors, the games font, cards, labels and star rows shared by the games screens. */
final class GamesLook {

    static final Color NAVY = new Color(0.10f, 0.22f, 0.42f, 1f);
    static final Color SOFT = new Color(0.30f, 0.40f, 0.55f, 1f);
    static final Color CARD = new Color(1f, 1f, 1f, 1f);
    static final Color DIM = new Color(0f, 0.05f, 0.15f, 0.55f);
    static final Color PLAY_BACKGROUND = new Color(0.55f, 0.80f, 0.95f, 1f);
    static final Color TOP_BAR = new Color(0.08f, 0.24f, 0.40f, 0.92f);
    static final Color SHADOW = new Color(0f, 0.08f, 0.2f, 0.45f);

    /** Text sizes in pixels. */
    static final float TEXT = 24f;
    static final float BIG = 32f;
    static final float TITLE = 44f;

    /** Label style with the crisp games font (Poppins Bold, baked at 64 px). */
    private static final String STYLE = "games";
    private static final String ROUNDED = "games-rounded";
    private static final String ROUNDED_FILE = "games/common/rounded.png";
    /** Size of a corner in {@code rounded.png}. */
    private static final int CORNER = 22;
    private static final String FONT_FILE = "games/common/poppins-bold.fnt";
    private static final String FONT_SIZE = "games-size";
    private static final float BAKED_SIZE = 64f;
    /** Size of the libGDX font that is used when the games font file is missing. */
    private static final float FALLBACK_SIZE = 15f;

    private GamesLook() {
    }

    /**
     * Adds the games font to the skin once (the skin disposes it). Big texts stay sharp because
     * the font is drawn smaller than it was made, never bigger.
     */
    static void installFont(Skin skin) {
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

    /** A white card with rounded corners. */
    static Drawable card(Skin skin) {
        return rounded(skin, CARD);
    }

    /**
     * A box with rounded corners in any color (a nine-patch of {@code rounded.png}, so the
     * corners keep their size however big the box is).
     */
    static Drawable rounded(Skin skin, Color color) {
        if (!skin.has(ROUNDED, NinePatch.class)) {
            FileHandle file = Gdx.files.internal(ROUNDED_FILE);
            if (!file.exists()) {
                return skin.newDrawable(UiSkin.WHITE, color);
            }
            Texture texture = new Texture(file);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            skin.add(ROUNDED + "-page", texture);
            skin.add(ROUNDED, new NinePatch(texture, CORNER, CORNER, CORNER, CORNER), NinePatch.class);
        }
        return new NinePatchDrawable(skin.get(ROUNDED, NinePatch.class)).tint(color);
    }

    static Drawable fill(Skin skin, Color color) {
        return skin.newDrawable(UiSkin.WHITE, color);
    }

    /** A centered label in the games font, {@code size} pixels high. */
    static Label label(Skin skin, String text, float size, Color color) {
        Label label = new Label(text, skin, STYLE);
        label.setFontScale(size / skin.get(FONT_SIZE, Float.class));
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }

    static Image picture(Texture texture) {
        Image image = new Image(texture);
        image.setScaling(Scaling.fit);
        return image;
    }

    /** Three stars, the first {@code filled} of them gold. */
    static Table stars(GamesPictures pictures, int filled, float size) {
        Table row = new Table();
        for (int i = 0; i < 3; i++) {
            row.add(picture(i < filled ? pictures.starFull : pictures.starEmpty)).size(size).pad(2);
        }
        return row;
    }

    /** Makes any actor react to a tap. */
    static <T extends Actor> T onTap(T actor, Runnable action) {
        actor.setTouchable(Touchable.enabled);
        actor.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                action.run();
            }
        });
        return actor;
    }
}
