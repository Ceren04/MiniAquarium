package com.miniakvaryum.game.core.account;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

/**
 * A text field background with extra room on the right, so the typed text never runs under the
 * eye that sits at the end of a password field (D-136). It draws exactly like the background it
 * wraps.
 */
final class RoomForEye implements Drawable {

    private final Drawable inner;
    private final float extraRight;

    private RoomForEye(Drawable inner, float extraRight) {
        this.inner = inner;
        this.extraRight = extraRight;
    }

    static Drawable of(Drawable inner, float extraRight) {
        return inner == null ? null : new RoomForEye(inner, extraRight);
    }

    @Override
    public void draw(Batch batch, float x, float y, float width, float height) {
        inner.draw(batch, x, y, width, height);
    }

    @Override
    public float getLeftWidth() {
        return inner.getLeftWidth();
    }

    @Override
    public void setLeftWidth(float leftWidth) {
        inner.setLeftWidth(leftWidth);
    }

    @Override
    public float getRightWidth() {
        return inner.getRightWidth() + extraRight;
    }

    @Override
    public void setRightWidth(float rightWidth) {
        inner.setRightWidth(rightWidth - extraRight);
    }

    @Override
    public float getTopHeight() {
        return inner.getTopHeight();
    }

    @Override
    public void setTopHeight(float topHeight) {
        inner.setTopHeight(topHeight);
    }

    @Override
    public float getBottomHeight() {
        return inner.getBottomHeight();
    }

    @Override
    public void setBottomHeight(float bottomHeight) {
        inner.setBottomHeight(bottomHeight);
    }

    @Override
    public float getMinWidth() {
        return inner.getMinWidth();
    }

    @Override
    public void setMinWidth(float minWidth) {
        inner.setMinWidth(minWidth);
    }

    @Override
    public float getMinHeight() {
        return inner.getMinHeight();
    }

    @Override
    public void setMinHeight(float minHeight) {
        inner.setMinHeight(minHeight);
    }
}
