package com.miniakvaryum.domain.feature.games.difference;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * The rules of one round of "Spot the difference" (plan C1): taps, mistakes, the pause after
 * wild tapping and hints. Times are seconds since the round began, given by the screen.
 */
public final class DifferenceRound {

    /** Three wrong taps within this time ... */
    static final float WILD_SECONDS = 5f;
    static final int WILD_TAPS = 3;
    /** ... and taps do nothing for this long ("Look carefully!"). */
    static final float PAUSE_SECONDS = 2f;

    private final DifferencePuzzle puzzle;
    private final boolean[] found;
    private final boolean hints;
    private final Deque<Float> misses = new ArrayDeque<>();
    private int foundCount;
    private int mistakes;
    private float pausedUntil = -1f;

    /** What a tap did. */
    public enum Outcome {
        /** A new difference: see {@link Tap#difference()}. */
        FOUND,
        /** A difference that was found before: nothing happens. */
        ALREADY_FOUND,
        /** Nothing there: one mistake. */
        MISS,
        /** Nothing there, and it was the third quick miss: one mistake and a short pause. */
        MISS_AND_PAUSE,
        /** Taps wait during the pause; nothing counts. */
        PAUSED
    }

    /** @param difference index in {@link DifferencePuzzle#differences()}, or -1 */
    public record Tap(Outcome outcome, int difference) {
    }

    /** @param hints true for Easy and Medium */
    public DifferenceRound(DifferencePuzzle puzzle, boolean hints) {
        this.puzzle = Objects.requireNonNull(puzzle, "puzzle");
        this.found = new boolean[puzzle.differences().size()];
        this.hints = hints;
    }

    public DifferencePuzzle puzzle() {
        return puzzle;
    }

    /** A tap at a point of either picture (both are the same size), in scene units. */
    public Tap tap(float x, float y, float now) {
        if (now < pausedUntil) {
            return new Tap(Outcome.PAUSED, -1);
        }
        int already = -1;
        for (int i = 0; i < found.length; i++) {
            if (puzzle.differences().get(i).area().contains(x, y)) {
                if (!found[i]) {
                    found[i] = true;
                    foundCount++;
                    return new Tap(Outcome.FOUND, i);
                }
                already = i;
            }
        }
        if (already >= 0) {
            return new Tap(Outcome.ALREADY_FOUND, already);
        }
        mistakes++;
        misses.addLast(now);
        while (!misses.isEmpty() && misses.peekFirst() < now - WILD_SECONDS) {
            misses.removeFirst();
        }
        if (misses.size() >= WILD_TAPS) {
            misses.clear();
            pausedUntil = now + PAUSE_SECONDS;
            return new Tap(Outcome.MISS_AND_PAUSE, -1);
        }
        return new Tap(Outcome.MISS, -1);
    }

    /** True if this level has the "Hint" button. */
    public boolean hasHints() {
        return hints;
    }

    /**
     * Shows where a difference is that was not found yet; counts as one mistake.
     *
     * @return its index, or empty when there are no hints or nothing is left
     */
    public OptionalInt hint() {
        if (!hints) {
            return OptionalInt.empty();
        }
        for (int i = 0; i < found.length; i++) {
            if (!found[i]) {
                mistakes++;
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }

    public boolean isFound(int difference) {
        return found[difference];
    }

    public int foundCount() {
        return foundCount;
    }

    public int total() {
        return found.length;
    }

    public boolean done() {
        return foundCount == found.length;
    }

    public int mistakes() {
        return mistakes;
    }
}
