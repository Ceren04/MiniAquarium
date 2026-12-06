package com.miniakvaryum.game.feature.aquarium;

import java.util.List;

/**
 * The fish models (skins) of the aquarium and the math around them (D-093). A fish's
 * {@code fishType} is a number from 1: type 1 is the first picture of the list, type 2 the second,
 * and so on. Every model is one finished picture of a fish facing right in {@code assets/fish/models/}.
 *
 * <p>Adding a model: put the picture into that folder and add its name at the END of {@link #FILES}
 * (the numbers are saved, so never reorder or remove a name; replacing a picture with another one is
 * fine). It uses no libGDX class, so it can be unit tested without a window (see {@code FishModelsTest}).
 */
final class FishModels {

    /** File names without ".png", in type order (index 0 = type 1). */
    static final List<String> FILES = List.of(
            "01-clown",
            "02-blue-tang",
            "03-yellow-tang",
            "04-pink",
            "05-striped",
            "06-wrasse",
            "07-round-blue",
            "08-round-lilac",
            "09-round-mint",
            "10-round-peach",
            "11-round-red",
            "12-round-yellow");

    /** The box a fish model is fitted into at level 1, in world units (the old fish was 156 x 80). */
    static final float MAX_WIDTH = 150f;
    static final float MAX_HEIGHT = 96f;

    /** The drawn size of a model, in world units. */
    record Size(float width, float height) {
    }

    private FishModels() {
    }

    /** How many models there are. */
    static int count() {
        return FILES.size();
    }

    /** The type that is drawn for this type: itself, or 1 for a type without a picture. */
    static int shownType(int type) {
        return type >= 1 && type <= count() ? type : 1;
    }

    /** The picture of a type, below the assets folder. */
    static String path(int type) {
        return "fish/models/" + FILES.get(shownType(type) - 1) + ".png";
    }

    /** The type the right arrow chooses: the next one, after the last one the first. */
    static int next(int type) {
        return shownType(type) % count() + 1;
    }

    /** The type the left arrow chooses: the one before, before the first one the last. */
    static int previous(int type) {
        int shown = shownType(type);
        return shown == 1 ? count() : shown - 1;
    }

    /** Fits a picture of the given pixel size into the fish box, keeping its proportions. */
    static Size fit(float pixelWidth, float pixelHeight) {
        if (pixelWidth <= 0 || pixelHeight <= 0) {
            return new Size(MAX_WIDTH, MAX_HEIGHT);
        }
        float scale = Math.min(MAX_WIDTH / pixelWidth, MAX_HEIGHT / pixelHeight);
        return new Size(pixelWidth * scale, pixelHeight * scale);
    }
}
