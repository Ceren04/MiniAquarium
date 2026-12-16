package com.miniakvaryum.domain.feature.inventory.api;

/**
 * What opening a surprise box did (D-145).
 *
 * @param status {@link PurchaseStatus#BOUGHT} if the box was paid and opened; otherwise why not
 * @param itemId the thing that came out, or null if the box was not opened
 * @param fishId the new fish, for a fish box; otherwise null
 */
public record SurpriseResult(PurchaseStatus status, String itemId, String fishId) {

    static SurpriseResult refused(PurchaseStatus status) {
        return new SurpriseResult(status, null, null);
    }

    /** True if the box was paid and something came out. */
    public boolean opened() {
        return status == PurchaseStatus.BOUGHT;
    }
}
