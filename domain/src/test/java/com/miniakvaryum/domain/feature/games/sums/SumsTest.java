package com.miniakvaryum.domain.feature.games.sums;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.sums.SumQuestion.Asked;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Plan B2 (D-075): eight different picture questions within the level, close answers. */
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
            int[] r = SumsGenerator.rulesOf(level);
            for (long seed = 0; seed < 500; seed++) {
                List<SumQuestion> questions = generator.make(level, seeded(seed));
                assertThat(questions).hasSize(SumsGenerator.QUESTIONS);
                assertThat(new HashSet<>(questions.stream().map(q -> q.a() + "+" + q.b() + q.asked()).toList()))
                        .hasSize(SumsGenerator.QUESTIONS);
                assertThat(questions.stream().filter(q -> q.asked() == Asked.FIRST).count()).isEqualTo(r[3] / 2);
                assertThat(questions.stream().filter(q -> q.asked() == Asked.SECOND).count()).isEqualTo(r[3] / 2);
                for (SumQuestion q : questions) {
                    assertThat(q.a()).isPositive();
                    assertThat(q.b()).isPositive();
                    if (q.asked() == Asked.SUM) {
                        assertThat(q.sum()).isBetween(r[0], r[1]);
                        assertThat(q.a()).isLessThanOrEqualTo(r[4]);
                        assertThat(q.b()).isLessThanOrEqualTo(r[4]);
                    } else {
                        assertThat(q.sum()).isLessThanOrEqualTo(r[5]);
                    }
                    assertThat(q.options()).hasSize(r[2]).doesNotHaveDuplicates().contains(q.answer());
                    assertThat(q.options()).allMatch(o -> o >= 1 && Math.abs(o - q.answer()) <= (q.answer() <= 2 ? 4 : 2));
                }
            }
        }
    }

    @Test
    void theLevelsDoNotOverlap() {
        assertThat(SumsGenerator.rulesOf(Level.EASY)[1]).isLessThan(SumsGenerator.rulesOf(Level.MEDIUM)[0]);
        assertThat(SumsGenerator.rulesOf(Level.HARD)[1]).isGreaterThan(SumsGenerator.rulesOf(Level.MEDIUM)[1]);
    }
}
