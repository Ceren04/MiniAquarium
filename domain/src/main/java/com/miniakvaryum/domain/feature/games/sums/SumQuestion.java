package com.miniakvaryum.domain.feature.games.sums;

import java.util.List;

/**
 * One question of "Sea sums" (plan B2): {@code a + b = c}, either shown as two groups of sea
 * creatures or as digits; in a "missing" question the child finds {@code b} in
 * {@code a + ? = c} instead of {@code c}.
 *
 * @param kind     the creature of the pictures ({@code count-<kind>.png}); unused for digits
 * @param pictures true: groups of creatures; false: digits
 * @param missing  true: the answer is {@code b}; false: the answer is the sum
 * @param options  the answer bubbles, in the order they are shown; one of them is the answer
 */
public record SumQuestion(int a, int b, String kind, boolean pictures, boolean missing, List<Integer> options) {

    public SumQuestion {
        options = List.copyOf(options);
    }

    public int sum() {
        return a + b;
    }

    public int answer() {
        return missing ? b : a + b;
    }
}
