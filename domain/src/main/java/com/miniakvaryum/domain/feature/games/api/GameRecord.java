package com.miniakvaryum.domain.feature.games.api;

/**
 * The best results of one game on one level.
 *
 * @param bestMillis shortest time of a finished game, 0 when none
 */
public record GameRecord(int bestStars, int leastMistakes, long bestMillis, int finished) {

    static final GameRecord NONE = new GameRecord(0, 0, 0, 0);
}
