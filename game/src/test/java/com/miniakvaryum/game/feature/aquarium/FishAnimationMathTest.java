package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.miniakvaryum.domain.feature.aquarium.api.fish.ActionType;
import com.miniakvaryum.domain.feature.mood.api.Mood;
import org.junit.jupiter.api.Test;

/** Tests for the animation math (specification section 10.4). They need no window. */
class FishAnimationMathTest {

    private static final float TOLERANCE = 0.001f;
    private static final float HALF_PI = (float) (Math.PI / 2);

    @Test
    void everyActionHasItsSwimFrequency() {
        assertThat(FishAnimationMath.swimFrequencyHz(ActionType.IDLE)).isEqualTo(0.8f);
        assertThat(FishAnimationMath.swimFrequencyHz(ActionType.SLOW_MOVE)).isEqualTo(1.5f);
        assertThat(FishAnimationMath.swimFrequencyHz(ActionType.DASH)).isEqualTo(3.0f);
        assertThat(FishAnimationMath.swimFrequencyHz(ActionType.EAT)).isEqualTo(1.0f);
    }

    @Test
    void phaseAdvancesByOneFullTurnPerPeriodAndWraps() {
        // At 1 Hz a quarter second is a quarter turn.
        assertThat(FishAnimationMath.advancePhase(0f, 1f, 0.25f)).isCloseTo(HALF_PI, within(TOLERANCE));
        // A whole second brings the phase back to the start instead of growing to 2 PI.
        assertThat(FishAnimationMath.advancePhase(0f, 1f, 1f)).isCloseTo(0f, within(TOLERANCE));
        assertThat(FishAnimationMath.advancePhase(0f, 1f, 1.25f)).isCloseTo(HALF_PI, within(TOLERANCE));
    }

    @Test
    void changingTheFrequencyNeverMakesThePoseJump() {
        float phase = 1.234f;
        // No time passes: the pose must be the same for any frequency.
        assertThat(FishAnimationMath.advancePhase(phase, 0.8f, 0f)).isEqualTo(phase);
        assertThat(FishAnimationMath.advancePhase(phase, 3.0f, 0f)).isEqualTo(phase);
    }

    @Test
    void approachDoesNotDependOnTheFrameRate() {
        float oneStep = FishAnimationMath.approach(0f, 10f, 8f, 0.1f);
        float twoHalfSteps = FishAnimationMath.approach(FishAnimationMath.approach(0f, 10f, 8f, 0.05f), 10f, 8f, 0.05f);

        assertThat(twoHalfSteps).isCloseTo(oneStep, within(TOLERANCE));
    }

    @Test
    void approachStandsStillWithoutTimeAndNeverOvershoots() {
        assertThat(FishAnimationMath.approach(3f, 10f, 8f, 0f)).isEqualTo(3f);

        float value = 0f;
        for (int i = 0; i < 600; i++) {
            value = FishAnimationMath.approach(value, 10f, 8f, 1f / 60);
            assertThat(value).isLessThanOrEqualTo(10f);
        }
        assertThat(value).isCloseTo(10f, within(TOLERANCE));
    }

    @Test
    void fishInATankStartTheirSwayClearlyOutOfStep() {
        for (int i = 1; i <= 5; i++) {
            float phase = FishAnimationMath.phaseFromId("fish-" + i);
            assertThat(phase).isBetween(0f, (float) (2 * Math.PI));
            for (int j = i + 1; j <= 5; j++) {
                double gap = Math.abs(phase - FishAnimationMath.phaseFromId("fish-" + j));
                assertThat(Math.min(gap, 2 * Math.PI - gap)).isGreaterThanOrEqualTo(0.5);
            }
        }
        assertThat(FishAnimationMath.phaseFromId("fish-1")).isEqualTo(FishAnimationMath.phaseFromId("fish-1"));
    }

    // ---- body pitch ----

    @Test
    void bodyPitchFollowsTheDirectionOfTravel() {
        // moving right and up at 45 degrees
        assertThat(FishAnimationMath.bodyPitchToward(1, 100, 100)).isCloseTo(25f, within(TOLERANCE)); // clamped
        assertThat(FishAnimationMath.bodyPitchToward(1, 100, 20)).isCloseTo((float) Math.toDegrees(Math.atan2(20, 100)), within(TOLERANCE));
        assertThat(FishAnimationMath.bodyPitchToward(1, 100, -20)).isLessThan(0f);
    }

