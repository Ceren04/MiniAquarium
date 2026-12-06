package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.miniakvaryum.domain.feature.mood.api.Mood;
import org.junit.jupiter.api.Test;

/** Hit test, placement and bar looks of the fish info card, in the 1280 x 720 world. */
class FishInfoMathTest {

    private static final float TOLERANCE = 1e-4f;

    @Test
    void aTapOnTheFishPictureHitsTheFish() {
        assertThat(FishInfoMath.hits(500, 300, 1.0, 500, 300)).isTrue();   // center
        assertThat(FishInfoMath.hits(500, 300, 1.0, 575, 300)).isTrue();   // right edge of the box
        assertThat(FishInfoMath.hits(500, 300, 1.0, 425, 300)).isTrue();   // left edge
        assertThat(FishInfoMath.hits(500, 300, 1.0, 577, 300)).isFalse();  // just outside
        assertThat(FishInfoMath.hits(500, 300, 1.0, 500, 348)).isTrue();   // top edge
        assertThat(FishInfoMath.hits(500, 300, 1.0, 500, 350)).isFalse();  // above the picture
    }

    @Test
    void aBiggerFishIsEasierToHit() {
        assertThat(FishInfoMath.hits(500, 300, 1.0, 500, 360)).isFalse();
        assertThat(FishInfoMath.hits(500, 300, 1.4, 500, 360)).isTrue();   // 48 x 1.4 = 67
    }

    @Test
    void theCardGoesAboveTheFishCentered() {
        FishInfoMath.Spot spot = FishInfoMath.place(640, 300, 1.0, 300, 150, 1280, 628, 12);
        assertThat(spot.x()).isCloseTo(490f, within(TOLERANCE));
        assertThat(spot.y()).isCloseTo(360f, within(TOLERANCE));               // 300 + 48 + 12
    }

    @Test
    void nearTheTopTheCardGoesBelowTheFish() {
        FishInfoMath.Spot spot = FishInfoMath.place(640, 500, 1.0, 300, 150, 1280, 628, 12);
        assertThat(spot.y()).isCloseTo(290f, within(TOLERANCE));               // 500 - 48 - 12 - 150
    }

    @Test
    void theCardStaysInsideTheWorld() {
        assertThat(FishInfoMath.place(20, 300, 1.0, 300, 150, 1280, 628, 12).x()).isCloseTo(12f, within(TOLERANCE));
        assertThat(FishInfoMath.place(1270, 300, 1.0, 300, 150, 1280, 628, 12).x())
                .isCloseTo(968f, within(TOLERANCE));
        // Neither above nor below fits completely: it stays on screen at the bottom.
        assertThat(FishInfoMath.place(640, 150, 1.0, 300, 560, 1280, 628, 12).y()).isCloseTo(12f, within(TOLERANCE));
    }

    @Test
    void percentagesAreWholeAndStayBetweenZeroAndHundred() {
        assertThat(FishInfoMath.percent(0.456)).isEqualTo(46);
        assertThat(FishInfoMath.percent(1.0)).isEqualTo(100);
        assertThat(FishInfoMath.percent(-0.2)).isZero();
        assertThat(FishInfoMath.percent(1.7)).isEqualTo(100);
    }

    @Test
    void theMoodBarHasTheColorOfTheMood() {
        assertThat(FishInfoMath.moodTone(Mood.HAPPY)).isEqualTo(FishInfoMath.Tone.GOOD);
        assertThat(FishInfoMath.moodTone(Mood.NORMAL)).isEqualTo(FishInfoMath.Tone.OK);
        assertThat(FishInfoMath.moodTone(Mood.UNHAPPY)).isEqualTo(FishInfoMath.Tone.BAD);
    }

    @Test
    void theAloneScoreIsTheMoodScoreOfOneCauseRoundedDown() {
        assertThat(FishInfoMath.aloneScore(0.0)).isEqualTo(100);
        assertThat(FishInfoMath.aloneScore(0.5)).isEqualTo(50);    // 12 h hungry: still happy
        assertThat(FishInfoMath.aloneScore(0.51)).isEqualTo(49);
        assertThat(FishInfoMath.aloneScore(0.85)).isEqualTo(15);   // exactly 15 is not below 15: Okay
        assertThat(FishInfoMath.aloneScore(0.851)).isEqualTo(14);  // unhappy
        assertThat(FishInfoMath.aloneScore(1.0)).isZero();
        assertThat(FishInfoMath.aloneScore(1.4)).isZero();
        assertThat(FishInfoMath.aloneScore(-0.3)).isEqualTo(100);
    }
}
