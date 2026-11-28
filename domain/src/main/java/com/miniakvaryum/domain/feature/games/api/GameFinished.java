package com.miniakvaryum.domain.feature.games.api;

/** A game was finished and paid. For stats and later achievements. */
public record GameFinished(GameRun run, int stars, int mistakes) {
}