    @Test
    void bodyPitchIsClampedAndZeroWithoutMovement() {
        assertThat(FishAnimationMath.bodyPitchToward(1, 1, 500)).isEqualTo(FishAnimationMath.MAX_BODY_PITCH_DEG);
        assertThat(FishAnimationMath.bodyPitchToward(1, 1, -500)).isEqualTo(-FishAnimationMath.MAX_BODY_PITCH_DEG);
        assertThat(FishAnimationMath.bodyPitchToward(1, 0, 0)).isEqualTo(0f);
    }

    @Test
    void bodyPitchIsTheSameForAFishFacingLeft() {
        assertThat(FishAnimationMath.bodyPitchToward(-1, -100, 20))
                .isCloseTo(FishAnimationMath.bodyPitchToward(1, 100, 20), within(TOLERANCE));
    }

    @Test
    void higherLevelsAreBiggerAndLevelsOutsideOneToThreeAreClamped() {
        assertThat(FishAnimationMath.levelScale(1)).isEqualTo(1.0f);
        assertThat(FishAnimationMath.levelScale(2)).isEqualTo(1.2f);
        assertThat(FishAnimationMath.levelScale(3)).isEqualTo(1.4f);
        assertThat(FishAnimationMath.levelScale(0)).isEqualTo(1.0f);
        assertThat(FishAnimationMath.levelScale(9)).isEqualTo(1.4f);
    }

    @Test
    void aFishGrowsSmoothlyAndStopsExactlyAtItsNewSize() {
        // 0.25 per second: after 0.4 s a fish growing from 1.0 to 1.2 is at 1.1.
        assertThat(FishAnimationMath.growToward(1.0f, 1.2f, 0.4f)).isCloseTo(1.1f, within(TOLERANCE));
        // A long frame does not overshoot.
        assertThat(FishAnimationMath.growToward(1.15f, 1.2f, 1f)).isEqualTo(1.2f);
        assertThat(FishAnimationMath.growToward(1.2f, 1.2f, 0.1f)).isEqualTo(1.2f);
        // It also shrinks back toward a smaller size (not used by levels, but never jumps).
        assertThat(FishAnimationMath.growToward(1.4f, 1.0f, 0.4f)).isCloseTo(1.3f, within(TOLERANCE));
    }

    @Test
    void anUnhappyFishIsPaleAndColorsChangeSlowly() {
        assertThat(FishAnimationMath.moodAlpha(Mood.HAPPY)).isEqualTo(1.0f);
        assertThat(FishAnimationMath.moodAlpha(Mood.NORMAL)).isEqualTo(0.85f);
        assertThat(FishAnimationMath.moodAlpha(Mood.UNHAPPY)).isEqualTo(0.55f);
        // 0.5 per second: after 0.4 s a fish fading from 1.0 toward 0.55 is at 0.8.
        assertThat(FishAnimationMath.fadeToward(1.0f, 0.55f, 0.4f)).isCloseTo(0.8f, within(TOLERANCE));
        assertThat(FishAnimationMath.fadeToward(0.6f, 0.55f, 1f)).isEqualTo(0.55f);
    }

    @Test
    void theFishPictureWobblesFourDegreesEachWay() {
        assertThat(FishAnimationMath.modelWobbleDeg(0f)).isCloseTo(0f, within(TOLERANCE));
        assertThat(FishAnimationMath.modelWobbleDeg(HALF_PI)).isCloseTo(4f, within(TOLERANCE));
        assertThat(FishAnimationMath.modelWobbleDeg(3 * HALF_PI)).isCloseTo(-4f, within(TOLERANCE));
    }

    @Test
    void theFishPictureStretchesAtMostThreePercentAndTwicePerSwing() {
        for (float phase = 0f; phase < 2 * Math.PI; phase += 0.05f) {
            assertThat(FishAnimationMath.modelStretch(phase)).isBetween(0.97f - TOLERANCE, 1.03f + TOLERANCE);
        }
        assertThat(FishAnimationMath.modelStretch(HALF_PI / 2)).isCloseTo(1.03f, within(TOLERANCE));
        assertThat(FishAnimationMath.modelStretch(HALF_PI)).isCloseTo(1f, within(TOLERANCE));
        assertThat(FishAnimationMath.modelStretch(3 * HALF_PI / 2)).isCloseTo(0.97f, within(TOLERANCE));
    }
}
