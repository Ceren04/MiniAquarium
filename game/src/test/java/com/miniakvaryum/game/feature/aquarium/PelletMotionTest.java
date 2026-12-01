package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class PelletMotionTest {

    @Test
    void pelletStartsWithoutAJump() {
        assertThat(PelletMotion.offsetX("p", 0, 0)).isEqualTo(0f);
        assertThat(PelletMotion.offsetY("p", 0, 0)).isEqualTo(0f);
        assertThat(PelletMotion.rotationDeg("p", 0, 0)).isEqualTo(0f);
    }

    @Test
    void motionStaysInsideItsLimits() {
        for (double age = 0; age < 60; age += 0.05) {
            assertThat(Math.abs(PelletMotion.offsetX("p", age, 0))).isLessThanOrEqualTo(PelletMotion.SWAY_UNITS + 1e-4f);
            assertThat(Math.abs(PelletMotion.offsetY("p", age, 0))).isLessThanOrEqualTo(PelletMotion.BOB_UNITS + 1e-4f);
            assertThat(Math.abs(PelletMotion.rotationDeg("p", age, 0))).isLessThanOrEqualTo(PelletMotion.TUMBLE_DEG + 1e-4f);
        }
    }

    @Test
    void motionActuallyHappensInFreeWater() {
        float maxX = 0;
        float maxRotation = 0;
        for (double age = 1; age < 20; age += 0.05) {
            maxX = Math.max(maxX, Math.abs(PelletMotion.offsetX("p", age, 0)));
            maxRotation = Math.max(maxRotation, Math.abs(PelletMotion.rotationDeg("p", age, 0)));
        }
        assertThat(maxX).isGreaterThan(PelletMotion.SWAY_UNITS * 0.8f);
        assertThat(maxRotation).isGreaterThan(PelletMotion.TUMBLE_DEG * 0.8f);
    }

    @Test
    void motionCalmsDownWhileAFishEatsTheClaimedPellet() {
        assertThat(PelletMotion.offsetX("p", 10, PelletMotion.CALM_SECONDS)).isEqualTo(0f);
        assertThat(PelletMotion.rotationDeg("p", 10, PelletMotion.CALM_SECONDS)).isEqualTo(0f);
        assertThat(PelletMotion.strength(10, PelletMotion.CALM_SECONDS / 2)).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void sameInputGivesTheSameOutputAndPelletsDiffer() {
        assertThat(PelletMotion.offsetX("a", 5, 0)).isEqualTo(PelletMotion.offsetX("a", 5, 0));
        assertThat(PelletMotion.offsetX("a", 5, 0)).isNotEqualTo(PelletMotion.offsetX("b", 5, 0));
    }
}
