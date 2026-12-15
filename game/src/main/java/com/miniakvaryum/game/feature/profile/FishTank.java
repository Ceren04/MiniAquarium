package com.miniakvaryum.game.feature.profile;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import java.util.ArrayList;
import java.util.List;

/**
 * The small aquarium of "My favorite fish" (D-132): the glass tank picture, plants and corals
 * of the game that sway softly on its sand, bubbles that rise, and the favorite fish swimming
 * in the water between them. Every picture is an existing one of the game; the tank is
 * {@code assets/profile/fish-tank.png}. Without the tank file the plain water box of before.
 */
final class FishTank extends Group {

    static final String TANK = "profile/fish-tank.png";

    /** Plants and corals: picture, left edge and height as shares of the tank, swing in degrees. */
    private static final Plant[] PLANTS = {
        new Plant("trophies/items/deco.plant.png", 0.035f, 0.52f, 3.5f),
        new Plant("games/scenes/smart/coral-pink.png", 0.15f, 0.40f, 2f),
        new Plant("trophies/items/deco.shell.png", 0.62f, 0.20f, 0f),
        new Plant("trophies/items/deco.fancoral.png", 0.77f, 0.44f, 2.5f),
        new Plant("games/difference/diff-seaweed.png", 0.885f, 0.50f, 4f),
    };
    private static final String[] BUBBLES = {
        "bubbles/bubble_0.png", "bubbles/bubble_1.png", "bubbles/bubble_2.png",
    };
    /** Where bubbles start (share of the width), how big they are and how fast they rise. */
    private static final float[] BUBBLE_X = {0.09f, 0.11f, 0.83f, 0.93f, 0.50f};
    private static final float[] BUBBLE_SIZE = {15f, 10f, 13f, 9f, 12f};
    private static final float[] BUBBLE_SPEED = {26f, 34f, 22f, 30f, 18f};

    // The water inside the tank picture, as shares of its size (glass rim, water line, sand).
    private static final float WATER_LEFT = 0.04f;
    private static final float WATER_RIGHT = 0.04f;
    private static final float WATER_TOP = 0.17f;
    private static final float SAND_TOP = 0.20f;
    private static final Color WATER = new Color(0.55f, 0.80f, 0.95f, 1f);

    /** The pictures, loaded once per screen (the tank is rebuilt whenever a fish is picked). */
    static final class Pictures {
        final Texture tank;
        final Texture[] plants = new Texture[PLANTS.length];
        final Texture[] bubbles = new Texture[BUBBLES.length];

        Pictures(ShapeTextures shapes) {
            tank = shapes.smoothFileOr(TANK, () -> null);
            for (int i = 0; i < PLANTS.length; i++) {
                plants[i] = shapes.smoothFileOr(PLANTS[i].path, () -> null);
            }
            for (int i = 0; i < BUBBLES.length; i++) {
                bubbles[i] = shapes.smoothFileOr(BUBBLES[i], () -> shapes.circle(16, Color.WHITE));
            }
        }
    }

    private record Plant(String path, float left, float height, float swing) {
    }

    private final List<Image> swaying = new ArrayList<>();
    private final List<Float> swings = new ArrayList<>();
    private final List<Image> bubbles = new ArrayList<>();
    private final float sandY;
    private final float waterTop;
    private float time;

    /**
     * @param fish the swimming fish, or null without a fish; it gets the water's size
     */
    FishTank(Pictures pictures, ShapeTextures shapes, float width, float height, Actor fish) {
        setSize(width, height);
        setTouchable(Touchable.disabled);
        sandY = height * SAND_TOP;
        waterTop = height * (1f - WATER_TOP);
        if (pictures.tank == null) {
            addActor(new Image(shapes.rect(4, 4, WATER)));
            getChildren().peek().setSize(width, height);
        } else {
            Image tank = new Image(pictures.tank);
            tank.setScaling(Scaling.stretch);
            tank.setSize(width, height);
            addActor(tank);
        }
        for (int i = 0; i < PLANTS.length; i++) {
            Texture texture = pictures.plants[i];
            if (texture == null) {
                continue;
            }
            Plant plant = PLANTS[i];
            float h = height * plant.height;
            float w = h * texture.getWidth() / texture.getHeight();
            Image image = new Image(texture);
            image.setBounds(width * plant.left, sandY - h * 0.12f, w, h);
            // Sway around the foot, like a plant in a little current.
            image.setOrigin(w / 2f, 0f);
            addActor(image);
            swaying.add(image);
            swings.add(plant.swing);
        }
        for (int i = 0; i < BUBBLE_X.length; i++) {
            Image bubble = new Image(pictures.bubbles[i % pictures.bubbles.length]);
            bubble.setSize(BUBBLE_SIZE[i], BUBBLE_SIZE[i]);
            bubble.setColor(1f, 1f, 1f, 0.85f);
            // Start at different heights so they do not rise in a row.
            bubble.setPosition(width * BUBBLE_X[i], sandY + (waterTop - sandY) * ((i * 0.618f) % 1f));
            addActor(bubble);
            bubbles.add(bubble);
        }
        if (fish != null) {
            float left = width * WATER_LEFT;
            fish.setBounds(left, sandY, width - left - width * WATER_RIGHT, waterTop - sandY);
            addActor(fish);
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
        for (int i = 0; i < swaying.size(); i++) {
            swaying.get(i).setRotation(MathUtils.sin(time * 1.3f + i * 1.7f) * swings.get(i));
        }
        for (int i = 0; i < bubbles.size(); i++) {
            Image bubble = bubbles.get(i);
            float y = bubble.getY() + BUBBLE_SPEED[i] * delta;
            if (y + bubble.getHeight() > waterTop) {
                y = sandY;
            }
            float x = getWidth() * BUBBLE_X[i] + MathUtils.sin(time * 2.2f + i) * 3f;
            bubble.setPosition(x, y);
        }
    }
}
