package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import java.util.Objects;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/**
 * The energy display (top bar of the main screen, games screens): a lightning bolt, a bar that fills from left to right, and
 * the number ("Energy 45"). At 100 the bar glows softly.
 *
 * <p>The bolt is {@code assets/icons/energy.png} if that file exists, otherwise two yellow
 * triangles drawn in code.
 */
public final class EnergyBar extends Table {

    private static final float BAR_WIDTH = 150f;
    private static final float BAR_HEIGHT = 22f;
    private static final float BOLT_WIDTH = 24f;
    private static final float BOLT_HEIGHT = 32f;
    private static final Color BOLT = UiTheme.REWARD;

    private final IntSupplier value;
    private final String text;
    private final Label number;
    private int shown = -1;

    /**
     * @param value   the energy now, a whole number
     * @param exact   the energy now with its fraction, for a smooth bar
     * @param max     the most energy there can be
     * @param text    written before the number, for example "Energy "
     */
    public EnergyBar(Skin skin, ShapeTextures shapes, IntSupplier value, DoubleSupplier exact, int max, String text) {
        this.value = Objects.requireNonNull(value, "value");
        this.text = Objects.requireNonNull(text, "text");
        number = new Label("", skin);
        add(bolt(shapes)).size(BOLT_WIDTH, BOLT_HEIGHT).padRight(6);
        add(new Meter(skin, value, exact, max)).size(BAR_WIDTH, BAR_HEIGHT).padRight(10);
        add(number);
        refresh();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        refresh();
    }

    private void refresh() {
        int now = value.getAsInt();
        if (now != shown) {
            shown = now;
            number.setText(text + now);
        }
    }

    /** The lightning bolt: the image file if present, otherwise two triangles. */
    private static Actor bolt(ShapeTextures shapes) {
        Texture file = shapes.fileOr("icons/energy.png", () -> null);
        if (file != null) {
            return new Image(file);
        }
        Group group = new Group();
        group.setSize(BOLT_WIDTH, BOLT_HEIGHT);
        Texture wedge = shapes.triangle(14, 20, BOLT, ShapeTextures.Tip.UP);
        Image upper = new Image(wedge);
        upper.setOrigin(7, 10);
        upper.setRotation(200);
        upper.setPosition(7, 13);
        Image lower = new Image(wedge);
        lower.setOrigin(7, 10);
        lower.setRotation(200);
        lower.setPosition(1, 1);
        group.addActor(upper);
        group.addActor(lower);
        return group;
    }

    /**
     * The bar itself: a rounded track, the filled part in coral (yellow when full) and a soft
     * glow at 100 (skipped with reduced motion).
     */
    private static final class Meter extends Widget {
        private static final Color TRACK = UiTheme.withAlpha(UiTheme.PRIMARY_DARK, 0.18f);
        private static final float GLOW_SPEED = 3f;
        private static final float GLOW_ALPHA = 0.18f;
        private static final int INSET = 3;

        private final Drawable track;
        private final Drawable fill;
        private final Drawable full;
        private final Drawable glow;
        private final IntSupplier value;
        private final DoubleSupplier exact;
        private final int max;
        private float time;

        Meter(Skin skin, IntSupplier value, DoubleSupplier exact, int max) {
            int radius = (int) (BAR_HEIGHT / 2);
            this.track = UiSkin.rounded(skin, TRACK, radius);
            this.fill = UiSkin.rounded(skin, UiTheme.ACCENT, radius - INSET);
            this.full = UiSkin.rounded(skin, UiTheme.REWARD, radius - INSET);
            this.glow = UiSkin.rounded(skin, Color.WHITE, radius);
            this.value = value;
            this.exact = exact;
            this.max = max;
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            Color old = batch.getColor().cpy();
            float x = getX();
            float y = getY();
            float w = getWidth();
            float h = getHeight();
            batch.setColor(1f, 1f, 1f, parentAlpha);
            track.draw(batch, x, y, w, h);

            float ratio = MathUtils.clamp((float) (exact.getAsDouble() / max), 0f, 1f);
            boolean isFull = value.getAsInt() >= max;
            float innerW = w - INSET * 2;
            float innerH = h - INSET * 2;
            float shown = innerW * ratio;
            if (shown > 0f) {
                // The fill always has round ends: draw it at least as wide as it is high and cut
                // it off at the real value, so a small value is a sliver, not a stretched dot.
                batch.flush();
                if (clipBegin(x + INSET, y + INSET, shown, innerH)) {
                    (isFull ? full : fill).draw(batch, x + INSET, y + INSET, Math.max(shown, innerH), innerH);
                    batch.flush();
                    clipEnd();
                }
            }

            if (isFull && !UiMotion.reduced()) {
                float alpha = (MathUtils.sin(time * GLOW_SPEED) + 1f) / 2f * GLOW_ALPHA;
                batch.setColor(1f, 1f, 1f, alpha * parentAlpha);
                glow.draw(batch, x, y, w, h);
            }
            batch.setColor(old);
        }

        @Override
        public float getPrefWidth() {
            return BAR_WIDTH;
        }

        @Override
        public float getPrefHeight() {
            return BAR_HEIGHT;
        }
    }

    /** The number next to the bar, to change its look (for example the games font). */
    public Label number() {
        return number;
    }
}
