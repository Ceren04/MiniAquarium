package com.miniakvaryum.domain.feature.games.animals;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Plan A1: 8 different animals, options by level, sheep and goat never together. */
class AnimalTest {

    private final AnimalGenerator generator = new AnimalGenerator();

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
            for (long seed = 0; seed < 500; seed++) {
                List<AnimalQuestion> questions = generator.make(level, seeded(seed));
                assertThat(questions).hasSize(AnimalGenerator.QUESTIONS);
                assertThat(new HashSet<>(questions.stream().map(AnimalQuestion::answer).toList())).hasSize(8);
                for (AnimalQuestion q : questions) {
                    assertThat(q.options()).hasSize(AnimalGenerator.optionsOf(level)).doesNotHaveDuplicates()
                            .contains(q.answer());
                    assertThat(q.options().contains(Animal.SHEEP) && q.options().contains(Animal.GOAT)).isFalse();
                    if (level == Level.EASY) {
                        assertThat(new HashSet<>(q.options().stream().map(Animal::family).toList())).hasSize(3);
                    }
                    if (level == Level.HARD && q.answer().soundAlike() != null) {
                        assertThat(q.options()).contains(q.answer().soundAlike());
                    }
                }
            }
        }
    }
}
