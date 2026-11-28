package com.miniakvaryum.domain.feature.games.practice;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class PracticePuzzleTest {

    /** A random source that always picks the last allowed number. */
    private static final RandomSource LAST = new RandomSource() {
        @Override
        public int nextInt(int bound) {
            return bound - 1;
        }

        @Override
        public double nextDouble() {
            return 0;
        }
    };

    @Test
    void twoFishPerTankAndOneTankMorePerLevel() {
        for (Level level : Level.values()) {
            PracticePuzzle puzzle = PracticePuzzle.make(level, LAST);
            assertThat(puzzle.tanks()).hasSize(3 + level.ordinal()).doesNotHaveDuplicates();
            assertThat(puzzle.fish()).hasSize(2 * puzzle.tanks().size());
            for (int tank : puzzle.tanks()) {
                assertThat(Collections.frequency(puzzle.fish(), tank)).isEqualTo(2);
                assertThat(tank).isBetween(0, PracticePuzzle.COLORS - 1);
            }
        }
    }
}
