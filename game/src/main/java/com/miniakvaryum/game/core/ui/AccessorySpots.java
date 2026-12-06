package com.miniakvaryum.game.core.ui;

import java.util.Map;
import java.util.Set;

/**
 * Where every accessory sits on a fish's head (D-108), shared by the aquarium's accessory layer
 * and the profile's favorite fish (D-111), so both draw the same hat in the same place.
 *
 * <p>Every accessory picture ({@code trophies/items/<id>.png}) is a 256 x 256 square with the thing
 * standing on its bottom edge. It is drawn as a square of {@link Spot#width()} world units whose
 * bottom middle sits at ({@link Spot#x()}, {@link Spot#bottom()}) in head coordinates: the head
 * picture of a fish facing right is 54 x 56 units with (0, 0) at its lower-left corner (the neck is
 * at (0, 28)).
 */
public final class AccessorySpots {

    /** Where an accessory sits on the head (head coordinates) and how wide its picture is drawn. */
    public record Spot(float x, float bottom, float width) {
    }

    private static final Spot DEFAULT_SPOT = new Spot(26f, 32f, 44f);
    private static final Map<String, Spot> SPOTS = Map.ofEntries(
            // Hats sit on top of the head, a little behind the eye.
            Map.entry("acc.hat", new Spot(26f, 32f, 44f)),
            Map.entry("acc.crown", new Spot(26f, 34f, 38f)),
            Map.entry("acc.pirate", new Spot(26f, 30f, 50f)),
            Map.entry("acc.captain", new Spot(28f, 30f, 46f)),
            Map.entry("acc.wizard", new Spot(24f, 31f, 54f)),
            Map.entry("acc.santa", new Spot(24f, 29f, 52f)),
            Map.entry("acc.musketeer", new Spot(26f, 30f, 50f)),
            Map.entry("acc.detective", new Spot(28f, 30f, 46f)),
            Map.entry("acc.straw", new Spot(26f, 29f, 54f)),
            Map.entry("acc.beret", new Spot(26f, 34f, 42f)),
            Map.entry("acc.party", new Spot(26f, 39f, 34f)),
            // Over the eye, with the temple arm reaching back.
            Map.entry("acc.glasses", new Spot(21f, 20f, 46f)),
            // Under the chin, and around the neck.
            Map.entry("acc.bow", new Spot(14f, -2f, 26f)),
            // The scarf wraps the neck, where head and body meet, like a collar.
            Map.entry("acc.scarf", new Spot(2f, -6f, 56f)));

    /** Accessories drawn under the head and over the body. */
    private static final Set<String> UNDER_HEAD = Set.of("acc.scarf");

    private AccessorySpots() {
    }

    /** Where this accessory sits on the head. */
    public static Spot spotOf(String accessoryId) {
        return SPOTS.getOrDefault(accessoryId, DEFAULT_SPOT);
    }

    /** True for accessories drawn between the body and the head (the scarf). */
    public static boolean underHead(String accessoryId) {
        return UNDER_HEAD.contains(accessoryId);
    }

    /** The picture of an accessory. */
    public static String picturePath(String accessoryId) {
        return "trophies/items/" + accessoryId + ".png";
    }
}
