package com.miniakvaryum.domain.feature.games.difference;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Plan C1: rounds are always complete, fair and different. */
class DifferenceGeneratorTest {

    private static final int ROUNDS = 400;
    private final DifferenceGenerator generator = new DifferenceGenerator(DifferenceContent.defaults());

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
    void everyRoundHasTheDifferencesAndItemsOfItsLevel() {
        int[] items = {12, 16, 20};
        for (Level level : Level.values()) {
            for (long seed = 0; seed < ROUNDS; seed++) {
                DifferencePuzzle puzzle = generator.make(level, seeded(seed));
                assertThat(puzzle.differences()).hasSize(DifferenceGenerator.differencesOf(level));
                assertThat(puzzle.left()).hasSize(items[level.ordinal()]);
                for (SceneItem item : puzzle.left()) {
                    assertThat(item.area().x0()).isGreaterThanOrEqualTo(0f);
                    assertThat(item.area().x1()).isLessThanOrEqualTo(DifferenceContent.WIDTH);
                    assertThat(item.area().y1()).isLessThanOrEqualTo(DifferenceContent.HEIGHT);
                }
            }
        }
    }

    @Test
    void eachLevelUsesOnlyItsKindsAndHardUsesAll() {
        Set<DifferenceKind> easy = EnumSet.of(DifferenceKind.MISSING, DifferenceKind.COLOR, DifferenceKind.EXTRA);
        Set<DifferenceKind> seenHard = EnumSet.noneOf(DifferenceKind.class);
        for (long seed = 0; seed < ROUNDS; seed++) {
            generator.make(Level.EASY, seeded(seed)).differences()
                    .forEach(d -> assertThat(easy).contains(d.kind()));
            generator.make(Level.MEDIUM, seeded(seed)).differences().forEach(d -> assertThat(d.kind())
                    .isNotIn(DifferenceKind.SIZE, DifferenceKind.MOVED, DifferenceKind.SMALL));
            generator.make(Level.HARD, seeded(seed)).differences().forEach(d -> seenHard.add(d.kind()));
        }
        assertThat(seenHard).containsExactlyInAnyOrder(DifferenceKind.values());
    }

    @Test
    void tappingEveryDifferenceFindsAllWithoutAMistake() {
        for (Level level : Level.values()) {
            for (long seed = 0; seed < ROUNDS; seed++) {
                DifferencePuzzle puzzle = generator.make(level, seeded(seed));
                DifferenceRound round = new DifferenceRound(puzzle, DifferenceRound.hintsOf(level));
                float now = 0;
                for (int pass = 0; pass < 2 && !round.done(); pass++) {
                    for (DifferencePuzzle.Difference d : puzzle.differences()) {
                        round.tap(d.area().centerX(), d.area().centerY(), now += 1);
                    }
                }
                assertThat(round.done()).as("level %s seed %d", level, seed).isTrue();
                assertThat(round.mistakes()).isZero();
            }
        }
    }

    @Test
    void theSameRandomNumbersGiveTheSameRoundAndOthersAnotherOne() {
        assertThat(generator.make(Level.MEDIUM, seeded(7))).isEqualTo(generator.make(Level.MEDIUM, seeded(7)));
        assertThat(generator.make(Level.MEDIUM, seeded(7))).isNotEqualTo(generator.make(Level.MEDIUM, seeded(8)));
    }

    @Test
    void theRightPictureReallyDiffers() {
        for (long seed = 0; seed < ROUNDS; seed++) {
            DifferencePuzzle puzzle = generator.make(Level.HARD, seeded(seed));
            long missing = puzzle.differences().stream().filter(d -> d.kind() == DifferenceKind.MISSING
                    || d.kind() == DifferenceKind.SMALL).count();
            long extra = puzzle.differences().stream().filter(d -> d.kind() == DifferenceKind.EXTRA).count();
            assertThat(puzzle.right()).hasSize((int) (puzzle.left().size() - missing + extra));
            assertThat(puzzle.right()).isNotEqualTo(puzzle.left());
        }
    }

    /** An added or swapped-in item is never one that is also somewhere else (D-082). */
    @Test
    void noItemIsInTheRightPictureMoreOftenThanInTheLeft() {
        for (Level level : Level.values()) {
            for (long seed = 0; seed < ROUNDS; seed++) {
                DifferencePuzzle puzzle = generator.make(level, seeded(seed));
                String where = "level " + level + " seed " + seed;
                java.util.Map<DifferenceContent.Item, Long> left = puzzle.left().stream().collect(
                        java.util.stream.Collectors.groupingBy(SceneItem::item, java.util.stream.Collectors.counting()));
                java.util.Map<DifferenceContent.Item, Long> right = puzzle.right().stream().collect(
                        java.util.stream.Collectors.groupingBy(SceneItem::item, java.util.stream.Collectors.counting()));
                right.forEach((item, count) -> assertThat(count).as("%s %s", item, where)
                        .isLessThanOrEqualTo(left.getOrDefault(item, 1L)));
            }
        }
    }
}
