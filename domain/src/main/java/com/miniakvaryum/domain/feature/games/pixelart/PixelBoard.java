package com.miniakvaryum.domain.feature.games.pixelart;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The grid the child paints in "Pixel art" (plan C2). It starts as water; a cell gets the chosen
 * color; the eraser turns it back into water. Painting a cell in a color that is not the one of
 * the picture is a mistake, every time; erasing is never a mistake. The picture is finished when
 * every cell is the same as in the picture.
 */
public final class PixelBoard {

    /** The color number of the eraser and of water. */
    public static final int WATER = 0;

    private final PixelPattern pattern;
    private final int[][] cells;
    private int mistakes;
    private int wrong;

    /** What painting one cell did. */
    public enum Paint {
        /** The cell had that color already: nothing happens. */
        UNCHANGED,
        /** The cell now has the color of the picture. */
        RIGHT,
        /** The cell now has another color than in the picture: one mistake. */
        MISTAKE,
        /** The eraser made the cell water again. */
        ERASED,
        /** The picture is finished: the last cell was painted right, or the last wrong one erased. */
        FINISHED
    }

    public PixelBoard(PixelPattern pattern) {
        this.pattern = Objects.requireNonNull(pattern, "pattern");
        this.cells = new int[pattern.size()][pattern.size()];
        for (int y = 0; y < pattern.size(); y++) {
            for (int x = 0; x < pattern.size(); x++) {
                if (pattern.cell(y, x) != WATER) {
                    wrong++;
                }
            }
        }
    }

    public PixelPattern pattern() {
        return pattern;
    }

    /**
     * Paints a cell; {@link #WATER} is the eraser.
     *
     * @param row 0 is the top
     */
    public Paint paint(int row, int column, int color) {
        if (color < 0 || color > pattern.colors().size()) {
            throw new IllegalArgumentException("no color " + color);
        }
        int before = cells[row][column];
        if (before == color || finished()) {
            return Paint.UNCHANGED;
        }
        int wanted = pattern.cell(row, column);
        if (before != wanted) {
            wrong--;
        }
        cells[row][column] = color;
        if (color != wanted) {
            wrong++;
        }
        if (wrong == 0) {
            // Also when erasing the last wrong cell finishes the picture (D-082: before, the game
            // stopped there and waited for ever).
            return Paint.FINISHED;
        }
        if (color == WATER) {
            return Paint.ERASED;
        }
        if (color != wanted) {
            mistakes++;
            return Paint.MISTAKE;
        }
        return Paint.RIGHT;
    }

    /** The color of a cell now. */
    public int cell(int row, int column) {
        return cells[row][column];
    }

    /** For "Check": every cell that is not like the picture (painted wrong or still missing). */
    public List<int[]> wrongCells() {
        List<int[]> result = new ArrayList<>();
        for (int y = 0; y < pattern.size(); y++) {
            for (int x = 0; x < pattern.size(); x++) {
                if (cells[y][x] != pattern.cell(y, x) && cells[y][x] != WATER) {
                    result.add(new int[] {y, x});
                }
            }
        }
        return result;
    }

    /** Cells of the picture that are still water. */
    public int missingCells() {
        int missing = 0;
        for (int y = 0; y < pattern.size(); y++) {
            for (int x = 0; x < pattern.size(); x++) {
                if (cells[y][x] == WATER && pattern.cell(y, x) != WATER) {
                    missing++;
                }
            }
        }
        return missing;
    }

    /** Cells that are like the picture and not water, for "12 / 40". */
    public int rightCells() {
        int right = 0;
        for (int y = 0; y < pattern.size(); y++) {
            for (int x = 0; x < pattern.size(); x++) {
                if (cells[y][x] != WATER && cells[y][x] == pattern.cell(y, x)) {
                    right++;
                }
            }
        }
        return right;
    }

    /** Cells of the picture that are not water. */
    public int paintedCellsOfPicture() {
        int count = 0;
        for (int y = 0; y < pattern.size(); y++) {
            for (int x = 0; x < pattern.size(); x++) {
                if (pattern.cell(y, x) != WATER) {
                    count++;
                }
            }
        }
        return count;
    }

    public boolean finished() {
        return wrong == 0;
    }

    public int mistakes() {
        return mistakes;
    }
}
