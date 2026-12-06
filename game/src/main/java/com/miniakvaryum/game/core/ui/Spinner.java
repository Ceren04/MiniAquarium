package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/**
 * A round "please wait" sign: twelve short bars in a circle, the darkest one going round
 * (D-111). Used where a task waits for the parents. With reduced motion it stands still.
 */
public final class Spinner extends Widget {

    private static final int BARS = 12;
    private static final float STEPS_PER_SECOND = 10f;
    private static final float MIN_ALPHA = 0.12f;

    private final TextureRegion white;
    private final Color color;
    private final float size;
    private float time;

    /**
     * @param size  width and height
     * @param color color of the darkest bar
     */
    public Spinner(Skin skin, float size, Color color) {
        this.white = skin.getRegion(UiSkin.WHITE);
        this.size = size;
        this.color = new Color(color);
        setSize(size, size);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (!UiMotion.reduced()) {
            time += delta;
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        Color before = batch.getColor().cpy();
        float s = Math.min(getWidth(), getHeight());
        float cx = getX() + getWidth() / 2f;
        float cy = getY() + getHeight() / 2f;
        float barLength = s * 0.28f;
        float barWidth = s * 0.11f;
        float inner = s * 0.2f;
        int head = (int) (time * STEPS_PER_SECOND) % BARS;
        for (int i = 0; i < BARS; i++) {
            // Bar "head" is darkest; the ones behind it fade out.
            int behind = (head - i + BARS) % BARS;
            float alpha = 1f - (1f - MIN_ALPHA) * behind / (BARS - 1f);
            batch.setColor(color.r, color.g, color.b, color.a * alpha * parentAlpha);
            // Clockwise from the top.
            float angle = 90f - i * 360f / BARS;
            batch.draw(white, cx + inner, cy - barWidth / 2f, -inner, barWidth / 2f, barLength, barWidth,
                    1f, 1f, angle);
        }
        batch.setColor(before);
    }

    @Override
    public float getPrefWidth() {
        return size;
    }

    @Override
    public float getPrefHeight() {
        return size;
    }
}
