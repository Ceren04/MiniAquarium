package com.miniakvaryum.game.feature.aquarium;

import com.miniakvaryum.domain.core.util.RandomSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * All bubbles that are rising through the water right now, and the rules of how they rise. It uses no libGDX class,
 * so it can be unit tested without a window (see {@code BubbleFieldTest}).
 *
 * <p>Bubbles are pure decoration: nothing in the game rules depends on them and they are never saved. That is why
 * they live in the game module and use their own random source (see {@code UiContext.decorationRandom()}), separate
 * from the game rules' one: a visual effect must never change what the fish decide.
 *
 * <p>A bubble rises at its own speed (bigger ones are faster), sways sideways while it rises, fades in when it
 * appears and fades out near the water surface, where it is removed.
 */
final class BubbleField {

    /** Most bubbles alive at once, so a child who taps fast cannot slow the game down. */
    static final int MAX_BUBBLES = 60;

    static final double FADE_IN_SECONDS = 0.25;
    static final double FADE_OUT_UNITS = 70;
    static final double SWAY_RAMP_SECONDS = 0.5;

    private static final double BASE_RISE_SPEED = 38;
    private static final double RISE_SPEED_RANDOM = 22;
    private static final double RISE_SPEED_PER_SIZE_RANK = 3;
    private static final double MIN_SWAY_UNITS = 5;
    private static final double MAX_SWAY_UNITS = 12;
    private static final double MIN_SWAY_HZ = 0.4;
    private static final double MAX_SWAY_HZ = 0.8;
    private static final double MIN_SCALE = 0.9;
    private static final double MAX_SCALE = 1.1;

    private final RandomSource random;
    private final double ceilingY;
    private final int variantCount;
    private final List<Bubble> bubbles = new ArrayList<>();
    private final List<Bubble> readOnlyBubbles = Collections.unmodifiableList(bubbles);

    /**
     * @param random       source of the random speed, sway and size of new bubbles
     * @param ceilingY     the water surface; a bubble that reaches it is removed
     * @param variantCount how many bubble pictures exist; variant 0 is the biggest, the last the smallest
     */
    BubbleField(RandomSource random, double ceilingY, int variantCount) {
        if (variantCount <= 0) {
            throw new IllegalArgumentException("variantCount must be positive: " + variantCount);
        }
        this.random = random;
        this.ceilingY = ceilingY;
        this.variantCount = variantCount;
    }

    int variantCount() {
        return variantCount;
    }

    /** The bubbles to draw, in the order they were created. */
    List<Bubble> bubbles() {
        return readOnlyBubbles;
    }

    /**
     * Creates a bubble at the given place.
     *
     * @return false if there are already {@link #MAX_BUBBLES} bubbles, or the place is above the surface
     */
    boolean spawn(double x, double y, int variant) {
        if (bubbles.size() >= MAX_BUBBLES || y >= ceilingY) {
            return false;
        }
        int safeVariant = Math.max(0, Math.min(variantCount - 1, variant));
        int sizeRank = variantCount - 1 - safeVariant; // 0 for the smallest picture
        double riseSpeed = BASE_RISE_SPEED + random.nextDouble() * RISE_SPEED_RANDOM
                + sizeRank * RISE_SPEED_PER_SIZE_RANK;
        bubbles.add(new Bubble(x, y, safeVariant, riseSpeed,
                between(MIN_SWAY_UNITS, MAX_SWAY_UNITS), between(MIN_SWAY_HZ, MAX_SWAY_HZ),
                random.nextDouble() * 2 * Math.PI, between(MIN_SCALE, MAX_SCALE), ceilingY));
        return true;
    }

    /** Moves every bubble up and removes the ones that reached the surface. */
    void update(double deltaSeconds) {
        for (Bubble bubble : bubbles) {
            bubble.advance(deltaSeconds);
        }
        bubbles.removeIf(bubble -> bubble.y() >= ceilingY);
    }

    /** A random number in [min, max). */
    double between(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }

    /** One rising bubble. Everybody may read it; only the field moves it. */
    static final class Bubble {

        private final double startX;
        private double y;
        private double ageS;
        private final int variant;
        private final double riseSpeed;
        private final double swayUnits;
        private final double swayHz;
        private final double swayPhase;
        private final double scale;
        private final double ceilingY;

        private Bubble(double startX, double y, int variant, double riseSpeed, double swayUnits, double swayHz,
                double swayPhase, double scale, double ceilingY) {
            this.startX = startX;
            this.y = y;
            this.variant = variant;
            this.riseSpeed = riseSpeed;
            this.swayUnits = swayUnits;
            this.swayHz = swayHz;
            this.swayPhase = swayPhase;
            this.scale = scale;
            this.ceilingY = ceilingY;
        }

        private void advance(double deltaSeconds) {
            ageS += deltaSeconds;
            y += riseSpeed * deltaSeconds;
        }

        /** Center x: the start x plus a sideways sway that grows in during the first half second. */
        double x() {
            double ramp = Math.min(1.0, ageS / SWAY_RAMP_SECONDS);
            return startX + swayUnits * ramp * Math.sin(2 * Math.PI * swayHz * ageS + swayPhase);
        }

        double y() {
            return y;
        }

        /** Index of the picture; 0 is the biggest. */
        int variant() {
            return variant;
        }

        /** Small random size factor around 1, so two bubbles with the same picture are not identical. */
        double scale() {
            return scale;
        }

        double ageS() {
            return ageS;
        }

        /** 0 when it appears and near the surface, 1 in open water. */
        double alpha() {
            double in = Math.min(1.0, ageS / FADE_IN_SECONDS);
            double out = Math.max(0.0, Math.min(1.0, (ceilingY - y) / FADE_OUT_UNITS));
            return in * out;
        }
    }
}
