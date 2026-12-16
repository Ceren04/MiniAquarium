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
    private static final float TIP_X = 0.15f;
    private static final float TIP_Y = 0.96f;
    private static final float LIFT = 40f;
    private static final int TIMES = 2;
    /** One showing: appear 0.2, press 0.3, move 1.0, let go 0.2, fade 0.3, wait 0.3. */
    private static final float LOOP = 2.3f;
    /** Tapping: appear 0.25, then per place move 0.45 and press 0.5, then fade 0.3, wait 0.4. */
    private static final float TAP_IN = 0.25f;
    private static final float TAP_MOVE = 0.45f;
    private static final float TAP_PRESS = 0.5f;
    private static final float TAP_OUT = 0.3f;
    private static final float TAP_WAIT = 0.4f;
    /** Below this height the hand points down from above, so it stays on the screen. */
    private static final float LOW = 170f;

    private final Texture hand;
    private final Texture ghost;
    private final float ghostWidth;
    private final float ghostHeight;
    private final Vector2 from;
    private final Vector2 to;
    private final boolean drag;
    private final java.util.List<Vector2> taps = new java.util.ArrayList<>();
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
        return taps(pictures, java.util.List.of(at));
    }

    /** A hand that taps several places one after the other (for example a box, a key and OK). */
    static HowToPlayHand taps(GamesPictures pictures, java.util.List<Vector2> places) {
        HowToPlayHand h = new HowToPlayHand(pictures, places.get(0), places.get(0), null, 0, 0, false);
        places.forEach(p -> h.taps.add(new Vector2(p)));
        return h;
    }

    private float tapLoop() {
        return TAP_IN + taps.size() * (TAP_MOVE + TAP_PRESS) - TAP_MOVE + TAP_OUT + TAP_WAIT;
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
        } else if (time >= (drag ? LOOP : tapLoop()) * TIMES) {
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
            drawTaps(batch, parentAlpha);
            return;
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
        if (Math.min(from.y, to.y) < LOW) {
            // Near the bottom edge the hand comes from above (upside down), so it stays on the screen.
            batch.draw(hand, x - w * (1f - TIP_X), y - h * (1f - TIP_Y), w, h, 0, 0, hand.getWidth(),
                    hand.getHeight(), true, true);
        } else {
            batch.draw(hand, x - w * TIP_X, y - h * TIP_Y, w, h);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /** The tapping hand: moves from place to place and presses each; fades in and out. */
    private void drawTaps(Batch batch, float parentAlpha) {
        float loop = tapLoop();
        float t = time % loop;
        float end = loop - TAP_WAIT;
        float alpha = t < TAP_IN ? t / TAP_IN : t < end - TAP_OUT ? 1f : t < end ? (end - t) / TAP_OUT : 0f;
        if (fadeOut >= 0) {
            alpha *= fadeOut / 0.15f;
        }
        // Where the hand is and how pressed it is.
        float local = Math.max(0f, t - TAP_IN);
        int place = 0;
        float x = taps.get(0).x;
        float y = taps.get(0).y;
        float scale = 1f;
        for (int i = 0; i < taps.size(); i++) {
            float start = i == 0 ? 0f : i * (TAP_MOVE + TAP_PRESS) - TAP_MOVE;
            if (local < start) {
                break;
            }
            place = i;
            float in = local - start;
            if (i > 0 && in < TAP_MOVE) {
                float k = Interpolation.pow2.apply(in / TAP_MOVE);
                x = taps.get(i - 1).x + (taps.get(i).x - taps.get(i - 1).x) * k;
                y = taps.get(i - 1).y + (taps.get(i).y - taps.get(i - 1).y) * k;
                scale = 1f;
            } else {
                float press = i > 0 ? in - TAP_MOVE : in;
                x = taps.get(i).x;
                y = taps.get(i).y;
                scale = press < 0.15f ? 1f - press : press < 0.3f ? 0.85f + (press - 0.15f) : 1f;
            }
        }
        boolean fromAbove = taps.get(place).y < LOW;
        float w = handWidth * scale;
        float h = HAND_HEIGHT * scale;
        batch.setColor(1f, 1f, 1f, alpha * parentAlpha);
        if (fromAbove) {
            // Turned upside down: the finger points down from above.
            batch.draw(hand, x - w * (1f - TIP_X), y - h * (1f - TIP_Y), w, h, 0, 0, hand.getWidth(),
                    hand.getHeight(), true, true);
        } else {
            batch.draw(hand, x - w * TIP_X, y - h * TIP_Y, w, h);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }
}
