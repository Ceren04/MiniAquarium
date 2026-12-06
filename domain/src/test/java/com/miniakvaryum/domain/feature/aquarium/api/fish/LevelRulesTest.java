package com.miniakvaryum.domain.feature.aquarium.api.fish;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.feature.aquarium.FishConfig;
import org.junit.jupiter.api.Test;

/**
 * Required tests for fish levels (specification section 7.7), with {@code FishConfig.defaults()}:
 * level 2 needs 20 feeds and 48 h, level 3 needs 100 feeds and 300 h.
 */
class LevelRulesTest {

    private static final FishConfig CONFIG = FishConfig.defaults();
    private static final long HOUR = 3_600_000L;

    private static int level(int feeds, long millis) {
        return LevelRules.levelOf(feeds, millis, CONFIG);
    }

    @Test
    void newFishIsLevelOne() {
        assertThat(level(0, 0)).isEqualTo(1);
    }

    @Test
    void levelTwoNeedsTwentyFeeds() {
        assertThat(level(19, 48 * HOUR)).isEqualTo(1);
        assertThat(level(20, 48 * HOUR)).isEqualTo(2);
    }

    @Test
    void levelTwoNeedsFortyEightHours() {
        assertThat(level(20, 47 * HOUR)).isEqualTo(1);
        assertThat(level(20, 48 * HOUR)).isEqualTo(2);
    }

    @Test
    void levelThreeNeedsHundredFeeds() {
        assertThat(level(99, 300 * HOUR)).isEqualTo(2);
        assertThat(level(100, 300 * HOUR)).isEqualTo(3);
    }

    @Test
    void levelThreeNeedsThreeHundredHours() {
        assertThat(level(100, 299 * HOUR)).isEqualTo(2);
        assertThat(level(100, 300 * HOUR)).isEqualTo(3);
    }

    @Test
    void partOfAnHourDoesNotCount() {
        long almost48 = 48 * HOUR - 1_000;   // 47 h 59 min 59 s
        assertThat(level(20, almost48)).isEqualTo(1);
    }
}
