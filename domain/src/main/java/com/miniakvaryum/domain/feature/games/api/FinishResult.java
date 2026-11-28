package com.miniakvaryum.domain.feature.games.api;

/**
 * Result of {@link GamesService#finish}, for the result card.
 *
 * @param newBest true when this game beat the old record: more stars, or the same stars with
 *                fewer mistakes (the first finished game is not a "new best")
 */
public record FinishResult(int stars, int coins, boolean newBest, GameRecord record) {
}
