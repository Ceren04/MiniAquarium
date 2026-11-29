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

    /**
     * Colors of one picture and the water must be easy to tell apart (difference in the CIELAB
     * color space of at least 25; 2 is barely visible, 50 is a clear difference).
     */
    @Test
    void theColorsOfAPictureAreClearlyDifferent() {
        for (PixelPattern p : ALL) {
            List<Integer> colors = new java.util.ArrayList<>(p.colors());
            colors.add(PixelPattern.WATER_RGB);
            for (int i = 0; i < colors.size(); i++) {
                for (int j = i + 1; j < colors.size(); j++) {
                    assertThat(deltaE(colors.get(i), colors.get(j)))
                            .as("%s: %06X and %06X", p.name(), colors.get(i), colors.get(j))
                            .isGreaterThanOrEqualTo(25.0);
                }
            }
        }
    }

    private static double deltaE(int a, int b) {
        double[] x = lab(a);
        double[] y = lab(b);
        return Math.sqrt(Math.pow(x[0] - y[0], 2) + Math.pow(x[1] - y[1], 2) + Math.pow(x[2] - y[2], 2));
    }

    private static double[] lab(int rgb) {
        double r = linear((rgb >> 16) & 0xff);
        double g = linear((rgb >> 8) & 0xff);
        double b = linear(rgb & 0xff);
        double x = f((0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047);
        double y = f(0.2126 * r + 0.7152 * g + 0.0722 * b);
        double z = f((0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883);
        return new double[] {116 * y - 16, 500 * (x - y), 200 * (y - z)};
    }

    private static double linear(int c) {
        double u = c / 255.0;
        return u > 0.04045 ? Math.pow((u + 0.055) / 1.055, 2.4) : u / 12.92;
    }

    private static double f(double t) {
        return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116;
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

    /** D-082: the try-out froze when erasing the last wrong cell finished the picture. */
    @Test
    void erasingTheLastWrongCellFinishes() {
        for (PixelPattern p : ALL) {
            PixelBoard board = new PixelBoard(p);
            int[] water = null;
            for (int y = 0; y < p.size() && water == null; y++) {
                for (int x = 0; x < p.size() && water == null; x++) {
                    if (p.cell(y, x) == PixelBoard.WATER) {
                        water = new int[] {y, x};
                    }
                }
            }
            assertThat(board.paint(water[0], water[1], 1)).isEqualTo(Paint.MISTAKE);
            for (int y = 0; y < p.size(); y++) {
                for (int x = 0; x < p.size(); x++) {
                    if (p.cell(y, x) != PixelBoard.WATER) {
                        assertThat(board.paint(y, x, p.cell(y, x))).isEqualTo(Paint.RIGHT);
                    }
                }
            }
            assertThat(board.finished()).isFalse();
            assertThat(board.paint(water[0], water[1], PixelBoard.WATER)).as(p.name()).isEqualTo(Paint.FINISHED);
            assertThat(board.finished()).isTrue();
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

    @Test
    void everyPictureOnceInEveryFiveGames() {
        PixelPicker picker = new PixelPicker(ALL);
        RandomSource random = seeded(11);
        for (int round = 0; round < 20; round++) {
            Set<String> five = new HashSet<>();
            for (int i = 0; i < 5; i++) {
                five.add(picker.next(Level.EASY, random).name());
            }
            assertThat(five).hasSize(5);
        }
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
