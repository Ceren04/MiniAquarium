package com.miniakvaryum.domain.feature.games.sums;

import java.util.List;

/**
 * One question of "Sea sums" (plan B2, changed by D-075): {@code a + b = c}, always shown as
 * groups of sea creatures. Usually the child finds the sum; in Hard some questions hide one of
 * the two groups instead: "picture + ? = picture" or "? + picture = picture".
 *
 * @param kind    the creature of the pictures ({@code count-<kind>.png})
 * @param asked   which part the child finds
 * @param options the answer bubbles, in the order they are shown; one of them is the answer
 */
public record SumQuestion(int a, int b, String kind, Asked asked, List<Integer> options) {

    /** The part of {@code a + b = c} that is a "?". */
    public enum Asked {
        /** a + b = ? */
        SUM,
        /** ? + b = c */
        FIRST,
        /** a + ? = c */
        SECOND
    }

    public SumQuestion {
        options = List.copyOf(options);
    }

    public int sum() {
        return a + b;
    }

    public int answer() {
        return switch (asked) {
            case SUM -> a + b;
            case FIRST -> a;
            case SECOND -> b;
        };
    }
}
