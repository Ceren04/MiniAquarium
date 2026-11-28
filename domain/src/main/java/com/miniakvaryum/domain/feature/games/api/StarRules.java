package com.miniakvaryum.domain.feature.games.api;

/** The star rule of every game and level. */
@FunctionalInterface
public interface StarRules {

    StarRule of(GameId game, Level level);
}
