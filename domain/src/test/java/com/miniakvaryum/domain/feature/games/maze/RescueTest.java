package com.miniakvaryum.domain.feature.games.maze;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** D-139 "Fish rescue": every maze can be solved, has its level's size, fish and loops. */
class RescueTest {

    private final MazeGenerator generator = new MazeGenerator();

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

    @ParameterizedTest
    @EnumSource(Level.class)
    void everySquareCanBeReachedAndTheFishAreWhereTheyShouldBe(Level level) {
        int[] rules = MazeGenerator.rulesOf(level);
        for (long seed = 0; seed < 200; seed++) {
            RescueMap map = generator.make(level, seeded(seed));
            Maze maze = map.maze();
            assertThat(maze.cols()).isEqualTo(rules[0]);
            assertThat(maze.rows()).isEqualTo(rules[1]);
            int[][] steps = maze.stepsFrom(map.start());
            for (int c = 0; c < maze.cols(); c++) {
                for (int r = 0; r < maze.rows(); r++) {
                    assertThat(steps[c][r]).as("square %d,%d with seed %d", c, r, seed).isGreaterThanOrEqualTo(0);
                }
            }
            assertThat(map.fish()).hasSize(rules[2]).doesNotHaveDuplicates()
                    .doesNotContain(map.start(), map.exit());
            assertThat(map.start().col()).isZero();
        }
    }

    @ParameterizedTest
    @EnumSource(Level.class)
    void easyHasNoLoopsAndTheHarderLevelsHaveSome(Level level) {
        int[] rules = MazeGenerator.rulesOf(level);
        RescueMap map = generator.make(level, seeded(7));
        int squares = rules[0] * rules[1];
        assertThat(map.maze().openings()).isEqualTo(squares - 1 + rules[3]);
    }

    @Test
    void theOuterWallIsClosedExceptTheGapToTheBowl() {
        Maze maze = generator.make(Level.HARD, seeded(3)).maze();
        for (int r = 0; r < maze.rows(); r++) {
            assertThat(maze.wallLeft(0, r)).isTrue();
            assertThat(maze.wallRight(maze.cols() - 1, r)).isEqualTo(r != maze.exitRow());
        }
        for (int c = 0; c < maze.cols(); c++) {
            assertThat(maze.wallDown(c, 0)).isTrue();
            assertThat(maze.wallUp(c, maze.rows() - 1)).isTrue();
        }
    }

    @Test
    void everyGameGetsANewMazeButTheSameSeedGivesTheSameOne() {
        Set<String> seen = new HashSet<>();
        for (long seed = 0; seed < 20; seed++) {
            seen.add(describe(generator.make(Level.MEDIUM, seeded(seed))));
        }
        assertThat(seen).hasSizeGreaterThan(15);
        assertThat(describe(generator.make(Level.MEDIUM, seeded(5))))
                .isEqualTo(describe(generator.make(Level.MEDIUM, seeded(5))));
    }

    @Test
    void theWayFromStartToExitFollowsOpenings() {
        RescueMap map = generator.make(Level.HARD, seeded(11));
        List<Cell> way = map.maze().way(map.start(), map.exit());
        assertThat(way.get(0)).isEqualTo(map.start());
        assertThat(way.get(way.size() - 1)).isEqualTo(map.exit());
        for (int i = 1; i < way.size(); i++) {
            assertThat(map.maze().reachable(way.get(i - 1))).contains(way.get(i));
        }
    }

    @Test
    void fishGoFromWaitingToTheNetToTheBowl() {
        RescueRound round = new RescueRound(generator.make(Level.HARD, seeded(1)));
        assertThat(round.total()).isEqualTo(3);
        assertThat(round.deliver()).isEmpty();
        assertThat(round.catchFish(0)).isTrue();
        assertThat(round.catchFish(0)).isFalse();
        assertThat(round.catchFish(2)).isTrue();
        assertThat(round.place(1)).isEqualTo(RescueRound.Place.WAITING);
        assertThat(round.deliver()).containsExactly(0, 2);
        assertThat(round.rescued()).isEqualTo(2);
        assertThat(round.done()).isFalse();
        assertThat(round.catchFish(2)).isFalse();
        round.catchFish(1);
        assertThat(round.deliver()).containsExactly(1);
        assertThat(round.done()).isTrue();
    }

    private static String describe(RescueMap map) {
        Maze maze = map.maze();
        StringBuilder text = new StringBuilder(map.start() + " " + map.fish() + " " + maze.exitRow());
        for (int c = 0; c < maze.cols(); c++) {
            for (int r = 0; r < maze.rows(); r++) {
                text.append(maze.wallRight(c, r) ? '|' : '.').append(maze.wallUp(c, r) ? '_' : '.');
            }
        }
        return text.toString();
    }
}
