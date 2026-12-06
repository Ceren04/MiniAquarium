package com.miniakvaryum.domain.feature.aquarium.api.fish;

import com.miniakvaryum.domain.feature.aquarium.FishConfig;

/**
 * Works out the level of a fish. The level is derived from feed count and age every time it is
 * needed; it is never stored.
 *
 * <p>Specification section 7.7. Tests: {@code LevelRulesTest}.
 */
public final class LevelRules {

    private static final long MILLIS_PER_HOUR = 3_600_000L;

    private LevelRules() {
    }

    /**
     * Returns the level (1, 2 or 3) of a fish.
     *
     * <p>Hours are whole hours ({@code aquariumMillis / 3_600_000}); a started hour does not
     * count. Level 3 needs {@code level3Feeds} feeds AND {@code level3Hours} hours; otherwise
     * level 2 needs {@code level2Feeds} feeds AND {@code level2Hours} hours; otherwise level 1.
     */
    public static int levelOf(int feedCount, long aquariumMillis, FishConfig config) {
        long hours = aquariumMillis / MILLIS_PER_HOUR;
        if (feedCount >= config.level3Feeds() && hours >= config.level3Hours()) {
            return 3;
        }
        if (feedCount >= config.level2Feeds() && hours >= config.level2Hours()) {
            return 2;
        }
        return 1;
    }
}
