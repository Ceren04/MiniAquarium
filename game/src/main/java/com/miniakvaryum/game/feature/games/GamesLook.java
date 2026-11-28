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
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.ui.UiSkin;

/** Colors, cards, labels and star rows shared by the games screens. */
final class GamesLook {

    static final Color NAVY = new Color(0.10f, 0.22f, 0.42f, 1f);
    static final Color SOFT = new Color(0.30f, 0.40f, 0.55f, 1f);
    static final Color GOLD = new Color(1f, 0.82f, 0.25f, 1f);
    static final Color CARD = new Color(1f, 1f, 1f, 0.90f);
    static final Color CARD_LOCKED = new Color(0.85f, 0.88f, 0.92f, 0.80f);
    static final Color DIM = new Color(0f, 0.05f, 0.15f, 0.55f);
    static final Color PLAY_BACKGROUND = new Color(0.55f, 0.80f, 0.95f, 1f);
    static final Color TOP_BAR = new Color(0.08f, 0.24f, 0.40f, 0.92f);
    static final float TEXT = 1.6f;
    static final float BIG = 2.2f;

    private GamesLook() {
    }

    static Drawable card(Skin skin) {
        return skin.newDrawable(UiSkin.WHITE, CARD);
    }

    static Drawable fill(Skin skin, Color color) {
        return skin.newDrawable(UiSkin.WHITE, color);
    }

    static Label label(Skin skin, String text, float scale, Color color) {
        Label label = new Label(text, skin);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }

    static Label title(Skin skin, String text) {
        return new Label(text, skin, UiSkin.TITLE);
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
