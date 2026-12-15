package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * The red "Cancel" next to a waiting task (D-120): a dark red base with a lighter red face on top
 * of it, like a pressable button. Pressed, the face sinks onto the base.
 */
final class CancelButton extends Group {

    private static final Color BASE = Color.valueOf("A3261C");
    private static final Color FACE = Color.valueOf("E5503E");
    private static final Color FACE_OVER = Color.valueOf("EE6A58");
    private static final float DEPTH = 6f;
    private static final int RADIUS = 16;

    private final Image face;
    private final Label text;

    CancelButton(Skin skin, String label, float width, float height, Runnable action) {
        setSize(width, height);
        Image base = new Image(UiSkin.rounded(skin, BASE, RADIUS));
        base.setSize(width, height - DEPTH);
        addActor(base);
        Drawable normal = UiSkin.rounded(skin, FACE, RADIUS);
        Drawable over = UiSkin.rounded(skin, FACE_OVER, RADIUS);
        face = new Image(normal);
        addActor(face);
        text = new Label(label, skin, UiSkin.LIGHT);
        text.setAlignment(Align.center);
        addActor(text);
        raise(true);
        setTouchable(Touchable.enabled);
        base.setTouchable(Touchable.disabled);
        face.setTouchable(Touchable.disabled);
        text.setTouchable(Touchable.disabled);
        addListener(new ClickListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                raise(false);   // basınca üst kat alt kata iner
                return super.touchDown(event, x, y, pointer, button);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                super.touchUp(event, x, y, pointer, button);
                raise(true);
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                face.setDrawable(over);   // fare üstündeyken biraz daha açık
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                face.setDrawable(normal);
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                action.run();
            }
        });
    }

    /** Up: the face stands on the base; down: it lies on it. */
    private void raise(boolean up) {
        float lift = up ? DEPTH : 0f;
        face.setBounds(0f, lift, getWidth(), getHeight() - DEPTH);
        text.setBounds(0f, lift, getWidth(), getHeight() - DEPTH);
    }
}
