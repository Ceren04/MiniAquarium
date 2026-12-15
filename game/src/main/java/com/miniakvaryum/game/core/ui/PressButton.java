package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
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

/**
 * A button you can see is pressable: a darker base with a lighter face standing on it. Pressed,
 * the face sinks onto the base; under the mouse it gets a little lighter. Used by the child's
 * "Cancel" (D-120), the parent area and the round keys of the PIN gate (D-122).
 */
public final class PressButton extends Group {

    /** How high the face stands on the base. */
    public static final float DEPTH = 6f;
    private static final float OVER_LIGHTEN = 0.15f;

    private final Image face;
    private final Label text;

    /**
     * @param base  drawable of the lower, darker part
     * @param face  drawable of the face
     * @param over  drawable of the face under the mouse
     * @param font  font of the label, for example {@code skin.getFont("strong")}
     */
    public PressButton(String label, BitmapFont font, Color labelColor, Drawable base, Drawable face, Drawable over,
                       float width, float height, Runnable action) {
        setSize(width, height);
        Image bottom = new Image(base);
        bottom.setSize(width, height - DEPTH);
        addActor(bottom);
        this.face = new Image(face);
        addActor(this.face);
        text = new Label(label, new Label.LabelStyle(font, labelColor));
        text.setAlignment(Align.center);
        addActor(text);
        raise(true);
        setTouchable(Touchable.enabled);
        bottom.setTouchable(Touchable.disabled);
        this.face.setTouchable(Touchable.disabled);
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
                PressButton.this.face.setDrawable(over);   // fare üstündeyken biraz daha açık
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                PressButton.this.face.setDrawable(face);
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                action.run();
            }
        });
    }

    /** A rounded button with the strong button font; the face under the mouse is a little lighter. */
    public static PressButton rounded(Skin skin, String label, Color faceColor, Color baseColor, Color labelColor,
                                      float width, float height, Runnable action) {
        int radius = UiTheme.RADIUS;
        return new PressButton(label, skin.getFont("strong"), labelColor,
                UiSkin.rounded(skin, baseColor, radius), UiSkin.rounded(skin, faceColor, radius),
                UiSkin.rounded(skin, lighter(faceColor), radius), width, height, action);
    }

    /** {@code color} mixed a little with white, for the face under the mouse. */
    public static Color lighter(Color color) {
        return new Color(color).lerp(Color.WHITE, OVER_LIGHTEN);
    }

    /** Changes the label, for example "Create task" / "Save changes". */
    public void setText(String label) {
        text.setText(label);
    }

    /** Scales the label's font (on top of its normal size); 1 is the normal size. */
    public void scaleText(float ratio) {
        BitmapFont font = text.getStyle().font;
        text.setFontScale(font.getData().scaleX * ratio);
    }

    /** Up: the face stands on the base; down: it lies on it. */
    private void raise(boolean up) {
        float lift = up ? DEPTH : 0f;
        face.setBounds(0f, lift, getWidth(), getHeight() - DEPTH);
        text.setBounds(0f, lift, getWidth(), getHeight() - DEPTH);
    }
}
