package com.miniakvaryum.domain.feature.games.sums;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Plan B2: eight different questions within the level, close and different answers. */
class SumsTest {

    private final SumsGenerator generator = new SumsGenerator();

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
    void questionsFollowTheLevel() {
        for (Level level : Level.values()) {
            int[] rules = SumsGenerator.rulesOf(level);
            for (long seed = 0; seed < 500; seed++) {
                List<SumQuestion> questions = generator.make(level, seeded(seed));
                assertThat(questions).hasSize(SumsGenerator.QUESTIONS);
                assertThat(new HashSet<>(questions.stream().map(q -> q.a() + "+" + q.b() + q.missing()).toList()))
                        .hasSize(SumsGenerator.QUESTIONS);
                long digits = questions.stream().filter(q -> !q.pictures()).count();
                long missing = questions.stream().filter(SumQuestion::missing).count();
                assertThat(digits).isEqualTo(level == Level.HARD ? 4 : 0);
                assertThat(missing).isEqualTo(level == Level.HARD ? 2 : 0);
                for (SumQuestion q : questions) {
                    assertThat(q.a()).isPositive();
                    assertThat(q.b()).isPositive();
                    assertThat(q.sum()).isLessThanOrEqualTo(rules[0]);
                    if (q.pictures()) {
                        assertThat(q.a()).isLessThanOrEqualTo(SumsGenerator.MAX_GROUP);
                        assertThat(q.b()).isLessThanOrEqualTo(SumsGenerator.MAX_GROUP);
                    }
                    assertThat(q.missing()).isEqualTo(q.missing() && !q.pictures());
                    assertThat(q.options()).hasSize(rules[1]).doesNotHaveDuplicates().contains(q.answer());
                    assertThat(q.options()).allMatch(o -> o >= 1 && Math.abs(o - q.answer()) <= (q.answer() <= 2 ? 4 : 2));
                }
            }
        }
    }
}
