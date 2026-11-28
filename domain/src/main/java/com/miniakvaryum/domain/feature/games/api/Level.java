package com.miniakvaryum.domain.feature.games.api;

/** Difficulty of a game. The reward is small on purpose (decision K-4): 1, 2 or 3 coins. */
public enum Level {
    EASY(1),
    MEDIUM(2),
    HARD(3);

    private final int coins;

    Level(int coins) {
        this.coins = coins;
    }

    /** Coins for finishing a game on this level, whatever the stars. */
    public int coins() {
        return coins;
    }
}
