package com.miniakvaryum.game.feature.aquarium;

/**
 * The pure math of how a pellet drifts while it sinks: it sways from side to side and tumbles slowly, like food in
 * water. It uses no libGDX class, so it can be unit tested (see {@code PelletMotionTest}).
 *
 * <p>This is only drawing. The domain keeps the pellet at its straight sinking line, and every rule (which fish
 * can reach it, when it is eaten) uses that line. The sway is small compared to the eating range, so the picture and
 * the rules never disagree visibly. The motion depends only on the pellet's age and id, so it needs no state.
 *
 * <p>Two fades keep it smooth: it grows in during the first {@value #FADE_IN_SECONDS} s (no jump when the pellet
 * appears) and it calms down while a fish is eating it (the fish and the pellet meet in one place).
 */
final class PelletMotion {

    /** Largest sideways drift in world units, and how fast it swings (swings per second). */
    static final float SWAY_UNITS = 8f;
    static final float SWAY_HZ = 0.35f;

    /** A little up-and-down wobble in world units, at its own speed so the path is not a plain wave. */
    static final float BOB_UNITS = 2.5f;
    static final float BOB_HZ = 0.8f;

    /** Largest tilt in degrees, and its speed. */
    static final float TUMBLE_DEG = 40f;
    static final float TUMBLE_HZ = 0.22f;

    static final float FADE_IN_SECONDS = 0.6f;
    static final float CALM_SECONDS = 0.4f;

    private static final double TWO_PI = 2 * Math.PI;

    private PelletMotion() {
    }

    /** Sideways drift in world units; positive = right. */
    static float offsetX(String pelletId, double ageS, double claimAgeS) {
        return (float) (SWAY_UNITS * strength(ageS, claimAgeS) * Math.sin(angle(SWAY_HZ, ageS, pelletId, "x")));
    }

    /** Vertical wobble in world units; positive = up. */
    static float offsetY(String pelletId, double ageS, double claimAgeS) {
        return (float) (BOB_UNITS * strength(ageS, claimAgeS) * Math.sin(angle(BOB_HZ, ageS, pelletId, "y")));
    }

    /** Tilt in degrees; positive = counter-clockwise. */
    static float rotationDeg(String pelletId, double ageS, double claimAgeS) {
        return (float) (TUMBLE_DEG * strength(ageS, claimAgeS) * Math.sin(angle(TUMBLE_HZ, ageS, pelletId, "r")));
    }

    /** 0 at the moment of dropping and while eaten, 1 in free water; linear fades between. */
    static double strength(double ageS, double claimAgeS) {
        double in = Math.min(1.0, Math.max(0.0, ageS / FADE_IN_SECONDS));
        double calm = 1.0 - Math.min(1.0, Math.max(0.0, claimAgeS / CALM_SECONDS));
        return in * calm;
    }

    /** Each motion has its own start angle per pellet, so pellets in the same moment do not move in step. */
    private static double angle(float hz, double ageS, String pelletId, String salt) {
        return TWO_PI * hz * ageS + FishAnimationMath.phaseFromId(pelletId + salt);
    }
}
