package com.miniakvaryum.domain.feature.games.maze;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Plan B3: every map can be solved, has one treasure path and the crossings of its level. */
class MazeTest {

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

    @Test
    void everyMapIsSolvableAndFollowsTheLevel() {
        for (Level level : Level.values()) {
            int[] r = MazeGenerator.rulesOf(level);
            for (long seed = 0; seed < 300; seed++) {
                List<MazeMap> maps = generator.make(level, seeded(seed));
                assertThat(maps).hasSize(MazeGenerator.MAPS).doesNotHaveDuplicates();
                for (MazeMap map : maps) {
                    assertThat(map.fishCount()).isEqualTo(r[0]);
                    assertThat(map.crossings()).isBetween(r[1], r[2]);
                    assertThat(map.ends().stream().filter(e -> e == MazeMap.End.TREASURE).count()).isEqualTo(1);
                    // Every path is one end; no two fish arrive at the same end.
                    Set<Integer> arrivals = new HashSet<>();
                    for (int f = 0; f < map.fishCount(); f++) {
                        List<Integer> lanes = map.lanes().get(f);
                        assertThat(lanes.get(0)).isEqualTo(f);
                        for (int s = 1; s < lanes.size(); s++) {
                            assertThat(Math.abs(lanes.get(s) - lanes.get(s - 1))).isLessThanOrEqualTo(1);
                        }
                        arrivals.add(map.arrival(f));
                    }
                    assertThat(arrivals).hasSize(map.fishCount());
                    // Lanes at every step are all different (paths only meet where they cross).
                    for (int s = 0; s < map.steps(); s++) {
                        Set<Integer> at = new HashSet<>();
                        for (int f = 0; f < map.fishCount(); f++) {
                            at.add(map.lanes().get(f).get(s));
                        }
                        assertThat(at).hasSize(map.fishCount());
                    }
                    // A pair never crosses in two steps in a row.
                    for (int s = 2; s < map.steps(); s++) {
                        for (int f = 0; f < map.fishCount(); f++) {
                            List<Integer> l = map.lanes().get(f);
                            boolean back = !l.get(s).equals(l.get(s - 1)) && l.get(s).equals(l.get(s - 2));
                            assertThat(back).as("zigzag in %s", map).isFalse();
                        }
                    }
                    int t = map.treasureFish();
                    assertThat(map.arrival(t)).isNotEqualTo(t);
                }
            }
        }
    }

    @Test
    void onlyTheTreasureFishSolvesAMap() {
        List<MazeMap> maps = generator.make(Level.MEDIUM, seeded(2));
        MazeRound round = new MazeRound(maps);
        int wrong = (maps.get(0).treasureFish() + 1) % maps.get(0).fishCount();
        assertThat(round.pick(wrong)).isEqualTo(MazeRound.Pick.DEAD_END);
        assertThat(round.mapIndex()).isZero();
        for (int m = 0; m < maps.size(); m++) {
            MazeRound.Pick p = round.pick(maps.get(m).treasureFish());
            assertThat(p).isEqualTo(m == maps.size() - 1 ? MazeRound.Pick.LAST_TREASURE : MazeRound.Pick.TREASURE);
        }
        assertThat(round.done()).isTrue();
        assertThat(round.mistakes()).isEqualTo(1);
    }
}
