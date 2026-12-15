package com.miniakvaryum.domain.feature.games.api;

/**
 * Difficulty of a game and its coins: 2, 4 or 6 (D-131). Still below a usual task (5 to 20
 * coins), so tasks stay the main way to earn (decision K-4); energy limits how many games a day.
 */
public enum Level {
    EASY(2),
    MEDIUM(4),
    HARD(6);

    private final int coins;

    Level(int coins) {
        this.coins = coins;
    }

    /** Coins for finishing a game on this level, whatever the stars. */
    public int coins() {
        return coins;
    }
}
