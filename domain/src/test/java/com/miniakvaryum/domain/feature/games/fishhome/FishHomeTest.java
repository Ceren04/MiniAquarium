package com.miniakvaryum.domain.feature.games.fishhome;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Plan A3: tanks, fish, spotted fish and how many are shown at a time. */
class FishHomeTest {

    private static RandomSource seeded(long seed) {
        Random random = new Random(seed);
        return new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return random.nextInt(bound);
            }

            @Override
            public double nextDouble() {
                return random.nextDouble();
            }
        };
    }

    @Test
    void tanksAndFishFollowTheLevel() {
        FishHomeGenerator generator = new FishHomeGenerator();
        int[][] rules = {{3, 6, 6}, {5, 10, 4}, {6, 18, 6}};
        for (Level level : Level.values()) {
            for (long seed = 0; seed < 500; seed++) {
                FishHomeGenerator.Game game = generator.make(level, seeded(seed));
                int[] r = rules[level.ordinal()];
                assertThat(game.tanks()).hasSize(r[0]).doesNotHaveDuplicates();
                assertThat(game.fish()).hasSize(r[1]);
                assertThat(game.visible()).isEqualTo(r[2]);
                for (FishHomeGenerator.Color tank : game.tanks()) {
                    assertThat(game.fish()).anyMatch(f -> f.color() == tank);
                }
                assertThat(game.fish()).allMatch(f -> game.tanks().contains(f.color()));
                long spotted = game.fish().stream().filter(FishHomeGenerator.Fish::spotted).count();
                assertThat(spotted).isEqualTo(level == Level.HARD ? 9 : 0);
            }
        }
    }
}
