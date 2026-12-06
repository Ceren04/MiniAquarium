package com.miniakvaryum.domain.feature.inventory.api;

/**
 * The fish made from a complete part set (D-091).
 *
 * @param set    the set, e.g. "rainbow"
 * @param fishId id of the new fish
 * @param inBag  true if the aquarium was full and the fish waits in the bag
 */
public record SetFish(String set, String fishId, boolean inBag) {
}
