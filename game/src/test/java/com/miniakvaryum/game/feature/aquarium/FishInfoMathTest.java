package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.miniakvaryum.domain.feature.mood.api.Mood;
import org.junit.jupiter.api.Test;

/** Hit test, placement and bar looks of the fish info card, in the 1280 x 720 world. */
class FishInfoMathTest {

    private static final float TOLERANCE = 1e-4f;

    @Test
    void aTapOnTheBodyHeadOrTailHitsTheFish() {
        assertThat(FishInfoMath.hits(500, 300, 1, 1.0, 500, 300)).isTrue();   // body center
        assertThat(FishInfoMath.hits(500, 300, 1, 1.0, 569, 300)).isTrue();   // head
        assertThat(FishInfoMath.hits(500, 300, 1, 1.0, 415, 300)).isTrue();   // tail end
        assertThat(FishInfoMath.hits(500, 300, 1, 1.0, 572, 300)).isFalse();  // just past the head
        assertThat(FishInfoMath.hits(500, 300, 1, 1.0, 500, 341)).isFalse();  // above the fins
    }

    @Test
    void aFishFacingLeftHasItsHeadOnTheLeft() {
        assertThat(FishInfoMath.hits(500, 300, -1, 1.0, 431, 300)).isTrue();  // head
        assertThat(FishInfoMath.hits(500, 300, -1, 1.0, 585, 300)).isTrue();  // tail end
        assertThat(FishInfoMath.hits(500, 300, -1, 1.0, 428, 300)).isFalse();
    }

    @Test
    void aBiggerFishIsEasierToHit() {
        assertThat(FishInfoMath.hits(500, 300, 1, 1.0, 500, 350)).isFalse();
        assertThat(FishInfoMath.hits(500, 300, 1, 1.4, 500, 350)).isTrue();   // 40 x 1.4 = 56
    }

    @Test
    void theCardGoesAboveTheFishCentered() {
        FishInfoMath.Spot spot = FishInfoMath.place(640, 300, 1.0, 300, 150, 1280, 628, 12);
        assertThat(spot.x()).isCloseTo(490f, within(TOLERANCE));
        assertThat(spot.y()).isCloseTo(352f, within(TOLERANCE));               // 300 + 40 + 12
    }

    @Test
    void nearTheTopTheCardGoesBelowTheFish() {
        FishInfoMath.Spot spot = FishInfoMath.place(640, 500, 1.0, 300, 150, 1280, 628, 12);
        assertThat(spot.y()).isCloseTo(298f, within(TOLERANCE));               // 500 - 40 - 12 - 150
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
    void aCauseIsGreenWhileItAloneStillLeavesTheFishHappyAndRedWhenItAloneMakesItUnhappy() {
        assertThat(FishInfoMath.causeTone(0.0)).isEqualTo(FishInfoMath.Tone.GOOD);
        assertThat(FishInfoMath.causeTone(0.5)).isEqualTo(FishInfoMath.Tone.GOOD);   // 12 h hungry: score 50
        assertThat(FishInfoMath.causeTone(0.51)).isEqualTo(FishInfoMath.Tone.OK);
        assertThat(FishInfoMath.causeTone(0.849)).isEqualTo(FishInfoMath.Tone.OK);
        assertThat(FishInfoMath.causeTone(0.85)).isEqualTo(FishInfoMath.Tone.BAD);   // score below 15
    }
}
