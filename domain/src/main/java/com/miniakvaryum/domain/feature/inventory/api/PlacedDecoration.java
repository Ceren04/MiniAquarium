package com.miniakvaryum.domain.feature.inventory.api;

import java.util.Objects;

/**
 * One decoration standing on the sand.
 *
 * @param id     number of this placement; stays the same while the decoration is moved
 * @param itemId which decoration, e.g. {@code deco.rock}
 * @param x      where it stands: the middle of its bottom edge, in world units
 * @param y      the bottom edge, in world units (a smaller y is nearer to the front)
 */
public record PlacedDecoration(long id, String itemId, double x, double y) {

    public PlacedDecoration {
        Objects.requireNonNull(itemId, "itemId");
    }
}
