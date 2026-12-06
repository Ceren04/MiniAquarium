package com.miniakvaryum.game.feature.bedtime;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.miniakvaryum.domain.feature.bedtime.api.BedtimeService;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * A night-blue layer over the whole aquarium during bedtime, also the water behind the top bar
 * (the bar itself stays bright, D-111). It fades in and out over two seconds,
 * so 21:00 and 07:00 look like dusk and dawn rather than a switch.
 */
final class NightOverlay extends Image {

    private static final Color NIGHT = Color.valueOf("0B2944");
    private static final float NIGHT_ALPHA = 0.54f;

    private final BedtimeService bedtime;

    NightOverlay(Skin skin, BedtimeService bedtime, float width, float height) {
        super(skin.newDrawable(UiSkin.WHITE, NIGHT));
        this.bedtime = bedtime;
        setBounds(0, 0, width, height);
        setTouchable(Touchable.disabled);
        applyImmediate();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        applyImmediate();
    }

    private void applyImmediate() {
        boolean isBedtime = bedtime.isBedtime();
        getColor().a = isBedtime ? NIGHT_ALPHA : 0f;
        setVisible(isBedtime);
    }
}