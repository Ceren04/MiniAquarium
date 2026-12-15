package com.miniakvaryum.domain.feature.inventory.api;

/** Outcome of a purchase in the shop (UC-5). Only {@link #BOUGHT} changes anything. */
public enum PurchaseStatus {
    /** The coins were taken and the thing is now owned (or the aquarium got a new place). */
    BOUGHT,
    /** Not enough coins; {@link PurchaseResult#missingCoins()} says how many are missing (UC-5, 5a). */
    NOT_ENOUGH_COINS,
    /** A fish was chosen but every place in the aquarium is taken (UC-5, 5b). */
    AQUARIUM_FULL,
    /** A thing that exists only once (none at the moment in the shop) is already owned. */
    ALREADY_OWNED,
    /** There is already one copy of this accessory for every place in the aquarium (D-123). */
    ACCESSORY_LIMIT,
    /** The aquarium already has the most places there can be. */
    CAPACITY_AT_MAXIMUM,
    /** The id is unknown or the thing is not sold (trophy road only). */
    NOT_FOR_SALE
}
