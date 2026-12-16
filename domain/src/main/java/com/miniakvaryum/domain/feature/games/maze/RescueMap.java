package com.miniakvaryum.domain.feature.games.maze;

import java.util.List;

/**
 * One "Fish rescue" game (D-139): the maze, the square where the net starts, and the squares
 * where fish wait to be caught and brought to the bowl behind the gap in the right wall.
 */
public record RescueMap(Maze maze, Cell start, List<Cell> fish) {

    public RescueMap {
        fish = List.copyOf(fish);
    }

    /** The square in front of the bowl (inside the maze, next to the gap). */
    public Cell exit() {
        return new Cell(maze.cols() - 1, maze.exitRow());
    }
}
