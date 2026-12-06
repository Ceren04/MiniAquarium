package com.miniakvaryum.domain.feature.inventory.api;

import java.util.Objects;

/**
 * Answer of the shop.
 *
 * @param status       what happened
 * @param missingCoins coins still missing; only above 0 for {@link PurchaseStatus#NOT_ENOUGH_COINS}
 */
public record PurchaseResult(PurchaseStatus status, long missingCoins) {

    public PurchaseResult {
        Objects.requireNonNull(status, "status");
    }

    static PurchaseResult of(PurchaseStatus status) {
        return new PurchaseResult(status, 0);
    }

    /** True if the purchase happened. */
    public boolean bought() {
        return status == PurchaseStatus.BOUGHT;
    }
}
