package com.miniakvaryum.domain.feature.games.difference;

import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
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
    private final boolean[] hinted;
    private static final Map<Level, Integer> HINTS = new EnumMap<>(Map.of(
            Level.EASY, 1, Level.MEDIUM, 1, Level.HARD, 2));

    private final int hints;
    private int hintsUsed;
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

    /** @param hints how many times "Hint" may be used in this round ({@link #hintsOf}) */
    public DifferenceRound(DifferencePuzzle puzzle, int hints) {
        if (hints < 0) {
            throw new IllegalArgumentException("hints < 0");
        }
        this.puzzle = Objects.requireNonNull(puzzle, "puzzle");
        this.found = new boolean[puzzle.differences().size()];
        this.hinted = new boolean[found.length];
        this.hints = hints;
    }

    /** Hints of a round on this level: Easy 1, Medium 1, Hard 2 (D-082). */
    public static int hintsOf(Level level) {
        return HINTS.get(level);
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

    /** True if this round has the "Hint" button. */
    public boolean hasHints() {
        return hints > 0;
    }

    /** Hints that may still be used. */
    public int hintsLeft() {
        return hints - hintsUsed;
    }

    /**
     * Shows where a difference is that was not found yet; counts as one mistake.
     *
     * @return its index, or empty when no hint is left or nothing is left to find
     */
    public OptionalInt hint() {
        if (hintsLeft() == 0) {
            return OptionalInt.empty();
        }
        // A difference that was not shown yet, so a second hint is not wasted on the same one.
        int pick = firstOpen(true);
        if (pick < 0) {
            pick = firstOpen(false);
        }
        if (pick < 0) {
            return OptionalInt.empty();
        }
        hinted[pick] = true;
        mistakes++;
        hintsUsed++;
        return OptionalInt.of(pick);
    }

    /** The first difference not found yet (and not hinted yet, if asked), or -1. */
    private int firstOpen(boolean notHinted) {
        for (int i = 0; i < found.length; i++) {
            if (!found[i] && !(notHinted && hinted[i])) {
                return i;
            }
        }
        return -1;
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
