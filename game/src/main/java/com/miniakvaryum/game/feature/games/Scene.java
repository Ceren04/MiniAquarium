package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.game.core.ui.MovingPicture;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.feature.games.SceneCreature.Move;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Everything that moves in front of a background picture: light rays, plants swaying from their
 * roots, animals, bubbles and (in the deep sea) glowing plankton. Only the ground and the water
 * are in the picture itself. The scene is as wide as the screen and places everything by parts of
 * its width, so it fills any window. It takes no touches. Nothing is random; spreads use the
 * golden ratio, so a scene looks the same every time.
 */
final class Scene extends Group {

    private static final float GOLDEN = 0.618034f;

    /** How dark the night makes the scene. */
    private static final Color NIGHT = new Color(0.02f, 0.04f, 0.18f, 0.5f);
    private static final float CHECK_SECONDS = 1f;

    private final GamesPictures pictures;
    private final BooleanSupplier bedtime;
    private boolean sleeping;
    private float night;
    private float sinceCheck = CHECK_SECONDS;
    private final List<Plant> plants = new ArrayList<>();
    private final Group plantLayer = new Group();
    private final Group creatureLayer = new Group();

    private record Plant(MovingPicture picture, float atX, float height) {
    }

    private Scene(GamesPictures pictures, BooleanSupplier bedtime) {
        this.pictures = pictures;
        this.bedtime = bedtime;
        setTouchable(Touchable.disabled);
        setSize(UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
    }

    /**
     * The sea of an age group, with its plants and animals.
     *
     * @param bedtime true from 21:00 to 07:00: then the animals sleep (stand still) and the scene
     *                gets darker
     */
    static Scene sea(GamesPictures pictures, AgeGroup group, BooleanSupplier bedtime) {
        Scene scene = new Scene(pictures, bedtime);
        switch (group) {
            case LITTLE_EXPLORERS -> scene.little();
            case SMART_FISH -> scene.smart();
            case OCEAN_SCIENTISTS -> scene.ocean();
        }
        return scene;
    }

    /**
     * The sea of a group without its swimming animals (plants, rays, bubbles stay), for games
     * whose pieces are fish themselves ("Fish home").
     */
    static Scene calmSea(GamesPictures pictures, AgeGroup group, BooleanSupplier bedtime) {
        Scene scene = sea(pictures, group, bedtime);
        scene.creatureLayer.clearChildren();
        return scene;
    }

    /** Shallow water seen from above (the sand of "Fish rescue"): sun glitter and a few bubbles. */
    static Scene sand(GamesPictures pictures, BooleanSupplier bedtime) {
        Scene scene = new Scene(pictures, bedtime);
        scene.addActor(new Sparkles(pictures.glow, new Color(1f, 1f, 0.9f, 0.45f), 30, 6f, 9f, 0f, 1f));
        scene.addActor(new Bubbles(pictures.bubble, 6));
        return scene;
    }

    /** Plain sand with nothing moving on it (the floor of "Fish rescue", D-139). */
    static Scene plain(GamesPictures pictures, BooleanSupplier bedtime) {
        return new Scene(pictures, bedtime);
    }

    // ------------------------------------------------------------ the three seas

    private void little() {
        addActor(new Rays(pictures.ray, new Color(1f, 1f, 1f, 0.18f), new float[] {0.3f, 0.45f, 0.62f, 0.78f}, 0f));
        layers();
        String g = "little";
        plant(g, "weed-green", 0.02f, 200f, MovingPicture.Motion.BEND);
        plant(g, "anemone-orange", 0.10f, 90f, MovingPicture.Motion.BEND);
        plant(g, "kelp-balls", 0.26f, 150f, MovingPicture.Motion.BEND);
        plant(g, "weed-pink", 0.70f, 170f, MovingPicture.Motion.BEND);
        plant(g, "anemone-pink", 0.84f, 85f, MovingPicture.Motion.BEND);
        plant(g, "weed-light", 0.93f, 190f, MovingPicture.Motion.BEND);
        swim(g, "fish-peach", Move.SWIM, 56, 615, 0.10f, 40);
        swim(g, "fish-mint", Move.SWIM, 50, 580, 0.70f, 32);
        swim(g, "fish-yellow", Move.SWIM, 52, 140, 0.35f, 36);
        swim(g, "fish-blue", Move.SWIM, 50, 300, 0.02f, 28);
        swim(g, "fish-lilac", Move.SWIM, 48, 430, 0.95f, 30);
        swim(g, "fish-red", Move.SWIM, 54, 110, 0.85f, 42);
        creature(g, "octopus", Move.HOVER, 70, 60, 0.18f, 10, 0.03f, false);
        creature(g, "star-orange", Move.WIGGLE, 44, 12, 0.36f, 0, 0, false);
        creature(g, "star-pink", Move.WIGGLE, 40, 30, 0.58f, 0, 0, false);
        creature(g, "star-yellow", Move.WIGGLE, 42, 8, 0.77f, 0, 0, false);
        creature(g, "crab", Move.WALK, 46, 22, 0.47f, 26, 0.07f, false);
        creature(g, "hermit", Move.WALK, 52, 16, 0.65f, 14, 0.05f, true);
        addActor(new Bubbles(pictures.bubble, 18));
    }

    private void smart() {
        addActor(new Rays(pictures.ray, new Color(1f, 1f, 1f, 0.16f), new float[] {0.35f, 0.5f, 0.66f}, 0f));
        layers();
        String g = "smart";
        plant(g, "weed-green", 0.01f, 210f, MovingPicture.Motion.BEND);
        plant(g, "coral-pink", 0.10f, 110f, MovingPicture.Motion.STILL);
        plant(g, "anemone-purple", 0.22f, 85f, MovingPicture.Motion.BEND);
        plant(g, "fan-orange", 0.76f, 120f, MovingPicture.Motion.TILT);
        plant(g, "weed-bush", 0.86f, 150f, MovingPicture.Motion.BEND);
        plant(g, "kelp-olive", 0.94f, 220f, MovingPicture.Motion.BEND);
        swim(g, "fish-clown", Move.SWIM, 48, 610, 0.15f, 40);
        swim(g, "fish-yellowtang", Move.SWIM, 56, 580, 0.62f, 34);
        swim(g, "fish-bluetang", Move.SWIM, 50, 135, 0.40f, 44);
        swim(g, "fish-striped", Move.SWIM, 54, 320, 0.97f, 30);
        swim(g, "fish-wrasse", Move.SWIM, 40, 445, 0.03f, 38);
        swim(g, "fish-pink", Move.SWIM, 48, 105, 0.80f, 32);
        swim(g, "turtle", Move.SWIM, 70, 640, 0.45f, 22);
        swim(g, "dolphin", Move.ARC, 80, 360, 0.30f, 60);
        swim(g, "manta", Move.GLIDE, 66, 250, 0.88f, 20);
        swim(g, "puffer", Move.PUFF, 52, 160, 0.60f, 18);
        creature(g, "seahorse", Move.HOVER, 72, 210, 0.05f, 6, 0.01f, true);
        creature(g, "crab", Move.WALK, 46, 20, 0.52f, 26, 0.08f, false);
        addActor(new Bubbles(pictures.bubble, 16));
    }

    private void ocean() {
        addActor(new Rays(pictures.ray, new Color(0.7f, 0.85f, 1f, 0.10f), new float[] {0.42f, 0.55f}, 0f));
        layers();
        String g = "ocean";
        plant(g, "weed-teal", 0.01f, 220f, MovingPicture.Motion.BEND);
        plant(g, "anemones", 0.09f, 100f, MovingPicture.Motion.BEND);
        plant(g, "weed-purple", 0.20f, 160f, MovingPicture.Motion.BEND);
        plant(g, "fan-purple", 0.74f, 120f, MovingPicture.Motion.TILT);
        plant(g, "weed-blue", 0.86f, 150f, MovingPicture.Motion.BEND);
        plant(g, "kelp-green", 0.94f, 200f, MovingPicture.Motion.BEND);
        Color pink = new Color(1f, 0.5f, 0.8f, 0.45f);
        Color purple = new Color(0.75f, 0.5f, 1f, 0.45f);
        Color blue = new Color(0.5f, 0.8f, 1f, 0.45f);
        Color teal = new Color(0.4f, 1f, 0.85f, 0.45f);
        creature(g, "jelly-pink", Move.PULSE, 84, 380, 0.02f, 0, 0, false).glow(pictures.glow, pink, 0.5f, 0.72f, 150);
        creature(g, "jelly-teal", Move.PULSE, 78, 300, 0.94f, 0, 0, false).glow(pictures.glow, teal, 0.5f, 0.72f, 140);
        creature(g, "jelly-purple", Move.PULSE, 70, 560, 0.30f, 0, 0, false)
                .glow(pictures.glow, purple, 0.5f, 0.72f, 130);
        creature(g, "jelly-blue", Move.PULSE, 74, 150, 0.68f, 0, 0, false).glow(pictures.glow, blue, 0.5f, 0.72f, 130);
        swim(g, "whale", Move.GLIDE, 96, 600, 0.55f, 16);
        swim(g, "submarine", Move.SWIM, 70, 640, 0.10f, 26).beam(pictures.beam);
        swim(g, "anglerfish", Move.SWIM, 62, 120, 0.40f, 22)
                .glow(pictures.glow, new Color(1f, 0.95f, 0.5f, 0.8f), 0.9f, 0.64f, 70);
        swim(g, "manta", Move.GLIDE, 60, 250, 0.85f, 18);
        swim(g, "turtle", Move.SWIM, 60, 450, 0.98f, 20);
        creature(g, "octopus", Move.HOVER, 66, 50, 0.55f, 10, 0.04f, false);
        addActor(new Sparkles(pictures.glow, new Color(0.55f, 0.95f, 1f, 0.8f), 46, 5f, 6f, 0.05f, 0.95f));
        addActor(new Bubbles(pictures.bubble, 10));
    }

    // ------------------------------------------------------------ night

    /** True while the animals sleep. */
    boolean sleeping() {
        return sleeping;
    }

    @Override
    public void act(float delta) {
        sinceCheck += delta;
        if (sinceCheck >= CHECK_SECONDS) {
            sinceCheck = 0f;
            sleeping = bedtime.getAsBoolean();
        }
        // The night comes and goes softly, in about two seconds.
        night = MathUtils.clamp(night + (sleeping ? delta : -delta) * 0.5f, 0f, 1f);
        super.act(sleeping ? delta * 0.25f : delta);
        // Sleeping animals do not move at all.
        if (sleeping) {
            for (Actor creature : creatureLayer.getChildren()) {
                ((SceneCreature) creature).holdStill();
            }
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        super.draw(batch, parentAlpha);
        if (night > 0f) {
            batch.setColor(NIGHT.r, NIGHT.g, NIGHT.b, NIGHT.a * night * parentAlpha);
            batch.draw(pictures.white, getX(), getY(), getWidth(), getHeight());
            batch.setColor(Color.WHITE);
        }
    }

    // ------------------------------------------------------------ building blocks

    private void layers() {
        addActor(plantLayer);
        addActor(creatureLayer);
    }

    private void plant(String group, String name, float atX, float height, MovingPicture.Motion motion) {
        MovingPicture picture = new MovingPicture(pictures.file(path(group, name)), motion);
        Texture t = pictures.file(path(group, name));
        picture.setSize(height * t.getWidth() / t.getHeight(), height);
        plantLayer.addActor(picture);
        plants.add(new Plant(picture, atX, height));
        placePlants();
    }

    private SceneCreature swim(String group, String name, Move move, float height, float laneY, float startX,
            float speed) {
        return creature(group, name, move, height, laneY, startX, speed, 0f, true);
    }

    private SceneCreature creature(String group, String name, Move move, float height, float laneY, float startX,
            float speed, float range, boolean turns) {
        SceneCreature c = new SceneCreature(pictures.file(path(group, name)), move, height, laneY, startX, speed,
                range, turns);
        creatureLayer.addActor(c);
        return c;
    }

    private static String path(String group, String name) {
        return "games/scenes/" + group + "/" + name + ".png";
    }

    @Override
    protected void sizeChanged() {
        super.sizeChanged();
        plantLayer.setSize(getWidth(), getHeight());
        creatureLayer.setSize(getWidth(), getHeight());
        placePlants();
    }

    /** Plants stand on the bottom, at their part of the width (0 left edge, 1 right edge). */
    private void placePlants() {
        for (Plant plant : plants) {
            float w = plant.picture().getWidth();
            plant.picture().setPosition(plant.atX() * (getWidth() - w), -8f);
        }
    }

    /** Soft light rays from the surface that slowly brighten and fade. */
    private static final class Rays extends Actor {

        private final Texture texture;
        private final Color color;
        private final float[] atX;
        private final float rotation;
        private float time;

        Rays(Texture texture, Color color, float[] atX, float rotation) {
            this.texture = texture;
            this.color = color;
            this.atX = atX;
            this.rotation = rotation;
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float width = getParent().getWidth();
            float height = getParent().getHeight();
            for (int i = 0; i < atX.length; i++) {
                float alpha = color.a * (0.6f + 0.4f * MathUtils.sin(time * 0.5f + i * 1.7f));
                batch.setColor(color.r, color.g, color.b, alpha * parentAlpha);
                float w = 160f + i % 2 * 70f;
                float h = height * 0.95f;
                float x = atX[i] * width + MathUtils.sin(time * 0.3f + i) * 14f - w / 2f;
                batch.draw(texture, x, height - h, w / 2f, h, w, h, 1f, 1f, rotation, 0, 0, texture.getWidth(),
                        texture.getHeight(), false, false);
            }
            batch.setColor(Color.WHITE);
        }
    }

    /** Bubbles rising from the bottom with a little wobble; they start again below the screen. */
    private static final class Bubbles extends Actor {

        private final Texture texture;
        private final float[] atX;
        private final float[] y;
        private final float[] size;
        private final float[] speed;
        private float time;

        Bubbles(Texture texture, int count) {
            this.texture = texture;
            atX = new float[count];
            y = new float[count];
            size = new float[count];
            speed = new float[count];
            for (int i = 0; i < count; i++) {
                float a = (i * GOLDEN) % 1f;
                float b = (i * GOLDEN * GOLDEN * 3f) % 1f;
                atX[i] = 0.02f + a * 0.96f;
                y[i] = b * UiConfig.VIEW_HEIGHT;
                size[i] = 10 + b * 26;
                speed[i] = 28 + a * 40;
            }
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
            float height = getParent() == null ? UiConfig.VIEW_HEIGHT : getParent().getHeight();
            for (int i = 0; i < atX.length; i++) {
                y[i] += speed[i] * delta;
                if (y[i] > height + size[i]) {
                    y[i] = -size[i];
                }
            }
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float width = getParent().getWidth();
            batch.setColor(1f, 1f, 1f, 0.7f * parentAlpha);
            for (int i = 0; i < atX.length; i++) {
                float wobble = MathUtils.sin(time * 1.6f + i) * 6f;
                batch.draw(texture, atX[i] * width + wobble, y[i], size[i], size[i]);
            }
            batch.setColor(Color.WHITE);
        }
    }

    /** Tiny lights that drift slowly and twinkle: plankton in the deep sea, dust in a sunbeam. */
    private static final class Sparkles extends Actor {

        private final Texture texture;
        private final Color color;
        private final float[] atX;
        private final float[] atY;
        private final float minSize;
        private final float maxSize;
        private float time;

        /** {@code fromY} and {@code toY} are parts of the height where the lights stay. */
        Sparkles(Texture texture, Color color, int count, float minSize, float maxSize, float fromY, float toY) {
            this.texture = texture;
            this.color = color;
            this.minSize = minSize;
            this.maxSize = maxSize;
            atX = new float[count];
            atY = new float[count];
            for (int i = 0; i < count; i++) {
                atX[i] = (i * GOLDEN) % 1f;
                atY[i] = fromY + ((i * GOLDEN * GOLDEN * 7f) % 1f) * (toY - fromY);
            }
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float width = getParent().getWidth();
            float height = getParent().getHeight();
            for (int i = 0; i < atX.length; i++) {
                float twinkle = 0.5f + 0.5f * MathUtils.sin(time * (0.8f + (i % 5) * 0.3f) + i);
                float size = minSize + (maxSize - minSize) * twinkle;
                float x = atX[i] * width + MathUtils.sin(time * 0.15f + i) * 30f;
                float y = atY[i] * height + MathUtils.sin(time * 0.2f + i * 2f) * 20f;
                batch.setColor(color.r, color.g, color.b, color.a * twinkle * parentAlpha);
                batch.draw(texture, x - size * 2f, y - size * 2f, size * 4f, size * 4f);
            }
            batch.setColor(Color.WHITE);
        }
    }
}
