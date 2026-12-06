package com.miniakvaryum.domain.feature.mood;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.miniakvaryum.domain.feature.mood.api.Mood;
import com.miniakvaryum.domain.feature.mood.api.MoodService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The mood rules with the default numbers: score = 100 x (1 - hunger) x (1 - dirt), hunger full after 24 h,
 * dirt full at 75 %; happy from 50, unhappy below 15.
 */
class MoodServiceTest {

    private static final long HOUR = 3_600_000L;

    private long now = 100 * HOUR;
    private int dirt;
    private int saves;

    private MoodService service(Map<String, Long> saved) {
        return new MoodService(saved, List.of("f1"), () -> now, () -> dirt, MoodConfig.defaults(), () -> saves++);
    }

    @Test
    void aFishJustFedInACleanAquariumIsHappy() {
        assertThat(service(Map.of()).moodOf("f1")).isEqualTo(Mood.HAPPY);
    }

    @Test
    void hungerAloneMakesAFishNormalAndThenUnhappy() {
        MoodService mood = service(Map.of());
        now += 12 * HOUR;
        assertThat(mood.hunger("f1")).isCloseTo(0.5, within(1e-9));
        assertThat(mood.moodScore("f1")).isEqualTo(50);
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.HAPPY);      // 12 h: still happy
        now += 1;
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.NORMAL);     // just over 12 h
        now += 8 * HOUR + 24 * 60_000L;                           // 20 h 24 min: score 15
        assertThat(mood.moodScore("f1")).isEqualTo(14);           // 14.99..., rounded down
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.UNHAPPY);
        now += 10 * HOUR;
        assertThat(mood.hunger("f1")).isEqualTo(1.0);              // full after 24 h
        assertThat(mood.moodScore("f1")).isZero();
        assertThat(mood.hungryHours("f1")).isEqualTo(30);
    }

    @Test
    void dirtAloneMakesEveryFishNormalAndThenUnhappy() {
        MoodService mood = service(Map.of());
        dirt = 37;
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.HAPPY);       // score 50.6
        dirt = 38;
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.NORMAL);      // 49.3
        dirt = 63;
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.NORMAL);      // 16
        dirt = 64;
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.UNHAPPY);     // 14.6
        dirt = 90;
        assertThat(mood.dirtShare()).isEqualTo(1.0);
        assertThat(mood.moodScore("f1")).isZero();
        assertThat(mood.moodOf("unknown")).isEqualTo(Mood.UNHAPPY); // dirt is for every fish
    }

    @Test
    void hungerAndDirtTogetherAreWorseThanEitherAlone() {
        MoodService mood = service(Map.of());
        now += 6 * HOUR;                                          // hunger 0.25: score 75 alone
        dirt = 30;                                                // dirt 0.4: score 60 alone
        assertThat(mood.moodScore("f1")).isEqualTo(45);           // 100 x 0.75 x 0.6
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.NORMAL);
    }

    @Test
    void feedingMakesAHungryFishHappyAgainAndAsksForASave() {
        MoodService mood = service(Map.of("f1", 0L));             // last meal 100 h ago
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.UNHAPPY);
        mood.fed("f1");
        assertThat(mood.moodOf("f1")).isEqualTo(Mood.HAPPY);
        assertThat(saves).isEqualTo(1);
        assertThat(mood.savedLastFedMillis()).containsEntry("f1", now);
    }

    @Test
    void aFishWithoutASavedMealCountsAsFedAtTheStart() {
        MoodService mood = service(Map.of());
        assertThat(mood.savedLastFedMillis()).containsEntry("f1", 100 * HOUR);
        assertThat(mood.moodOf("unknown")).isEqualTo(Mood.HAPPY);
    }

    @Test
    void aFishThatJoinsLaterIsFedWhenFirstSeenAndThenGetsHungry() {
        MoodService mood = service(Map.of());
        now += 5 * HOUR;
        assertThat(mood.hunger("bought")).isZero();                // first seen now: just fed
        now += 12 * HOUR;
        assertThat(mood.hunger("bought")).isCloseTo(0.5, within(1e-9));
        assertThat(mood.savedLastFedMillis()).containsEntry("bought", 105 * HOUR);
    }

    @Test
    void configChecksItsNumbers() {
        assertThatThrownBy(() -> new MoodConfig(0, 75, 50, 15)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MoodConfig(24, 0, 50, 15)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MoodConfig(24, 101, 50, 15)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MoodConfig(24, 75, 15, 15)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MoodConfig(24, 75, 101, 15)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MoodConfig(24, 75, 50, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theMoodOfAScoreFollowsTheThresholds() {
        MoodService mood = service(Map.of());
        assertThat(mood.moodForScore(100)).isEqualTo(Mood.HAPPY);
        assertThat(mood.moodForScore(50)).isEqualTo(Mood.HAPPY);
        assertThat(mood.moodForScore(49)).isEqualTo(Mood.NORMAL);
        assertThat(mood.moodForScore(15)).isEqualTo(Mood.NORMAL);
        assertThat(mood.moodForScore(14)).isEqualTo(Mood.UNHAPPY);
        assertThat(mood.moodForScore(0)).isEqualTo(Mood.UNHAPPY);
    }

    @Test
    void theMoodOfAScoreUsesTheConfiguredThresholds() {
        MoodService mood = new MoodService(Map.of(), List.of("f1"), () -> now, () -> dirt,
                new MoodConfig(24, 75, 70, 30), () -> saves++);
        assertThat(mood.moodForScore(70)).isEqualTo(Mood.HAPPY);
        assertThat(mood.moodForScore(69)).isEqualTo(Mood.NORMAL);
        assertThat(mood.moodForScore(30)).isEqualTo(Mood.NORMAL);
        assertThat(mood.moodForScore(29)).isEqualTo(Mood.UNHAPPY);
    }
}
