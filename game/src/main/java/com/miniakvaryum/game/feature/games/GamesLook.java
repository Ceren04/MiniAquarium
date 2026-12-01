package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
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
