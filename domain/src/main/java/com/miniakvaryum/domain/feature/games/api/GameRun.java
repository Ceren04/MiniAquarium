package com.miniakvaryum.domain.feature.games.api;

/**
 * One started game. Its energy is paid; it ends with {@link GamesService#finish} or
 * {@link GamesService#quit}.
 *
 * @param number counts all runs of this child; used in the refIds {@code game:<number>}
 */
public record GameRun(long number, GameId game, Level level) {
}
