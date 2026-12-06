package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.ShapeTextures.Tip;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The images of the aquarium. Each one is a placeholder drawn in code, unless a file with the
 * given name exists in the assets folder; then the file is used.
 *
 * <p><b>Sizes are in world units and are fixed here.</b> A file may have any pixel size as long
 * as it has the same aspect ratio: {@code FishActor} stretches every part to the size below.
 * So an artist can export at 2x for sharper art without moving any part or pivot.
 *
 * <pre>
 *   part          size       placeholder             file
 *   body          120 x 80   orange ellipse          assets/fish/body.png
 *   head           54 x 56   darker orange ellipse   assets/fish/head.png
 *   tail           48 x 56   triangle, tip right     assets/fish/tail.png
 *   pectoral fin   38 x 24   triangle, tip left      assets/fish/pectoral_fin.png
 *   pellet         ~16-27     colored circle          assets/pellets/pellet_<color>_<shape>.png (12 files)
 *   bubble         ~15-50     light blue circle       assets/bubbles/bubble_0..8.png (0 = biggest)
 *   background     1280 x 720 (drawn stretched)  none (water + sand rectangles)  assets/background.png
 * </pre>
 * All fish images are drawn for a fish that faces RIGHT; facing left is done by mirroring.
 *
 * <p>Fish types (D-093): each fish has a {@code FishType}. A type can have its own four pictures in
 * {@code assets/fish/<type>/} (for example {@code assets/fish/blue/body.png}, same sizes and joints as
 * below); a part without its own file is the clown fish picture above in the type's color, see
 * {@link #lookOf}. The clown fish uses the pictures directly in {@code assets/fish/}.
 *
 * <p>Art notes: the tail joins the body at the middle of its RIGHT edge; the pectoral fin joins
 * the body at the middle of its RIGHT edge and points back (left). The head is the front of the
 * fish (snout, jaw, ONE eye, mouth). Its top and bottom edges start exactly on the body's outline and it tapers like a real
 * fish head; its left edge is a curved gill cover that overlaps the body from x = +16 on.
 * The tail is drawn BEHIND the body: its right edge (the joint and pivot) is tucked under the body's rear
 * end, so the body hides the joint while the tail moves.
 */
final class AquariumTextures {

    static final Color WATER = new Color(0.55f, 0.80f, 0.95f, 1f);
    static final Color SAND = new Color(0.87f, 0.77f, 0.55f, 1f);

    // Size of each fish part in world units.
    static final int BODY_WIDTH = 120;
    static final int BODY_HEIGHT = 80; // 64 for the body itself + room for the big dorsal and belly fins
    static final int HEAD_WIDTH = 54;
    static final int HEAD_HEIGHT = 56;
    static final int TAIL_WIDTH = 48;
    static final int TAIL_HEIGHT = 56;
    static final int PECTORAL_FIN_WIDTH = 38;
    static final int PECTORAL_FIN_HEIGHT = 24;

    private static final Color BODY = new Color(1.00f, 0.60f, 0.15f, 1f);
    private static final Color HEAD = new Color(0.90f, 0.45f, 0.10f, 1f);
    private static final Color TAIL = new Color(0.95f, 0.50f, 0.10f, 1f);
    // Darker than the body, because the pectoral fin is drawn in front of it.
    private static final Color PECTORAL_FIN = new Color(0.80f, 0.35f, 0.08f, 1f);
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
    /** The pictures of each fish type, loaded the first time a fish of that type is drawn. */
    private final Map<FishType, FishLook> looks = new EnumMap<>(FishType.class);
    /** Bubble pictures from the biggest (0) to the smallest (8); see BubbleField. */
    final Texture[] bubbles;

    /** Null when assets/background.png is missing; the feature then draws plain water and sand. */
    final Texture background;
    final Texture[] pellets;

    AquariumTextures(ShapeTextures shapes) {
        this.shapes = shapes;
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
     * The pictures of a fish type (D-093). A type uses its own files in {@code assets/fish/<type>/}
     * (for example {@code fish/blue/body.png}) where they exist; a missing part is the clown fish
     * picture of {@code assets/fish/} turned to the type's color ({@link FishColors}); without that
     * too, a plain shape in the type's color.
     */
    FishLook lookOf(FishType type) {
        return looks.computeIfAbsent(type, this::load);
    }

    private FishLook load(FishType type) {
        float shift = FishColors.hueShiftOf(type);
        return new FishLook(
                part(type, "body.png", shift, () -> shapes.ellipse(BODY_WIDTH, BODY_HEIGHT, tinted(BODY, shift))),
                part(type, "head.png", shift, () -> shapes.ellipse(HEAD_WIDTH, HEAD_HEIGHT, tinted(HEAD, shift))),
                part(type, "tail.png", shift,
                        () -> shapes.triangle(TAIL_WIDTH, TAIL_HEIGHT, tinted(TAIL, shift), Tip.RIGHT)),
                part(type, "pectoral_fin.png", shift, () -> shapes.triangle(PECTORAL_FIN_WIDTH, PECTORAL_FIN_HEIGHT,
                        tinted(PECTORAL_FIN, shift), Tip.LEFT)));
    }

    private Texture part(FishType type, String file, float shift, Supplier<Texture> shape) {
        String own = "fish/" + type.name().toLowerCase(Locale.ROOT) + "/" + file;
        String clown = "fish/" + file;
        return shapes.fileOr(own, () -> shift == 0f
                ? shapes.fileOr(clown, shape)
                : shapes.recoloredFileOr(clown, pixel -> FishColors.shiftHue(pixel, shift), shape));
    }

    private static Color tinted(Color color, float shift) {
        return new Color(FishColors.shiftHue(Color.rgba8888(color), shift));
    }
}
