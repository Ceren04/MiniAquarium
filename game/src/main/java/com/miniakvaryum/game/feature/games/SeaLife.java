package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.game.core.ui.MovingPicture;
import com.miniakvaryum.game.core.ui.UiConfig;

/**
 * Life in front of a background picture: bubbles rise, seaweed sways and (on the menu screens)
 * a few sea animals swim slowly from side to side. The animals of each group fit its picture.
 * Everything moves by code and lets every touch through. Nothing is random: the start places are
 * spread with the golden ratio, so the screen looks the same each time.
 */
final class SeaLife extends Group {

    private static final float GOLDEN = 0.618034f;

    /**
     * @param swimmers false on game screens, where swimming animals could be mixed up with the
     *                 pieces of the game
     */
    SeaLife(GamesPictures pictures, AgeGroup group, boolean swimmers) {
        setSize(UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
        setTouchable(Touchable.disabled);
        addWeed(pictures.seaweed, -20, -10, 110, 210);
        addWeed(pictures.seaweed, 60, -20, 80, 150);
        addWeed(pictures.seaweed, UiConfig.VIEW_WIDTH - 100, -15, 120, 230);
        if (swimmers) {
            String[] animals = switch (group) {
                case LITTLE_EXPLORERS -> new String[] {"fishhome/fish-yellow", "count/count-clownfish",
                    "fishhome/fish-purple"};
                case SMART_FISH -> new String[] {"count/count-clownfish", "difference/diff-bluetang",
                    "difference/diff-butterflyfish"};
                case OCEAN_SCIENTISTS -> new String[] {"difference/diff-turtle", "difference/diff-jellyfish",
                    "difference/diff-bluetang"};
            };
            // The free strips above and below the cards of the menu screens.
            float[] heights = {632f, 92f, 640f};
            for (int i = 0; i < animals.length; i++) {
                String path = "games/" + animals[i] + ".png";
                boolean jelly = path.contains("jellyfish");
                addActor(new Swimmer(pictures.file(path), heights[i], jelly ? 64 : 56, jelly ? 16f : 34f + i * 9f,
                        (0.15f + i * GOLDEN) % 1f, jelly));
            }
        }
        addActor(new Bubbles(pictures.bubble, 16));
    }

    private void addWeed(Texture texture, float x, float y, float w, float h) {
        MovingPicture weed = new MovingPicture(texture, MovingPicture.Motion.BEND);
        weed.setBounds(x, y, w, h);
        addActor(weed);
    }

    /** Bubbles rising from the bottom with a little wobble; they start again below the screen. */
    private static final class Bubbles extends Actor {

        private final Texture texture;
        private final float[] x;
        private final float[] y;
        private final float[] size;
        private final float[] speed;
        private float time;

        Bubbles(Texture texture, int count) {
            this.texture = texture;
            x = new float[count];
            y = new float[count];
            size = new float[count];
            speed = new float[count];
            for (int i = 0; i < count; i++) {
                float a = (i * GOLDEN) % 1f;
                float b = (i * GOLDEN * GOLDEN * 3f) % 1f;
                x[i] = 30 + a * (UiConfig.VIEW_WIDTH - 60);
                y[i] = b * UiConfig.VIEW_HEIGHT;
                size[i] = 12 + b * 26;
                speed[i] = 28 + a * 40;
            }
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
            for (int i = 0; i < x.length; i++) {
                y[i] += speed[i] * delta;
                if (y[i] > UiConfig.VIEW_HEIGHT + size[i]) {
                    y[i] = -size[i];
                }
            }
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            batch.setColor(1f, 1f, 1f, 0.7f * parentAlpha);
            for (int i = 0; i < x.length; i++) {
                float wobble = MathUtils.sin(time * 1.6f + i) * 6f;
                batch.draw(texture, x[i] + wobble, y[i], size[i], size[i]);
            }
            batch.setColor(1f, 1f, 1f, 1f);
        }
    }

    /** One animal swimming slowly from one side to the other and back, gently going up and down. */
    private static final class Swimmer extends Actor {

        private final Texture texture;
        private final float baseY;
        private final float speed;
        private final boolean jelly;
        private float x;
        private int direction = 1;
        private float time;

        Swimmer(Texture texture, float baseY, float height, float speed, float start, boolean jelly) {
            this.texture = texture;
            this.baseY = baseY;
            this.speed = speed;
            this.jelly = jelly;
            setSize(height * texture.getWidth() / texture.getHeight(), height);
            x = start * (UiConfig.VIEW_WIDTH - getWidth());
            time = start * 10f;
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
            x += direction * speed * delta;
            if (x > UiConfig.VIEW_WIDTH - getWidth() + 60) {
                direction = -1;
            } else if (x < -60) {
                direction = 1;
            }
            float bob = jelly ? MathUtils.sin(time * 0.9f) * 10f : MathUtils.sin(time * 1.7f) * 5f;
            setPosition(x, baseY + bob);
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            batch.setColor(1f, 1f, 1f, parentAlpha);
            // The pictures look to the right; turn them around when swimming to the left.
            boolean flip = direction < 0 && !jelly;
            batch.draw(texture, flip ? getX() + getWidth() : getX(), getY(), flip ? -getWidth() : getWidth(), getHeight());
        }
    }
}
