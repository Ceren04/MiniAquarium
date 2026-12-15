package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;

/** The pulsing red "!" that says: something new is waiting here (a part set to put together, D-091). */
final class NewBadge extends Group {

    private static final Color RED = new Color(0.93f, 0.30f, 0.30f, 1f);

    NewBadge(Skin skin, ShapeTextures shapes, float size) {
        setSize(size, size);
        setTouchable(Touchable.disabled);
        Image dot = new Image(shapes.circle((int) size * 2, RED));
        dot.setSize(size, size);
        addActor(dot);
        Label mark = new Label("!", skin, UiSkin.LIGHT);
        mark.setAlignment(Align.center);
        mark.setSize(size, size);
        addActor(mark);
        setOrigin(Align.center);
        if (!UiMotion.reduced()) {
            // Hafifçe büyüyüp küçülerek dikkat çeker.
            addAction(Actions.forever(Actions.sequence(
                    Actions.scaleTo(1.2f, 1.2f, 0.45f, Interpolation.sine),
                    Actions.scaleTo(1f, 1f, 0.45f, Interpolation.sine))));
        }
    }
}
