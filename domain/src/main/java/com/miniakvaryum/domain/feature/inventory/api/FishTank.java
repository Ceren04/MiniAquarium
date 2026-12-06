package com.miniakvaryum.domain.feature.inventory.api;

import java.util.List;

/**
 * What the inventory needs from the aquarium: which fish swim and which rest, a way to put a
 * new fish in, and a way to move a fish between the water and the bag. The feature connects it to
 * {@code AquariumWorld}; tests can use simple lists.
 */
public interface FishTank {

    /** Ids of the swimming fish, in the fixed order. */
    List<String> fishIds();

    /** Ids of every fish, swimming or resting, in the fixed order. */
    List<String> allFishIds();

    /** Ids of the resting fish, in the fixed order. */
    List<String> restingFishIds();

    /** Puts one new fish into the aquarium and gives its id. */
    String addFish();

    /** Takes a swimming fish out of the water to rest. */
    void rest(String fishId);

    /** Puts a resting fish back into the water. */
    void wake(String fishId);
}
