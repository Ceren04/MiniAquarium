package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.ShapeTextures.Tip;
import java.util.HashMap;
import java.util.Map;

/**
 * The images of the aquarium. Each one is a placeholder drawn in code, unless a file with the
 * given name exists in the assets folder; then the file is used.
 *
 * <pre>
 *   image         size (world units)       placeholder              file
 *   fish model    fits 150 x 96 (level 1)   orange ellipse           assets/fish/models/NN-name.png (FishModels)
 *   pellet        ~16-27                    colored circle           assets/pellets/pellet_<color>_<shape>.png (12 files)
 *   bubble        ~15-50                    light blue circle        assets/bubbles/bubble_0..8.png (0 = biggest)
 *   background    1280 x 720 (stretched)    water + sand rectangles  assets/background.png
 *   skin arrows   18 x 22                   drawn in code            (none)
 * </pre>
 * Every fish model is one finished picture of a fish facing RIGHT; facing left is done by mirroring
 * (D-093). A model is loaded the first time a fish of that type is drawn.
 */
final class AquariumTextures {

    static final Color WATER = new Color(0.55f, 0.80f, 0.95f, 1f);
    static final Color SAND = new Color(0.87f, 0.77f, 0.55f, 1f);

    /** Color of a fish model whose picture is missing. */
    private static final Color FISH = new Color(1.00f, 0.60f, 0.15f, 1f);
    private static final Color ARROW = new Color(0.10f, 0.32f, 0.55f, 1f);
    static final int ARROW_WIDTH = 18;
    static final int ARROW_HEIGHT = 22;
    private static final int BUBBLE_COUNT = 9;
    private static final Color BUBBLE = new Color(0.75f, 0.90f, 1.00f, 0.45f);

    /** Files of the pellet pictures, 4 colors x 3 shapes. A pellet picks one of them (see PelletVariants). */
    private static final String[] PELLET_FILES = {
        "red_ball", "red_stick", "red_flake",
        "yellow_ball", "yellow_stick", "yellow_flake",
        "green_ball", "green_stick", "green_flake",
        "blue_ball", "blue_stick", "blue_flake",
    };
    private static final Color[] PELLET_COLORS = {
        new Color(0.90f, 0.25f, 0.20f, 1f), new Color(0.98f, 0.70f, 0.15f, 1f),
        new Color(0.40f, 0.70f, 0.25f, 1f), new Color(0.20f, 0.45f, 0.85f, 1f),
    };

    private final ShapeTextures shapes;
    /** The fish models by type, loaded the first time a fish of that type is drawn. */
    private final Map<Integer, Texture> models = new HashMap<>();
    /** The arrows of the skin row on the fish card. */
    final Texture arrowLeft;
    final Texture arrowRight;
    /** Bubble pictures from the biggest (0) to the smallest (8); see BubbleField. */
    final Texture[] bubbles;

    /** Null when assets/background.png is missing; the feature then draws plain water and sand. */
    final Texture background;
    final Texture[] pellets;

    AquariumTextures(ShapeTextures shapes) {
        this.shapes = shapes;
        arrowLeft = shapes.triangle(ARROW_WIDTH, ARROW_HEIGHT, ARROW, Tip.LEFT);
        arrowRight = shapes.triangle(ARROW_WIDTH, ARROW_HEIGHT, ARROW, Tip.RIGHT);
        background = shapes.fileOr("background.png", () -> null);
        bubbles = new Texture[BUBBLE_COUNT];
        for (int i = 0; i < bubbles.length; i++) {
            int size = 90 - 7 * i; // placeholder: bigger circle for the lower index, like the real pictures
            bubbles[i] = shapes.fileOr("bubbles/bubble_" + i + ".png", () -> shapes.circle(size, BUBBLE));
        }
        pellets = new Texture[PELLET_FILES.length];
        for (int i = 0; i < pellets.length; i++) {
            Color placeholderColor = PELLET_COLORS[i / 3];
            pellets[i] = shapes.fileOr("pellets/pellet_" + PELLET_FILES[i] + ".png",
                    () -> shapes.circle(12, placeholderColor));
        }
    }

    /**
     * The picture of a fish type (D-093); a type without a picture shows type 1 (see
     * {@link FishModels#shownType}). The big pictures stay smooth when drawn small (mipmaps).
     */
    Texture model(int type) {
        int shown = FishModels.shownType(type);
        return models.computeIfAbsent(shown, t -> shapes.smoothFileOr(FishModels.path(t),
                () -> shapes.ellipse((int) FishModels.MAX_WIDTH, (int) (FishModels.MAX_HEIGHT * 0.7f), FISH)));
    }
}
