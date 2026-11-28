package com.miniakvaryum.domain.feature.games.api;

import java.util.Optional;

/**
 * Result of {@link GamesService#start}.
 *
 * @param run            the started game when {@code status} is OK
 * @param minutesToWait  when there is not enough energy: minutes until there is
 */
public record StartResult(Status status, Optional<GameRun> run, int minutesToWait) {

    /** Why a game did or did not start. */
    public enum Status {
        OK,
        /** Not enough energy; nothing was paid. */
        NOT_ENOUGH_ENERGY,
        /** 21:00 to 07:00: the fish are sleeping; nothing was paid. */
        BEDTIME
    }
}
