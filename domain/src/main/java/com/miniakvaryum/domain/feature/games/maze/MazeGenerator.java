package com.miniakvaryum.domain.feature.games.maze;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Makes a new "Fish rescue" maze for every game (D-139). A random walk with backtracking opens
 * walls until every square is reached, so there is always a way; on Medium and Hard a few more
 * walls are opened, so there are loops and more than one way. The net starts on the left, the gap
 * to the bowl is on the right, and the fish wait far from the start: Easy 7 x 5 squares and one
 * fish, Medium 11 x 6 and two, Hard 14 x 8 and three.
 */
public final class MazeGenerator {

    private record Rules(int cols, int rows, int fish, int extraOpenings) {
    }

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(7, 5, 1, 0),
            Level.MEDIUM, new Rules(11, 6, 2, 3),
            Level.HARD, new Rules(14, 8, 3, 6)));

    /** Columns, rows, fish and extra openings of a level, for tests. */
    public static int[] rulesOf(Level level) {
        Rules r = RULES.get(level);
        return new int[] {r.cols(), r.rows(), r.fish(), r.extraOpenings()};
    }

    public RescueMap make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        Maze maze = new Maze(rules.cols(), rules.rows(), random.nextInt(rules.rows()));
        carve(maze, random);
        openExtra(maze, rules.extraOpenings(), random);
        Cell start = new Cell(0, random.nextInt(rules.rows()));
        return new RescueMap(maze, start, placeFish(maze, start, rules.fish(), random));
    }

    /** Random walk with backtracking: every square once, so the maze has no closed rooms. */
    private static void carve(Maze maze, RandomSource random) {
        boolean[][] seen = new boolean[maze.cols()][maze.rows()];
        Deque<Cell> stack = new ArrayDeque<>();
        Cell first = new Cell(random.nextInt(maze.cols()), random.nextInt(maze.rows()));
        seen[first.col()][first.row()] = true;
        stack.push(first);
        while (!stack.isEmpty()) {
            Cell cell = stack.peek();
            List<Cell> fresh = new ArrayList<>();
            for (Cell next : maze.neighbours(cell)) {
                if (!seen[next.col()][next.row()]) {
                    fresh.add(next);
                }
            }
            if (fresh.isEmpty()) {
                stack.pop();
                continue;
            }
            Cell next = fresh.get(random.nextInt(fresh.size()));
            maze.open(cell, next);
            seen[next.col()][next.row()] = true;
            stack.push(next);
        }
    }

    /** Opens some more inner walls, one at a time, so there are loops. */
    private static void openExtra(Maze maze, int count, RandomSource random) {
        int opened = 0;
        int tries = 0;
        while (opened < count && tries < 500) {
            tries++;
            Cell cell = new Cell(random.nextInt(maze.cols()), random.nextInt(maze.rows()));
            List<Cell> closed = new ArrayList<>();
            for (Cell next : maze.neighbours(cell)) {
                if (!maze.isOpen(cell, next)) {
                    closed.add(next);
                }
            }
            if (closed.isEmpty()) {
                continue;
            }
            maze.open(cell, closed.get(random.nextInt(closed.size())));
            opened++;
        }
    }

    /**
     * Fish wait in the farther half of the maze (by steps from the start), never at the start or in
     * front of the bowl, and never right next to each other.
     */
    private static List<Cell> placeFish(Maze maze, Cell start, int count, RandomSource random) {
        int[][] steps = maze.stepsFrom(start);
        Cell exit = new Cell(maze.cols() - 1, maze.exitRow());
        List<Cell> cells = new ArrayList<>();
        for (int c = 0; c < maze.cols(); c++) {
            for (int r = 0; r < maze.rows(); r++) {
                Cell cell = new Cell(c, r);
                if (!cell.equals(start) && !cell.equals(exit)) {
                    cells.add(cell);
                }
            }
        }
        cells.sort(Comparator.comparingInt((Cell cell) -> steps[cell.col()][cell.row()]).reversed()
                .thenComparingInt(Cell::col).thenComparingInt(Cell::row));
        List<Cell> far = new ArrayList<>(cells.subList(0, Math.max(count, cells.size() / 2)));
        List<Cell> fish = new ArrayList<>();
        while (fish.size() < count && !far.isEmpty()) {
            Cell pick = far.remove(random.nextInt(far.size()));
            boolean nextToOther = fish.stream()
                    .anyMatch(f -> Math.abs(f.col() - pick.col()) + Math.abs(f.row() - pick.row()) < 2);
            if (!nextToOther) {
                fish.add(pick);
            }
        }
        // A small maze could run out of far squares: then the farthest free ones.
        for (Cell cell : cells) {
            if (fish.size() >= count) {
                break;
            }
            if (!fish.contains(cell)) {
                fish.add(cell);
            }
        }
        return fish;
    }
}
