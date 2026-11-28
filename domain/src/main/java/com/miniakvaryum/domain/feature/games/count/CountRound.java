package com.miniakvaryum.domain.feature.games.count;

import java.util.Objects;

/**
 * The rules of one "Count the fish" game (plan B1): a number dropped on the jar with that many
 * creatures sticks to its label; on another jar it is a mistake and floats back. When every jar
 * of a screen has its number, the next screen comes.
 */
public final class CountRound {

    private final CountPuzzle puzzle;
    private int screen;
    private boolean[] labelled;
    private int labelledTotal;
    private int mistakes;

    /** What a drop did. */
    public enum Drop { RIGHT, SCREEN_DONE, GAME_DONE, WRONG, IGNORED }

    public CountRound(CountPuzzle puzzle) {
        this.puzzle = Objects.requireNonNull(puzzle, "puzzle");
        this.labelled = new boolean[puzzle.screens().get(0).jars().size()];
    }

    public CountPuzzle puzzle() {
        return puzzle;
    }

    /** The screen being played, from 0. */
    public int screenIndex() {
        return screen;
    }

    public CountPuzzle.Screen screen() {
        return puzzle.screens().get(screen);
    }

    /** Drops the number {@code value} on jar {@code jar} of the current screen. */
    public Drop drop(int value, int jar) {
        if (done() || labelled[jar]) {
            return Drop.IGNORED;
        }
        if (screen().jars().get(jar).count() != value) {
            mistakes++;
            return Drop.WRONG;
        }
        labelled[jar] = true;
        labelledTotal++;
        for (boolean l : labelled) {
            if (!l) {
                return Drop.RIGHT;
            }
        }
        if (screen + 1 == puzzle.screens().size()) {
            screen++;
            return Drop.GAME_DONE;
        }
        screen++;
        labelled = new boolean[screen().jars().size()];
        return Drop.SCREEN_DONE;
    }

    public boolean isLabelled(int jar) {
        return !done() && labelled[jar];
    }

    public boolean done() {
        return screen >= puzzle.screens().size();
    }

    public int labelledTotal() {
        return labelledTotal;
    }

    public int total() {
        return puzzle.jarCount();
    }

    public int mistakes() {
        return mistakes;
    }
}
