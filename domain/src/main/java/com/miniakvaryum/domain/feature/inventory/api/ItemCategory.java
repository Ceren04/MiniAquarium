package com.miniakvaryum.domain.feature.inventory.api;

/** The four kinds of things the inventory holds. */
public enum ItemCategory {
    /** Worn by a fish; one fish wears at most one, and one accessory is worn by at most one fish. */
    ACCESSORY,
    /** Put on the sand of the aquarium. */
    DECORATION,
    /** A fish. Bought fish swim in the aquarium at once; trophy fish are kept in the collection. */
    FISH,
    /** One part of a fish set (head, body, fin, tail); only from the trophy road. */
    FISH_PART
}
