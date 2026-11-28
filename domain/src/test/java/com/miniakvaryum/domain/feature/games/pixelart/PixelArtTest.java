package com.miniakvaryum.domain.feature.games.pixelart;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.pixelart.PixelBoard.Paint;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Plan C2: the pictures, painting, mistakes and the choice of the picture. */
class PixelArtTest {

    private static final List<PixelPattern> ALL = PixelContent.defaults();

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
    void fivePicturesPerLevelWithTheSizeAndColorsOfThePlan() {
        int[] sizes = {10, 14, 18};
        int[] colors = {4, 6, 8};
        for (Level level : Level.values()) {
            List<PixelPattern> ofLevel = ALL.stream().filter(p -> p.level() == level).toList();
            assertThat(ofLevel).hasSize(5);
            for (PixelPattern p : ofLevel) {
                assertThat(p.size()).as(p.name()).isEqualTo(sizes[level.ordinal()]);
                assertThat(p.colors()).as(p.name()).hasSize(colors[level.ordinal()]);
                Set<Integer> used = new HashSet<>();
                for (int y = 0; y < p.size(); y++) {
                    for (int x = 0; x < p.size(); x++) {
                        used.add(p.cell(y, x));
                    }
                }
                assertThat(used).as(p.name() + " uses every color").hasSize(colors[level.ordinal()] + 1);
            }
        }
    }

    @Test
    void paintingTheWholePictureFinishesWithoutMistakes() {
        for (PixelPattern p : ALL) {
            PixelBoard board = new PixelBoard(p);
            Paint last = null;
            for (int y = 0; y < p.size(); y++) {
                for (int x = 0; x < p.size(); x++) {
                    if (p.cell(y, x) != PixelBoard.WATER) {
                        last = board.paint(y, x, p.cell(y, x));
                    }
                }
            }
            assertThat(last).as(p.name()).isEqualTo(Paint.FINISHED);
            assertThat(board.mistakes()).isZero();
            assertThat(board.rightCells()).isEqualTo(board.paintedCellsOfPicture());
        }
    }

    @Test
    void wrongColorsCountEachTimeErasingNever() {
        PixelPattern fish = ALL.get(0);
        PixelBoard board = new PixelBoard(fish);
        int[] cell = firstColored(fish);
        int wrongColor = fish.cell(cell[0], cell[1]) == 1 ? 2 : 1;
        assertThat(board.paint(cell[0], cell[1], wrongColor)).isEqualTo(Paint.MISTAKE);
        assertThat(board.paint(cell[0], cell[1], wrongColor)).isEqualTo(Paint.UNCHANGED);
        assertThat(board.paint(cell[0], cell[1], PixelBoard.WATER)).isEqualTo(Paint.ERASED);
        assertThat(board.paint(cell[0], cell[1], wrongColor)).isEqualTo(Paint.MISTAKE);
        assertThat(board.mistakes()).isEqualTo(2);
        assertThat(board.wrongCells()).hasSize(1);
        // Painting water cells is a mistake too; erasing them again is not.
        assertThat(board.paint(0, 0, 1)).isEqualTo(Paint.MISTAKE);
        assertThat(board.paint(0, 0, PixelBoard.WATER)).isEqualTo(Paint.ERASED);
        assertThat(board.mistakes()).isEqualTo(3);
        assertThat(board.paint(cell[0], cell[1], fish.cell(cell[0], cell[1]))).isEqualTo(Paint.RIGHT);
        assertThat(board.wrongCells()).isEmpty();
        assertThat(board.finished()).isFalse();
    }

    @Test
    void neverTheSamePictureTwiceInARow() {
        PixelPicker picker = new PixelPicker(ALL);
        RandomSource random = seeded(3);
        Set<String> seen = new HashSet<>();
        PixelPattern before = picker.next(Level.HARD, random);
        for (int i = 0; i < 200; i++) {
            PixelPattern now = picker.next(Level.HARD, random);
            assertThat(now).isNotEqualTo(before);
            assertThat(now.level()).isEqualTo(Level.HARD);
            seen.add(now.name());
            before = now;
        }
        assertThat(seen).hasSize(5);
    }

    private static int[] firstColored(PixelPattern p) {
        for (int y = 0; y < p.size(); y++) {
            for (int x = 0; x < p.size(); x++) {
                if (p.cell(y, x) != PixelBoard.WATER) {
                    return new int[] {y, x};
                }
            }
        }
        throw new AssertionError();
    }
}
