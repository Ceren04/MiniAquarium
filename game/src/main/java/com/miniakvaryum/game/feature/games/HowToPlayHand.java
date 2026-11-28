package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * "How to play" without words: a hand shows the move twice, the first time a game is played.
 * For a drag the hand carries a see-through copy of the item from one place to the other; for a
 * tap it taps a place. It never takes touches and goes away by itself or when the child starts.
 *
 * <p>The movement is computed from its own clock in {@link #act}, without scene2d actions: the
 * repeated, pooled actions of the first version were handed back to the pool while still in use,
 * which broke other animations (D-066).
 */
final class HowToPlayHand extends Actor {

    private static final float HAND_HEIGHT = 130f;
    /** Where the fingertip is in the hand picture, as parts of its width and height. */
    private static final float TIP_X = 0.22f;
    private static final float TIP_Y = 0.97f;
    private static final float LIFT = 40f;
    private static final int TIMES = 2;
    /** One showing: appear 0.2, press 0.3, move 1.0, let go 0.2, fade 0.3, wait 0.3. */
    private static final float LOOP = 2.3f;
    private static final float TAP_LOOP = 0.9f;

    private final Texture hand;
    private final Texture ghost;
    private final float ghostWidth;
    private final float ghostHeight;
    private final Vector2 from;
    private final Vector2 to;
    private final boolean drag;
    private final float handWidth;
    private float time;
    private float fadeOut = -1f;

    private HowToPlayHand(GamesPictures pictures, Vector2 from, Vector2 to, Texture ghost, float ghostWidth,
            float ghostHeight, boolean drag) {
        this.hand = pictures.hand;
        this.from = new Vector2(from);
        this.to = new Vector2(to);
        this.ghost = ghost;
        this.ghostWidth = ghostWidth;
        this.ghostHeight = ghostHeight;
        this.drag = drag;
        this.handWidth = HAND_HEIGHT * hand.getWidth() / hand.getHeight();
        setTouchable(Touchable.disabled);
    }

    /** A hand that drags a copy of {@code ghost} (drawn {@code ghostWidth} x {@code ghostHeight}). */
    static HowToPlayHand drag(GamesPictures pictures, Vector2 from, Vector2 to, Texture ghost, float ghostWidth,
            float ghostHeight) {
        return new HowToPlayHand(pictures, from, to, ghost, ghostWidth, ghostHeight, true);
    }

    /** A hand that taps one place. */
    static HowToPlayHand tap(GamesPictures pictures, Vector2 at) {
        return new HowToPlayHand(pictures, at, at, null, 0, 0, false);
    }

    /** The child started: the hand goes away quickly. */
    void dismiss() {
        if (fadeOut < 0) {
            fadeOut = 0.15f;
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
        if (fadeOut >= 0) {
            fadeOut -= delta;
            if (fadeOut <= 0) {
                remove();
            }
        } else if (time >= (drag ? LOOP : TAP_LOOP) * (drag ? TIMES : TIMES + 1)) {
            remove();
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float alpha;
        float scale;
        float move;
        if (drag) {
            float t = time % LOOP;
            alpha = t < 0.2f ? t / 0.2f : t < 1.7f ? 1f : t < 2.0f ? 1f - (t - 1.7f) / 0.3f : 0f;
            scale = t < 0.2f ? 1f : t < 0.35f ? 1f - (t - 0.2f) / 0.15f * 0.1f : t < 1.5f ? 0.9f : 1f;
            move = Interpolation.pow2.apply(MathUtils.clamp((t - 0.5f) / 1.0f, 0f, 1f));
        } else {
            float t = time % TAP_LOOP;
            alpha = 1f;
            scale = t < 0.2f ? 1f - t : t < 0.4f ? 0.8f + (t - 0.2f) : 1f;
            move = 0f;
        }
        if (fadeOut >= 0) {
            alpha *= fadeOut / 0.15f;
        }
        float x = from.x + (to.x - from.x) * move;
        float y = from.y + (to.y - from.y) * move;
        if (ghost != null) {
            batch.setColor(1f, 1f, 1f, 0.6f * alpha * parentAlpha);
            batch.draw(ghost, x - ghostWidth / 2f, y + LIFT - ghostHeight / 2f, ghostWidth, ghostHeight);
        }
        float w = handWidth * scale;
        float h = HAND_HEIGHT * scale;
        batch.setColor(1f, 1f, 1f, alpha * parentAlpha);
        batch.draw(hand, x - w * TIP_X, y - h * TIP_Y, w, h);
        batch.setColor(1f, 1f, 1f, 1f);
    }
}
