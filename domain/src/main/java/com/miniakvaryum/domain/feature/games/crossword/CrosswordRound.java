package com.miniakvaryum.domain.feature.games.crossword;

import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts.Cell;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * The rules of one "Math crossword" (plan C3): an answer is checked at once; a right one locks the
 * cell, a wrong one is a mistake and the cell is empty again.
 */
public final class CrosswordRound {

    private final CrosswordPuzzle puzzle;
    private final Set<Cell> solved = new HashSet<>();
    private int mistakes;

    /** What an answer did. */
    public enum Answer {
        RIGHT,
        WRONG,
        /** Not an empty cell, or solved already: nothing happens. */
        IGNORED
    }

    public CrosswordRound(CrosswordPuzzle puzzle) {
        this.puzzle = Objects.requireNonNull(puzzle, "puzzle");
    }

    public CrosswordPuzzle puzzle() {
        return puzzle;
    }

    public Answer answer(Cell cell, int value) {
        if (!puzzle.blanks().contains(cell) || solved.contains(cell)) {
            return Answer.IGNORED;
        }
        if (puzzle.values().get(cell) == value) {
            solved.add(cell);
            return Answer.RIGHT;
        }
        mistakes++;
        return Answer.WRONG;
    }

    public boolean isSolved(Cell cell) {
        return solved.contains(cell);
    }

    /** True for an empty cell that is not solved yet. */
    public boolean isOpen(Cell cell) {
        return puzzle.blanks().contains(cell) && !solved.contains(cell);
    }

    public int solvedCount() {
        return solved.size();
    }

    public int total() {
        return puzzle.blanks().size();
    }

    public boolean done() {
        return solved.size() == puzzle.blanks().size();
    }

    public int mistakes() {
        return mistakes;
    }
}
