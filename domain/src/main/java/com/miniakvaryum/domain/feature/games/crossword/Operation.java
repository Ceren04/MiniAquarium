package com.miniakvaryum.domain.feature.games.crossword;

/** The four kinds of sums. Results are never negative and a division always works out. */
public enum Operation {
    PLUS('+'),
    MINUS('−'),
    TIMES('×'),
    DIVIDE('÷');

    private final char symbol;

    Operation(char symbol) {
        this.symbol = symbol;
    }

    /** The sign as it is shown: + − × ÷. */
    public char symbol() {
        return symbol;
    }

    /** a op b, or -1 when it is not allowed (negative or not a whole number). */
    public int apply(int a, int b) {
        return switch (this) {
            case PLUS -> a + b;
            case MINUS -> a - b >= 0 ? a - b : -1;
            case TIMES -> a * b;
            case DIVIDE -> b != 0 && a % b == 0 ? a / b : -1;
        };
    }
}
