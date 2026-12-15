package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.ui.SharpFont;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * Colors, the games font, cards, labels and star rows shared by the games screens. The colors and
 * shapes come from the design tokens ({@link UiTheme}, {@link UiSkin}), so the games look like the
 * rest of the app.
 */
final class GamesLook {

    static final Color NAVY = UiTheme.TEXT;
    static final Color SOFT = UiTheme.TEXT_SOFT;
    static final Color CARD = UiTheme.CARD;
    /** Dims the game behind a question or the result card. */
    static final Color DIM = UiTheme.SCRIM;
    /** Behind the screen titles ("Smart Fish") and the energy over the sea pictures. */
    static final Color HEADER = UiTheme.withAlpha(UiTheme.PRIMARY_DARK, 0.88f);
    static final Color PLAY_BACKGROUND = new Color(0.55f, 0.80f, 0.95f, 1f);
    static final Color TOP_BAR = UiTheme.withAlpha(UiTheme.PRIMARY_DARK, 0.92f);
    static final Color SHADOW = UiTheme.SHADOW;

    /** Text sizes in pixels. */
    static final float TEXT = UiTheme.TEXT_BODY;
    static final float BIG = 32f;
    static final float TITLE = 44f;

    private GamesLook() {
    }

    /** Adds the sharp font to the skin once (see {@link SharpFont}). */
    static void installFont(Skin skin) {
        SharpFont.install(skin);
    }

    /** A white card with rounded corners. */
    static Drawable card(Skin skin) {
        return UiSkin.rounded(skin, CARD, UiTheme.RADIUS_CARD);
    }

    /** A box with rounded corners (the button radius) in any color. */
    static Drawable rounded(Skin skin, Color color) {
        return UiSkin.rounded(skin, color);
    }

    static Drawable fill(Skin skin, Color color) {
        return skin.newDrawable(UiSkin.WHITE, color);
    }

    /** A centered label in the sharp font, {@code size} pixels high. */
    static Label label(Skin skin, String text, float size, Color color) {
        return SharpFont.label(skin, text, size, color);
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

    /**
     * A picture inside the big see-through bubble (D-131): the sea shows through, nothing is
     * white. {@code inset} is the space between the bubble's edge and the picture, as a part of
     * {@code size}.
     */
    static Stack inBubble(GamesPictures pictures, Texture inside, float size, float inset) {
        Stack stack = new Stack();
        Container<Image> picture = new Container<>(picture(inside));
        picture.fill().pad(size * inset);
        stack.add(picture);
        Image bubble = new Image(pictures.bigBubble);
        bubble.setScaling(Scaling.fit);
        stack.add(bubble);
        stack.setSize(size, size);
        return stack;
    }

    /** A name on the turquoise ribbon, in white, made smaller if it is long (D-131). */
    static Stack ribbon(Skin skin, GamesPictures pictures, String text, float width, float textSize) {
        Stack stack = new Stack();
        Image band = new Image(pictures.titleRibbon);
        band.setScaling(Scaling.stretch);
        stack.add(band);
        float height = width * pictures.titleRibbon.getHeight() / pictures.titleRibbon.getWidth();
        Container<Label> name = new Container<>(SharpFont.fitting(skin, text, textSize, Color.WHITE, width * 0.62f));
        // The front of the band is a little above the middle of the picture.
        name.padBottom(height * 0.10f);
        stack.add(name);
        stack.setSize(width, height);
        return stack;
    }

    /** A long see-through bubble behind a row; its round ends keep their shape at any width. */
    static Drawable capsule(GamesPictures pictures, float height) {
        Texture texture = pictures.capsule;
        int end = Math.round(texture.getHeight() * 0.5f);
        NinePatch patch = new NinePatch(texture, end, end, 0, 0);
        float scale = height / texture.getHeight();
        patch.scale(scale, scale);
        return new NinePatchDrawable(patch);
    }

    /** A small see-through dark pill, so white text stays readable on the light sea. */
    static Drawable pill(Skin skin) {
        return UiSkin.rounded(skin, UiTheme.withAlpha(UiTheme.PRIMARY_DARK, 0.55f));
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
