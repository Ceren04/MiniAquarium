package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

/**
 * "How to play" without words: a hand shows the move twice, the first time a game is played.
 * For a drag the hand carries a see-through copy of the item from one place to the other; for a
 * tap it taps a place. It never takes touches and goes away by itself or when the child starts.
 */
final class HowToPlayHand extends Group {

    private static final float HAND_HEIGHT = 130f;
    /** Where the fingertip is in the hand picture, as parts of its width and height. */
    private static final float TIP_X = 0.22f;
    private static final float TIP_Y = 0.97f;
    private static final int TIMES = 2;
    private static final float MOVE_SECONDS = 1.0f;

    private final Image hand;

    private HowToPlayHand(GamesPictures pictures) {
        Texture texture = pictures.hand;
        float width = HAND_HEIGHT * texture.getWidth() / texture.getHeight();
        hand = new Image(texture);
        hand.setScaling(Scaling.fit);
        hand.setSize(width, HAND_HEIGHT);
        hand.setOrigin(width * TIP_X, HAND_HEIGHT * TIP_Y);
        setTouchable(Touchable.disabled);
    }

    /** A hand that drags a copy of {@code ghost} (drawn {@code ghostWidth} x {@code ghostHeight}). */
    static HowToPlayHand drag(GamesPictures pictures, Vector2 from, Vector2 to, Texture ghost, float ghostWidth,
            float ghostHeight) {
        HowToPlayHand h = new HowToPlayHand(pictures);
        Image copy = new Image(ghost);
        copy.setScaling(Scaling.fit);
        copy.setSize(ghostWidth, ghostHeight);
        copy.getColor().a = 0f;
        h.addActor(copy);
        h.addActor(h.hand);
        h.hand.getColor().a = 0f;
        float lift = 40f;
        h.addAction(Actions.sequence(Actions.repeat(TIMES, Actions.sequence(
                Actions.run(() -> {
                    h.placeTip(from);
                    copy.setPosition(from.x, from.y + lift, Align.center);
                }),
                Actions.parallel(
                        Actions.addAction(Actions.fadeIn(0.2f), h.hand),
                        Actions.addAction(Actions.alpha(0.6f, 0.2f), copy)),
                Actions.addAction(Actions.scaleTo(0.9f, 0.9f, 0.15f), h.hand),
                Actions.delay(0.15f),
                Actions.parallel(
                        Actions.addAction(Actions.moveBy(to.x - from.x, to.y - from.y, MOVE_SECONDS, Interpolation.pow2), h.hand),
                        Actions.addAction(Actions.moveBy(to.x - from.x, to.y - from.y, MOVE_SECONDS, Interpolation.pow2), copy)),
                Actions.delay(MOVE_SECONDS),
                Actions.addAction(Actions.scaleTo(1f, 1f, 0.15f), h.hand),
                Actions.parallel(
                        Actions.addAction(Actions.fadeOut(0.3f), h.hand),
                        Actions.addAction(Actions.fadeOut(0.3f), copy)),
                Actions.delay(0.4f))),
                Actions.removeActor()));
        return h;
    }

    /** A hand that taps one place. */
    static HowToPlayHand tap(GamesPictures pictures, Vector2 at) {
        HowToPlayHand h = new HowToPlayHand(pictures);
        h.addActor(h.hand);
        h.placeTip(at);
        h.hand.getColor().a = 0f;
        h.addAction(Actions.sequence(
                Actions.addAction(Actions.fadeIn(0.2f), h.hand),
                Actions.repeat(TIMES + 1, Actions.sequence(
                        Actions.addAction(Actions.scaleTo(0.85f, 0.85f, 0.2f), h.hand), Actions.delay(0.2f),
                        Actions.addAction(Actions.scaleTo(1f, 1f, 0.2f), h.hand), Actions.delay(0.45f))),
                Actions.addAction(Actions.fadeOut(0.3f), h.hand), Actions.delay(0.3f),
                Actions.removeActor()));
        return h;
    }

    /** The child started: the hand goes away quickly. */
    void dismiss() {
        clearActions();
        addAction(Actions.sequence(Actions.fadeOut(0.15f), Actions.removeActor()));
    }

    private void placeTip(Vector2 point) {
        hand.setPosition(point.x - hand.getWidth() * TIP_X, point.y - hand.getHeight() * TIP_Y);
    }
}
