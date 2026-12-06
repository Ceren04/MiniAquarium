package com.miniakvaryum.domain.feature.aquarium;

import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import java.util.List;

/**
 * Tunable numbers of fish behavior and growth.
 *
 * @param initialFishTypes the fish of a new game, one type per fish, in order
 * @param detectRange      a fish notices a free pellet within this distance
 * @param eatRange         a fish can start eating a pellet within this distance
 * @param slowSpeed        speed of SLOW_MOVE in units per second
 * @param dashSpeed        speed of DASH in units per second
 * @param slowDurationS    duration of one SLOW_MOVE in seconds
 * @param dashDurationS    duration of one DASH in seconds
 * @param idleMinS         shortest IDLE in seconds
 * @param idleMaxS         longest IDLE in seconds
 * @param eatDurationS     duration of EAT in seconds
 * @param level2Feeds      feedings needed for level 2
 * @param level2Hours      hours in the aquarium needed for level 2 (both conditions must hold)
 * @param level3Feeds      feedings needed for level 3
 * @param level3Hours      hours in the aquarium needed for level 3 (both conditions must hold)
 * @param weights          action weights per situation
 */
public record FishConfig(List<FishType> initialFishTypes, double detectRange, double eatRange,
        double slowSpeed, double dashSpeed, double slowDurationS, double dashDurationS,
        double idleMinS, double idleMaxS, double eatDurationS,
        int level2Feeds, int level2Hours, int level3Feeds, int level3Hours, ActionWeights weights) {

    public FishConfig {
        initialFishTypes = List.copyOf(initialFishTypes);
        if (initialFishTypes.isEmpty()) {
            throw new IllegalArgumentException("a new game needs at least one fish");
        }
    }

    /** How many fish a new game starts with. */
    public int initialFishCount() {
        return initialFishTypes.size();
    }

    /** The same numbers with other fish for a new game (for tests and tuning). */
    public FishConfig withInitialFishTypes(List<FishType> types) {
        return new FishConfig(types, detectRange, eatRange, slowSpeed, dashSpeed, slowDurationS, dashDurationS,
                idleMinS, idleMaxS, eatDurationS, level2Feeds, level2Hours, level3Feeds, level3Hours, weights);
    }

    /** The values from the specification; a new account starts with one salmon (D-110). */
    public static FishConfig defaults() {
        return new FishConfig(List.of(FishType.SALMON),
                300, 70, 40, 160, 3.0, 1.0, 1.0, 2.5, 1.5, 20, 48, 100, 300, ActionWeights.defaults());
    }
}
