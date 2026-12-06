package com.miniakvaryum.domain.feature.inventory.api;

import java.util.List;

/**
 * What the inventory needs from the aquarium: which fish swim in it, and a way to put a new fish
 * in. The feature connects it to {@code AquariumWorld}; tests can use a simple list.
 */
public interface FishTank {

    /** Ids of the fish in the aquarium, in a stable order. */
    List<String> fishIds();

    /** Puts one new fish into the aquarium. */
    void addFish();
}
