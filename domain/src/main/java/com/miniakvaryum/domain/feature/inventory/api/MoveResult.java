package com.miniakvaryum.domain.feature.inventory.api;

/** Outcome of moving a fish between the aquarium and the bag (D-090). */
public enum MoveResult {
    /** The fish moved. */
    MOVED,
    /** It is the last swimming fish; the aquarium is never left empty. */
    LAST_FISH,
    /** Every place in the aquarium is taken; the fish stays in the bag. */
    AQUARIUM_FULL
}
