package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class FishColorsTest {

    private static final int ORANGE = rgba(255, 153, 38, 255);

    private static int rgba(int r, int g, int b, int a) {
        return (r << 24) | (g << 16) | (b << 8) | a;
    }

    private static int red(int c) {
        return (c >>> 24) & 0xFF;
    }

    private static int green(int c) {
        return (c >>> 16) & 0xFF;
    }

    private static int blue(int c) {
        return (c >>> 8) & 0xFF;
    }

    @Test
    void theClownFishKeepsItsPicturesAndEveryOtherTypeHasItsOwnColor() {
        assertThat(FishColors.hueShiftOf(FishType.CLOWN)).isZero();
        float[] shifts = new float[FishType.values().length];
        for (FishType type : FishType.values()) {
            shifts[type.ordinal()] = FishColors.hueShiftOf(type);
        }
        assertThat(Arrays.stream(boxed(shifts)).distinct().count()).isEqualTo(shifts.length);
    }

    private static Float[] boxed(float[] values) {
        Float[] out = new Float[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = values[i];
        }
        return out;
    }

    @Test
    void orangeTurnsBlueWithTheSameBrightnessAndAlpha() {
        int blue = FishColors.shiftHue(ORANGE, FishColors.hueShiftOf(FishType.BLUE));

        assertThat(blue(blue)).isEqualTo(255);                  // the brightest channel stays as bright
        assertThat(red(blue)).isEqualTo(38);                    // the darkest stays as dark
        assertThat(green(blue)).isBetween(110, 140);            // orange 30 degrees -> blue about 210
        assertThat(blue & 0xFF).isEqualTo(255);
    }

    @Test
    void orangeTurnsGreenAndPurple() {
        int green = FishColors.shiftHue(ORANGE, FishColors.hueShiftOf(FishType.GREEN));
        assertThat(green(green)).isEqualTo(255);
        assertThat(green(green)).isGreaterThan(red(green)).isGreaterThan(blue(green) - 1);

        int purple = FishColors.shiftHue(ORANGE, FishColors.hueShiftOf(FishType.PURPLE));
        assertThat(blue(purple)).isGreaterThan(green(purple));
        assertThat(red(purple)).isGreaterThan(green(purple));
    }

    @Test
    void whiteStripesBlackOutlinesGraysAndTransparentPixelsStayAsTheyAre() {
        int[] unchanged = {
            rgba(255, 255, 255, 255), rgba(0, 0, 0, 255), rgba(128, 128, 128, 255),
            rgba(250, 245, 240, 255), rgba(255, 0, 0, 0),
        };
        for (int pixel : unchanged) {
            assertThat(FishColors.shiftHue(pixel, 180f)).isEqualTo(pixel);
        }
    }

    @Test
    void aFullTurnOrNoTurnChangesNothingAndHalfTransparencyStays() {
        assertThat(FishColors.shiftHue(ORANGE, 0f)).isEqualTo(ORANGE);
        assertThat(FishColors.shiftHue(ORANGE, 360f)).isEqualTo(ORANGE);
        int halfOrange = (ORANGE & 0xFFFFFF00) | 0x80;
        assertThat(FishColors.shiftHue(halfOrange, 180f) & 0xFF).isEqualTo(0x80);
    }

    @Test
    void turningThereAndBackGivesTheColorAgain() {
        int there = FishColors.shiftHue(ORANGE, 245f);
        int back = FishColors.shiftHue(there, -245f);
        assertThat(Math.abs(red(back) - 255)).isLessThanOrEqualTo(1);
        assertThat(Math.abs(green(back) - 153)).isLessThanOrEqualTo(1);
        assertThat(Math.abs(blue(back) - 38)).isLessThanOrEqualTo(1);
    }
}
