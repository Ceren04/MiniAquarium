package com.miniakvaryum.domain.feature.inventory.api;

/**
 * Published after a purchase in the shop, for stats or sounds later.
 *
 * @param itemId the thing bought, or {@link InventoryService#CAPACITY_ID} for a new place
 * @param price  coins paid
 */
public record ItemBought(String itemId, long price) {
}
