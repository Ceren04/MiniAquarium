package com.miniakvaryum.game.feature.aquarium;

import com.miniakvaryum.domain.feature.mood.api.Mood;

/**
 * The pure math of the fish info card (D-097): which fish a tap hits, where the card goes and how
 * its bars look. It uses no libGDX class, so it can be unit tested without a window (see
 * {@code FishInfoMathTest}).
 */
final class FishInfoMath {

    // The drawn fish around its body center for a fish facing right, at size 1 (see FishActor): the
    // tail ends at -86, the head at +70, the fins reach about 40 up and down.
    private static final double BACK = 86;
    private static final double FRONT = 70;
    private static final double HALF_HEIGHT = 40;

    /** Space between the fish and the card, and between the card and the edges. */
    static final float GAP = 12f;

    /** Where the card's lower-left corner goes. */
    record Spot(float x, float y) {
    }

    private FishInfoMath() {
    }

    /**
     * Does a tap at (tapX, tapY) hit the fish drawn at (fishX, fishY)?
     *
     * @param facing +1 facing right, -1 facing left
     * @param size   the drawn size of the fish (1.0, 1.2, 1.4 by level)
     */
    static boolean hits(double fishX, double fishY, int facing, double size, double tapX, double tapY) {
        double forward = (tapX - fishX) * (facing < 0 ? -1 : 1);
        double up = tapY - fishY;
        return forward >= -BACK * size && forward <= FRONT * size && Math.abs(up) <= HALF_HEIGHT * size;
    }

    /**
     * Places a card of the given size centered above the fish. If it would reach above {@code topY} (the
     * top bar floats there) it goes below the fish instead; it always stays inside the world's width and
     * above {@code bottomY}.
     */
    static Spot place(double fishX, double fishY, double size, float width, float height, double worldWidth,
            double topY, double bottomY) {
        double x = fishX - width / 2.0;
        x = Math.max(GAP, Math.min(worldWidth - GAP - width, x));
        double above = fishY + HALF_HEIGHT * size + GAP;
        double y = above + height <= topY ? above : fishY - HALF_HEIGHT * size - GAP - height;
        y = Math.max(bottomY, Math.min(topY - height, y));
        return new Spot((float) x, (float) y);
    }

    /** How a bar is colored: green, yellow or red. */
    enum Tone { GOOD, OK, BAD }

    /** A part between 0 and 1 as a whole percentage (rounded, 0 to 100). */
    static int percent(double ratio) {
        return (int) Math.round(Math.max(0, Math.min(1, ratio)) * 100);
    }

    /** The mood bar's color follows the mood word. */
    static Tone moodTone(Mood mood) {
        return switch (mood) {
            case HAPPY -> Tone.GOOD;
            case NORMAL -> Tone.OK;
            case UNHAPPY -> Tone.BAD;
        };
    }

    /**
     * The mood score a fish would have if this cause (hunger, or the dirt's share) were the only one,
     * rounded down like {@code MoodService.moodScore}. The card colors a cause by the mood word of
     * this score, so green means "alone it still leaves the fish happy" and red "alone it makes the
     * fish unhappy", whatever thresholds the mood config has.
     */
    static int aloneScore(double part) {
        return (int) Math.floor(100 * (1 - Math.max(0, Math.min(1, part))) + 1e-9);
    }
}
