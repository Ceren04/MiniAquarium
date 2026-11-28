package com.miniakvaryum.domain.feature.games.count;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.count.CountRound.Drop;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Plan B1: numbers, jars, rows and the drop rules. */
class CountTest {

    private final CountGenerator generator = new CountGenerator();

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
    void everyScreenHasTheJarsAndNumbersOfItsLevel() {
        for (Level level : Level.values()) {
            int[] rules = CountGenerator.rulesOf(level);
            for (long seed = 0; seed < 500; seed++) {
                CountPuzzle puzzle = generator.make(level, seeded(seed));
                assertThat(puzzle.screens()).hasSize(CountGenerator.SCREENS);
                for (CountPuzzle.Screen screen : puzzle.screens()) {
                    assertThat(screen.jars()).hasSize(rules[2]);
                    Set<Integer> counts = new HashSet<>();
                    for (CountPuzzle.Jar jar : screen.jars()) {
                        assertThat(jar.count()).isBetween(rules[0], rules[1]);
                        counts.add(jar.count());
                        Set<String> kinds = new HashSet<>();
                        for (CountPuzzle.Creature c : jar.creatures()) {
                            assertThat(c.x()).isBetween(0f, 1f);
                            assertThat(c.y()).isBetween(0f, 1f);
                            kinds.add(c.kind());
                        }
                        assertThat(kinds).hasSize(level == Level.HARD ? 2 : 1);
                    }
                    assertThat(counts).as("numbers of a screen differ").hasSize(rules[2]);
                    assertThat(new HashSet<>(screen.bubbles())).isEqualTo(counts);
                    if (level == Level.HARD) {
                        assertThat(counts.stream().anyMatch(n -> counts.contains(n + 1))).isTrue();
                    }
                }
            }
        }
    }

    @Test
    void easyStandsInNeatRowsOfFive() {
        CountPuzzle.Jar jar = generator.make(Level.EASY, seeded(4)).screens().get(0).jars().get(0);
        List<CountPuzzle.Creature> c = jar.creatures();
        for (int i = 0; i < c.size(); i++) {
            assertThat(c.get(i).x()).isEqualTo((i % 5 + 0.5f) / 5);
        }
    }

    @Test
    void rightNumbersStickWrongOnesCountAndScreensFollow() {
        CountPuzzle puzzle = generator.make(Level.EASY, seeded(9));
        CountRound round = new CountRound(puzzle);
        List<CountPuzzle.Jar> jars = round.screen().jars();
        assertThat(round.drop(jars.get(0).count() + 20, 0)).isEqualTo(Drop.WRONG);
        assertThat(round.drop(jars.get(0).count(), 0)).isEqualTo(Drop.RIGHT);
        assertThat(round.drop(jars.get(0).count(), 0)).isEqualTo(Drop.IGNORED);
        for (int j = 1; j < jars.size(); j++) {
            Drop d = round.drop(jars.get(j).count(), j);
            assertThat(d).isEqualTo(j == jars.size() - 1 ? Drop.SCREEN_DONE : Drop.RIGHT);
        }
        assertThat(round.screenIndex()).isEqualTo(1);
        jars = round.screen().jars();
        for (int j = 0; j < jars.size(); j++) {
            Drop d = round.drop(jars.get(j).count(), j);
            assertThat(d).isEqualTo(j == jars.size() - 1 ? Drop.GAME_DONE : Drop.RIGHT);
        }
        assertThat(round.done()).isTrue();
        assertThat(round.mistakes()).isEqualTo(1);
        assertThat(round.labelledTotal()).isEqualTo(round.total());
    }
}
