package com.miniakvaryum.domain.feature.games.pixelart;

import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.List;
import java.util.Objects;

/**
 * One picture to copy in "Pixel art". Cell values: 0 is water, 1 to n are the colors in the
 * order of {@link #colors()}.
 *
 * @param name   shown nowhere; for tests and the save
 * @param motion how the finished picture moves for a moment
 */
public record PixelPattern(String name, Level level, Motion motion, List<Integer> colors, int[][] cells) {

    /** The color of water cells, 0xRRGGBB. Every color of a picture must be easy to tell from it. */
    public static final int WATER_RGB = 0x96CDF0;

    /** How a finished picture comes to life. */
    public enum Motion { SWIM, WALK, SPIN, BOB, PUFF, PULSE, SWING, SHAKE, GLOW, SWAY }

    /**
     * @param swatches one entry per color: its letter followed by the color as 6 hex digits
     * @param rows     the picture, one string per row from the top, {@code .} for water
     */
    PixelPattern(String name, Level level, Motion motion, List<String> swatches, List<String> rows) {
        this(name, level, motion, swatches.stream().map(s -> Integer.parseInt(s.substring(1), 16)).toList(),
                cells(swatches, rows));
    }

    public PixelPattern {
        Objects.requireNonNull(name, "name");
        colors = List.copyOf(colors);
        for (int[] row : cells) {
            if (row.length != cells.length) {
                throw new IllegalArgumentException(name + ": the picture must be square");
            }
        }
    }

    private static int[][] cells(List<String> swatches, List<String> rows) {
        String letters = swatches.stream().map(s -> s.substring(0, 1)).reduce("", String::concat);
        int[][] cells = new int[rows.size()][];
        for (int y = 0; y < rows.size(); y++) {
            String row = rows.get(y);
            cells[y] = new int[row.length()];
            for (int x = 0; x < row.length(); x++) {
                char c = row.charAt(x);
                int index = c == '.' ? 0 : letters.indexOf(c) + 1;
                if (index == 0 && c != '.') {
                    throw new IllegalArgumentException("unknown color '" + c + "' in " + rows);
                }
                cells[y][x] = index;
            }
        }
        return cells;
    }

    /** Cells per row and per column. */
    public int size() {
        return cells.length;
    }

    /** The color of a cell; row 0 is the top. */
    public int cell(int row, int column) {
        return cells[row][column];
    }

    /** The color 1 to n as 0xRRGGBB. */
    public int rgb(int color) {
        return colors.get(color - 1);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PixelPattern p && p.name.equals(name) && p.level == level;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, level);
    }

    @Override
    public String toString() {
        return "PixelPattern[" + name + ", " + level + "]";
    }
}
