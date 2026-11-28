package com.miniakvaryum.domain.feature.games.difference;

import java.util.List;

/**
 * What the scenes of "Spot the difference" are made of: three backgrounds with the places where
 * things fit, and 24 sea creatures and decorations. All sizes are in scene units; a scene is
 * {@link #WIDTH} x {@link #HEIGHT} with (0, 0) at the bottom left. The names are the picture
 * files {@code assets/games/difference/diff-<name>.png}.
 */
public record DifferenceContent(List<Background> backgrounds, List<Item> items) {

    public static final float WIDTH = 600f;
    public static final float HEIGHT = 400f;

    /** Where an item can stand. */
    public enum Place {
        /** Swims or floats in the water; its position is its center. */
        WATER,
        /** Stands on the ground; its position is the middle of its bottom edge. */
        FLOOR
    }

    /**
     * @param aspect    width divided by height of the picture
     * @param height    normal height in scene units
     * @param small     a small part (bubble, shell, starfish): only in Hard
     * @param colorable its color can be changed for a difference (colorful animals)
     * @param turns     it can look the other way for a difference (seen from the side)
     */
    public record Item(String name, Place place, float aspect, float height, boolean small, boolean colorable,
            boolean turns) {
    }

    /** An area of a background where items of one kind fit, filled in a grid. */
    public record Area(Place place, float x0, float y0, float x1, float y1, float stepX, float stepY) {
    }

    /** @param name picture {@code assets/games/difference/diff-bg-<name>.jpg} */
    public record Background(String name, List<Area> areas) {
    }

    public static DifferenceContent defaults() {
        Place w = Place.WATER;
        Place f = Place.FLOOR;
        List<Item> items = List.of(
                new Item("clownfish", w, 1.35f, 50, false, true, true),
                new Item("bluetang", w, 1.43f, 48, false, true, true),
                new Item("butterflyfish", w, 1.15f, 54, false, true, true),
                new Item("pufferfish", w, 1.20f, 52, false, true, true),
                new Item("angelfish", w, 1.19f, 56, false, true, true),
                new Item("greenfish", w, 1.37f, 46, false, true, true),
                new Item("stingray", w, 1.14f, 54, false, true, false),
                new Item("dolphin", w, 0.88f, 70, false, false, true),
                new Item("turtle", w, 1.29f, 56, false, true, true),
                new Item("seahorse", w, 0.67f, 66, false, true, true),
                new Item("jellyfish", w, 0.72f, 66, false, true, false),
                new Item("bubbles", w, 0.82f, 34, true, false, false),
                new Item("snail", f, 1.14f, 38, false, true, true),
                new Item("urchin", f, 1.06f, 40, false, true, false),
                new Item("lobster", f, 0.81f, 52, false, true, false),
                new Item("shrimp", f, 0.92f, 40, false, true, true),
                new Item("octopus", f, 1.04f, 54, false, true, false),
                new Item("crab", f, 1.29f, 40, false, true, false),
                new Item("chest", f, 1.14f, 50, false, false, true),
                new Item("anchor", f, 0.86f, 62, false, false, true),
                new Item("coral", f, 0.84f, 66, false, true, false),
                new Item("seaweed", f, 0.81f, 74, false, true, false),
                new Item("starfish", f, 1.02f, 26, true, true, false),
                new Item("shell", f, 1.18f, 24, true, true, false));
        List<Background> backgrounds = List.of(
                new Background("reef", List.of(
                        new Area(w, 130, 140, 470, 350, 68, 62),
                        new Area(f, 140, 20, 460, 50, 64, 28))),
                new Background("ship", List.of(
                        new Area(w, 40, 140, 560, 175, 66, 40),
                        new Area(w, 40, 240, 100, 360, 60, 60),
                        new Area(w, 470, 240, 560, 350, 60, 55),
                        new Area(f, 40, 20, 560, 70, 66, 40))),
                new Background("kelp", List.of(
                        new Area(w, 120, 160, 460, 350, 68, 62),
                        new Area(f, 110, 20, 470, 75, 64, 40))));
        return new DifferenceContent(backgrounds, items);
    }
}
