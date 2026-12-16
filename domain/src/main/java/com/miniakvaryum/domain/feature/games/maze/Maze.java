package com.miniakvaryum.domain.feature.games.maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * The walls of a "Fish rescue" maze (D-139): a grid of squares with walls between them and all
 * around, except one gap in the right wall where the bowl stands. Built by {@link MazeGenerator};
 * every square can be reached from every other.
 */
public final class Maze {

    private final int cols;
    private final int rows;
    /** openRight[c][r]: no wall between (c, r) and (c + 1, r). */
    private final boolean[][] openRight;
    /** openUp[c][r]: no wall between (c, r) and (c, r + 1). */
    private final boolean[][] openUp;
    private final int exitRow;

    Maze(int cols, int rows, int exitRow) {
        this.cols = cols;
        this.rows = rows;
        this.exitRow = exitRow;
        this.openRight = new boolean[cols][rows];
        this.openUp = new boolean[cols][rows];
    }

    public int cols() {
        return cols;
    }

    public int rows() {
        return rows;
    }

    /** The row of the gap in the right wall, where the bowl is. */
    public int exitRow() {
        return exitRow;
    }

    /** Whether there is a wall on the right side of a square (the outer wall too, but not the gap). */
    public boolean wallRight(int col, int row) {
        if (col == cols - 1) {
            return row != exitRow;
        }
        return !openRight[col][row];
    }

    /** Whether there is a wall on the top side of a square (the outer wall too). */
    public boolean wallUp(int col, int row) {
        return row == rows - 1 || !openUp[col][row];
    }

    public boolean wallLeft(int col, int row) {
        return col == 0 || wallRight(col - 1, row);
    }

    public boolean wallDown(int col, int row) {
        return row == 0 || wallUp(col, row - 1);
    }

    void open(Cell a, Cell b) {
        if (a.row() == b.row()) {
            openRight[Math.min(a.col(), b.col())][a.row()] = true;
        } else {
            openUp[a.col()][Math.min(a.row(), b.row())] = true;
        }
    }

    boolean isOpen(Cell a, Cell b) {
        if (a.row() == b.row()) {
            return !wallRight(Math.min(a.col(), b.col()), a.row());
        }
        return !wallUp(a.col(), Math.min(a.row(), b.row()));
    }

    /** The squares next to one, inside the maze, whether a wall is between them or not. */
    List<Cell> neighbours(Cell cell) {
        List<Cell> list = new ArrayList<>(4);
        if (cell.col() > 0) {
            list.add(new Cell(cell.col() - 1, cell.row()));
        }
        if (cell.col() < cols - 1) {
            list.add(new Cell(cell.col() + 1, cell.row()));
        }
        if (cell.row() > 0) {
            list.add(new Cell(cell.col(), cell.row() - 1));
        }
        if (cell.row() < rows - 1) {
            list.add(new Cell(cell.col(), cell.row() + 1));
        }
        return list;
    }

    /** The squares reachable from one in a single step, without crossing a wall. */
    public List<Cell> reachable(Cell cell) {
        List<Cell> list = new ArrayList<>(4);
        for (Cell next : neighbours(cell)) {
            if (isOpen(cell, next)) {
                list.add(next);
            }
        }
        return list;
    }

    /** Steps from a square to every square ({@code -1}: not reachable), as [col][row]. */
    public int[][] stepsFrom(Cell from) {
        int[][] steps = new int[cols][rows];
        for (int[] column : steps) {
            Arrays.fill(column, -1);
        }
        Deque<Cell> queue = new ArrayDeque<>();
        steps[from.col()][from.row()] = 0;
        queue.add(from);
        while (!queue.isEmpty()) {
            Cell cell = queue.poll();
            for (Cell next : reachable(cell)) {
                if (steps[next.col()][next.row()] < 0) {
                    steps[next.col()][next.row()] = steps[cell.col()][cell.row()] + 1;
                    queue.add(next);
                }
            }
        }
        return steps;
    }

    /** A shortest way from one square to another, both included. */
    public List<Cell> way(Cell from, Cell to) {
        int[][] steps = stepsFrom(to);
        List<Cell> way = new ArrayList<>();
        Cell cell = from;
        way.add(cell);
        while (!cell.equals(to)) {
            Cell best = null;
            for (Cell next : reachable(cell)) {
                if (steps[next.col()][next.row()] == steps[cell.col()][cell.row()] - 1) {
                    best = next;
                    break;
                }
            }
            if (best == null) {
                break;
            }
            cell = best;
            way.add(cell);
        }
        return Collections.unmodifiableList(way);
    }

    /** How many openings there are between squares (a maze without loops has squares - 1). */
    public int openings() {
        int count = 0;
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (c < cols - 1 && openRight[c][r]) {
                    count++;
                }
                if (r < rows - 1 && openUp[c][r]) {
                    count++;
                }
            }
        }
        return count;
    }
}
