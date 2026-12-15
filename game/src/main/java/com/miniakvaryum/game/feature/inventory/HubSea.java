package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiMotion;

/**
 * The living part of the sea behind the two doors (D-119): fish of the game's own kinds swim
 * slowly from side to side and turn at the edges, rocking up and down a little, and bubbles rise
 * from the treasure chest, the diver's helmet and the castle of the backdrop picture. It lies
 * behind the doors, so a fish swimming through the middle passes behind them. With reduced
 * motion the fish stay still and no bubbles rise.
 *
 * <p>The backdrop ({@code hub-bg.jpg}, 1920 x 1080) is drawn to cover the window and centred, as
 * every backdrop; the bubble sources are given in its pixels and placed the same way.
 */
final class HubSea extends Group {

    private static final float PICTURE_WIDTH = 1920f;
    private static final float PICTURE_HEIGHT = 1080f;
    /** Where bubbles rise from, in backdrop pixels (x, y from the top): chest, helmet, castle. */
    private static final float[][] BUBBLE_SOURCES = {{1630f, 860f}, {1382f, 950f}, {250f, 690f}};
    private static final float BUBBLE_EVERY = 0.55f;
    private static final float BUBBLE_SPEED = 70f;
    private static final Color BUBBLE = new Color(0.92f, 0.99f, 1f, 0.85f);

    /** One kind of fish per swimmer: kind, size, height as part of the window, speed. */
    private static final Object[][] SWIMMERS = {
        {FishType.KOI, 92f, 0.78f, 46f},
        {FishType.RAINBOW, 80f, 0.66f, 60f},
        {FishType.GOLD, 74f, 0.48f, 38f},
        {FishType.JADE, 62f, 0.34f, 54f},
        {FishType.CLOWN, 70f, 0.88f, 34f},
    };

    private final RandomSource random;
    private final Texture bubble;
    private final Swimmer[] swimmers;
    private float untilBubble;
    private float time;

    HubSea(ShapeTextures shapes, RandomSource random) {
        this.random = random;
        setTouchable(Touchable.disabled);
        bubble = shapes.circle(32, BUBBLE);
        swimmers = new Swimmer[SWIMMERS.length];
        for (int i = 0; i < SWIMMERS.length; i++) {
            Object[] s = SWIMMERS[i];
            float size = (Float) s[1];
            FishPicture fish = new FishPicture(shapes, (FishType) s[0], size * 1.6f, size);
            fish.setOrigin(Align.center);
            swimmers[i] = new Swimmer(fish, (Float) s[2], (Float) s[3], between(0f, MathUtils.PI2));
            addActor(fish);
        }
    }

    @Override
    protected void sizeChanged() {
        // Balıklar pencere değişince rastgele bir yerden ve yönden başlar.
        for (Swimmer swimmer : swimmers) {
            Actor fish = swimmer.fish;
            fish.setX(between(0f, Math.max(1f, getWidth() - fish.getWidth())));
            swimmer.direction = random.nextInt(2) == 0 ? 1 : -1;
            fish.setScaleX(swimmer.direction);
            place(swimmer);
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (UiMotion.reduced() || getWidth() <= 0) {
            return;
        }
        time += delta;
        for (Swimmer swimmer : swimmers) {
            Actor fish = swimmer.fish;
            fish.moveBy(swimmer.direction * swimmer.speed * delta, 0f);
            // Kenara gelince döner: sağa bakan balık sola bakar.
            if (fish.getX() + fish.getWidth() > getWidth() && swimmer.direction > 0
                    || fish.getX() < 0f && swimmer.direction < 0) {
                swimmer.direction = -swimmer.direction;
                fish.setScaleX(swimmer.direction);
            }
            place(swimmer);
        }
        untilBubble -= delta;
        if (untilBubble <= 0f) {
            untilBubble = BUBBLE_EVERY;
            rise(BUBBLE_SOURCES[random.nextInt(BUBBLE_SOURCES.length)]);
        }
    }

    /** Height of a fish: its own line in the window, rocking slowly up and down. */
    private void place(Swimmer swimmer) {
        float rock = MathUtils.sin(time * 1.3f + swimmer.phase) * 10f;
        swimmer.fish.setY(getHeight() * swimmer.line - swimmer.fish.getHeight() / 2f + rock);
    }

    /** One bubble rising from a spot of the backdrop, wobbling, then gone. */
    private void rise(float[] source) {
        float scale = Math.max(getWidth() / PICTURE_WIDTH, getHeight() / PICTURE_HEIGHT);
        float x = (getWidth() - PICTURE_WIDTH * scale) / 2f + source[0] * scale;
        float y = (getHeight() - PICTURE_HEIGHT * scale) / 2f + (PICTURE_HEIGHT - source[1]) * scale;
        float size = between(8f, 20f);
        Image dot = new Image(bubble);
        dot.setSize(size, size);
        dot.setPosition(x + between(-12f, 12f), y, Align.center);
        float height = between(220f, 420f);
        float seconds = height / BUBBLE_SPEED;
        dot.addAction(Actions.sequence(
                Actions.parallel(
                        Actions.moveBy(between(-20f, 20f), height, seconds),
                        Actions.fadeOut(seconds)),
                Actions.removeActor()));
        addActorAt(0, dot);
    }

    /** A random number from {@code from} to {@code to}; only for the look. */
    private float between(float from, float to) {
        return from + (float) random.nextDouble() * (to - from);
    }

    /** A fish and how it swims. */
    private static final class Swimmer {
        final Actor fish;
        final float line;
        final float speed;
        final float phase;
        int direction = 1;

        Swimmer(Actor fish, float line, float speed, float phase) {
            this.fish = fish;
            this.line = line;
            this.speed = speed;
            this.phase = phase;
        }
    }
}
