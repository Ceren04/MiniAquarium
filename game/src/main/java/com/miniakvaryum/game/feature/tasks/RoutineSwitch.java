package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.miniakvaryum.game.core.ui.CabinLook;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;
import java.util.function.Consumer;

/**
 * An on/off switch of a routine (D-127): green with the knob on the right while on, cream with the
 * knob on the left while paused. A tap slides the knob to the other side, fades the colour, and
 * then reports the new state. The row under it ignores taps on the switch.
 */
final class RoutineSwitch extends Group {

    static final float WIDTH = 60f;
    static final float HEIGHT = 32f;
    private static final float KNOB = 24f;
    private static final float KNOB_PAD = 4f;
    private static final float SLIDE_SECONDS = 0.15f;

    private boolean busy;

    RoutineSwitch(Skin skin, Texture circle, boolean on, Consumer<Boolean> changed) {
        setSize(WIDTH, HEIGHT);
        Image offTrack = new Image(UiSkin.rounded(skin, CabinLook.CREAM_DARK, 15));
        offTrack.setSize(WIDTH, HEIGHT);
        Image onTrack = new Image(UiSkin.rounded(skin, CabinLook.GREEN, 15));
        onTrack.setSize(WIDTH, HEIGHT);
        onTrack.getColor().a = on ? 1f : 0f;
        Image knob = new Image(circle);
        knob.setColor(Color.WHITE);
        knob.setBounds(on ? WIDTH - KNOB - KNOB_PAD : KNOB_PAD, (HEIGHT - KNOB) / 2f, KNOB, KNOB);
        addActor(offTrack);
        addActor(onTrack);
        addActor(knob);
        // Dokunuşu düğmenin kendisi alır; içindeki resimler değil.
        offTrack.setTouchable(Touchable.disabled);
        onTrack.setTouchable(Touchable.disabled);
        knob.setTouchable(Touchable.disabled);
        setTouchable(Touchable.enabled);
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (busy) {
                    return;
                }
                busy = true;
                boolean next = !on;
                float seconds = UiMotion.reduced() ? 0f : SLIDE_SECONDS;
                // Topuz öbür tarafa kayar, renk değişir, sonra yeni durum kaydedilir.
                knob.addAction(Actions.moveTo(next ? WIDTH - KNOB - KNOB_PAD : KNOB_PAD, knob.getY(), seconds,
                        Interpolation.smooth));
                onTrack.addAction(Actions.alpha(next ? 1f : 0f, seconds));
                addAction(Actions.delay(seconds, Actions.run(() -> changed.accept(next))));
            }
        });
    }
}
