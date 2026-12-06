package com.miniakvaryum.game.feature.aquarium;

import com.miniakvaryum.domain.feature.aquarium.api.fish.ActionType;
import com.miniakvaryum.domain.feature.mood.api.Mood;

/**
 * The pure math of the fish animation (one picture per fish, D-093). It uses no libGDX class, so it can be unit tested
 * without a window (see {@code FishAnimationMathTest}).
 *
 * <p>The animation is driven by a <b>phase</b> in radians (0 up to 2 PI) instead of by a running
 * time. The actor advances the phase every frame with the current frequency. Because only the
 * phase is stored, a change of frequency (IDLE to DASH) changes the <i>speed</i> of the swing
 * but never makes the pose jump.
 */
final class FishAnimationMath {

    private static final double TWO_PI = 2 * Math.PI;

    /** How far a fish model turns back and forth while it swims, in degrees. */
    private static final double WOBBLE_DEG = 4.0;
    /** How much a fish model squashes and stretches while it swims (0.03 = 3 percent). */
    private static final double STRETCH = 0.03;

    /**
     * The whole fish tilts up or down toward where it swims, at most this far. A cartoon fish that swims
     * straight up at 25 degrees still reads as "going up", and a larger tilt would look like it is falling over.
     */
    static final float MAX_BODY_PITCH_DEG = 25f;

    /** Size of a fish per level (index 0 = level 1). */
    private static final float[] LEVEL_SCALE = {1.0f, 1.2f, 1.4f};
    /** How fast the drawn size follows a new level, in scale units per second. */
    private static final float GROW_SPEED_PER_S = 0.25f;
    /** How fast the color strength follows a new mood, per second. */
    private static final float FADE_SPEED_PER_S = 0.5f;

    private FishAnimationMath() {
    }

    /** Returns the size of a fish of this level: 1.0, 1.2 or 1.4 (levels outside 1..3 are clamped). */
    static float levelScale(int level) {
        int index = Math.max(1, Math.min(LEVEL_SCALE.length, level)) - 1;
        return LEVEL_SCALE[index];
    }

    /**
     * Moves the drawn size one frame toward the size of the level, so a fish grows smoothly
     * (0.2 takes 0.8 s) instead of jumping. It never overshoots.
     */
    static float growToward(float current, float target, float deltaSeconds) {
        return moveToward(current, target, GROW_SPEED_PER_S * deltaSeconds);
    }

    /**
     * How strong the colors of a fish are: a happy fish is fully colored, a normal one a little
     * paler, an unhappy one clearly pale (the water shows through).
     */
    static float moodAlpha(Mood mood) {
        return switch (mood) {
            case HAPPY -> 1.0f;
            case NORMAL -> 0.85f;
            case UNHAPPY -> 0.55f;
        };
    }

    /** Moves the color strength one frame toward the mood's value (0.45 takes 0.9 s), never past it. */
    static float fadeToward(float current, float target, float deltaSeconds) {
        return moveToward(current, target, FADE_SPEED_PER_S * deltaSeconds);
    }

    private static float moveToward(float current, float target, float step) {
        if (Math.abs(target - current) <= step) {
            return target;
        }
        return current + Math.signum(target - current) * step;
    }

    /** Returns how often tail and pectoral fin swing per second for the given action. */
    static float swimFrequencyHz(ActionType action) {
        return switch (action) {
            case IDLE -> 0.8f;
            case SLOW_MOVE -> 1.5f;
            case DASH -> 3.0f;
            case EAT -> 1.0f;
        };
    }

    /**
     * Returns the phase after {@code deltaSeconds} of swimming at {@code frequencyHz}, wrapped
     * into [0, 2 PI) so the number never grows and never loses float precision.
     */
    static float advancePhase(float phaseRad, float frequencyHz, float deltaSeconds) {
        double next = (phaseRad + TWO_PI * frequencyHz * deltaSeconds) % TWO_PI;
        return (float) (next < 0 ? next + TWO_PI : next);
    }

    /**
     * Returns how far the fish picture turns around its center while swimming: {@code 4 * sin(phase)}
     * degrees. A fish model is one picture (D-093), so this small turn stands for the tail beat.
     */
    static float modelWobbleDeg(float phaseRad) {
        return (float) (WOBBLE_DEG * Math.sin(phaseRad));
    }

    /**
     * Returns the horizontal scale of the fish picture while swimming, between 0.97 and 1.03; the
     * actor uses {@code 2 - stretch} vertically, so the picture keeps its area. It pulses twice per
     * swing, once at each end of the wobble, like a tail that is beating.
     */
    static float modelStretch(float phaseRad) {
        return (float) (1 + STRETCH * Math.sin(2 * phaseRad));
    }

    /**
     * Returns how far the whole fish tilts for the direction it is swimming, in degrees; positive means the
     * front of the fish goes up. It is measured in the fish's <b>own</b> frame (forward = the way it faces), so it
     * is the same for a fish facing left. A fish that does not move gives 0.
     */
    static float bodyPitchToward(int facing, double velocityX, double velocityY) {
        double forward = Math.max(velocityX * facing, 0);
        double degrees = Math.toDegrees(Math.atan2(velocityY, forward));
        return (float) Math.max(-MAX_BODY_PITCH_DEG, Math.min(MAX_BODY_PITCH_DEG, degrees));
    }

    /**
     * Moves {@code current} toward {@code target} by exponential smoothing. The result does not depend on
     * the frame rate: two steps of dt/2 give the same value as one step of dt.
     *
     * @param ratePerSecond how fast it follows; the remaining distance shrinks by a factor e every
     *                      1/rate seconds
     */
    static float approach(float current, float target, float ratePerSecond, float deltaSeconds) {
        double share = 1 - Math.exp(-ratePerSecond * deltaSeconds);
        return (float) (current + (target - current) * share);
    }

    /**
     * Returns a start phase in [0, 2 PI) taken from a fish id, so that fish do not all sway in step.
     * The same id always gives the same phase. It uses no random numbers.
     *
     * <p>Ids like "fish-1", "fish-2" have neighbouring hash codes, so the hash is first multiplied by the
     * golden-ratio constant (Fibonacci hashing), which spreads neighbours far apart.
     */
    static float phaseFromId(String id) {
        int scrambled = id.hashCode() * 0x9E3779B9;
        return (float) (TWO_PI * ((scrambled >>> 16) & 0xFFFF) / 65536.0);
    }
}
