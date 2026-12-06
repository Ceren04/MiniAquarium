package com.miniakvaryum.domain.feature.inventory.api;

import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import java.util.Objects;

/**
 * One thing that can be owned.
 *
 * @param id       stable id, the same as in the trophy road and the picture file name
 *                 ({@code assets/trophies/items/<id>.png}); never change it, it is saved
 * @param category what kind of thing it is
 * @param price    price in coins in the shop; 0 means it is not sold (trophy road only)
 * @param fishType the kind of fish this thing gives (D-104): the fish itself for a fish, the fish of
 *                 its set for a fish part; null for every other thing
 */
public record CatalogItem(String id, ItemCategory category, long price, FishType fishType) {

    public CatalogItem {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id is blank");
        }
        if (price < 0) {
            throw new IllegalArgumentException("price must not be negative: " + price);
        }
        boolean givesFish = category == ItemCategory.FISH || category == ItemCategory.FISH_PART;
        if (givesFish != (fishType != null)) {
            throw new IllegalArgumentException(givesFish ? "a fish or fish part needs a fish type: " + id
                    : "only fish and fish parts have a fish type: " + id);
        }
    }

    /** A thing that is not a fish or a fish part. */
    public CatalogItem(String id, ItemCategory category, long price) {
        this(id, category, price, null);
    }

    /** True if the shop sells it. */
    public boolean forSale() {
        return price > 0;
    }
}
