package com.miniakvaryum.domain.feature.energy;

import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;

/**
 * Where the energy feature gets the level of a fish from.
 *
 * <p>The game passes the real levels ({@code LevelRules.levelOf}, see {@code DomainFeatures} and
 * D-086); {@link #ALL_LEVEL_ONE} is left for tests that want a fixed rate.
 */
@FunctionalInterface
public interface FishLevels {

    /** Every fish counts as level 1. */
    FishLevels ALL_LEVEL_ONE = fish -> 1;

    /** Level of the fish, 1 or more. */
    int levelOf(FishData fish);
}
