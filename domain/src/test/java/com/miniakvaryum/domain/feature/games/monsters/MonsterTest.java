package com.miniakvaryum.domain.feature.games.monsters;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Plan A2: monsters and food by level. */
class MonsterTest {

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
    void monstersAndFoodFollowTheLevel() {
        MonsterGenerator generator = new MonsterGenerator();
        int[] count = {4, 7, 10};
        for (Level level : Level.values()) {
            for (long seed = 0; seed < 500; seed++) {
                MonsterGenerator.Game game = generator.make(level, seeded(seed));
                assertThat(game.monsters()).hasSize(count[level.ordinal()]).doesNotHaveDuplicates();
                assertThat(game.food()).hasSize(2 * count[level.ordinal()]);
                for (Monster m : game.monsters()) {
                    assertThat(Collections.frequency(game.food(), m)).isEqualTo(2);
                }
                Map<Monster.Shape, Long> perShape = game.monsters().stream()
                        .collect(Collectors.groupingBy(Monster::shape, Collectors.counting()));
                switch (level) {
                    case EASY -> {
                        assertThat(perShape).hasSize(4);
                        assertThat(new HashSet<>(game.monsters().stream().map(Monster::color).toList())).hasSize(4);
                    }
                    case MEDIUM -> {
                        assertThat(perShape).hasSize(5);
                        assertThat(perShape.values().stream().filter(n -> n == 2).count()).isEqualTo(2);
                    }
                    case HARD -> assertThat(perShape.values()).hasSize(5).allMatch(n -> n == 2);
                }
            }
        }
    }
}
