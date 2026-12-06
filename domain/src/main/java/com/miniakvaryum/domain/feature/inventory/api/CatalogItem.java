package com.miniakvaryum.domain.feature.inventory.api;

import java.util.Objects;

/**
 * One thing that can be owned.
 *
 * @param id       stable id, the same as in the trophy road and the picture file name
 *                 ({@code assets/trophies/items/<id>.png}); never change it, it is saved
 * @param category what kind of thing it is
 * @param price    price in coins in the shop; 0 means it is not sold (trophy road only)
 */
public record CatalogItem(String id, ItemCategory category, long price) {

    public CatalogItem {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id is blank");
        }
        if (price < 0) {
            throw new IllegalArgumentException("price must not be negative: " + price);
        }
    }

    /** True if the shop sells it. */
    public boolean forSale() {
        return price > 0;
    }
}
