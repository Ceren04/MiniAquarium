package com.miniakvaryum.domain.feature.inventory;

import com.miniakvaryum.domain.feature.inventory.api.CatalogItem;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tunable numbers of the shop and the inventory.
 *
 * @param startCapacity   places for fish in a new game
 * @param capacityPrices  price of each further place, in order; their number is how many places can be bought
 * @param maxPlaced       most decorations on the sand at the same time
 * @param catalog         every thing that can be owned, in shop order
 */
public record InventoryConfig(int startCapacity, List<Long> capacityPrices, int maxPlaced,
        List<CatalogItem> catalog) {

    /** Id of the plain fish of the game, the only fish the shop sells. */
    public static final String BASIC_FISH = "fish.basic";

    public InventoryConfig {
        capacityPrices = List.copyOf(Objects.requireNonNull(capacityPrices, "capacityPrices"));
        catalog = List.copyOf(Objects.requireNonNull(catalog, "catalog"));
        if (startCapacity < 1) {
            throw new IllegalArgumentException("startCapacity must be at least 1: " + startCapacity);
        }
        if (maxPlaced < 0) {
            throw new IllegalArgumentException("maxPlaced must not be negative: " + maxPlaced);
        }
        if (capacityPrices.stream().anyMatch(p -> p <= 0)) {
            throw new IllegalArgumentException("capacity prices must be positive: " + capacityPrices);
        }
        Set<String> ids = new HashSet<>();
        for (CatalogItem item : catalog) {
            if (!ids.add(item.id())) {
                throw new IllegalArgumentException("duplicate item id: " + item.id());
            }
        }
    }

    /**
     * Draft values (D-085, to be agreed by the team). A task brings about 5 to 20 coins (MS2,
     * "Richtwerte für Belohnungen"), so a hat costs two to four tasks and a new place five to ten.
     * Decorations can be bought many times; at most 12 stand on the sand at once.
     * Price 0: only from the trophy road. Ids are the ones of the trophy road ({@code TrophyConfig}).
     */
    public static InventoryConfig defaults() {
        return new InventoryConfig(3, List.of(100L, 150L, 200L, 250L, 300L), 12, List.of(
                // Fish
                item(BASIC_FISH, ItemCategory.FISH, 80),
                item("fish.clown", ItemCategory.FISH, 0),
                item("fish.puffer", ItemCategory.FISH, 0),
                item("fish.legend", ItemCategory.FISH, 0),
                // Accessories
                item("acc.hat", ItemCategory.ACCESSORY, 40),
                item("acc.bow", ItemCategory.ACCESSORY, 40),
                item("acc.glasses", ItemCategory.ACCESSORY, 50),
                item("acc.scarf", ItemCategory.ACCESSORY, 60),
                item("acc.crown", ItemCategory.ACCESSORY, 0),
                // Decorations
                item("deco.rock", ItemCategory.DECORATION, 25),
                item("deco.plant", ItemCategory.DECORATION, 30),
                item("deco.shell", ItemCategory.DECORATION, 35),
                item("deco.coral", ItemCategory.DECORATION, 60),
                item("deco.chest", ItemCategory.DECORATION, 0),
                item("deco.castle", ItemCategory.DECORATION, 0),
                // Fish parts: three sets of four, trophy road only
                part("rainbow", "head"), part("rainbow", "body"), part("rainbow", "fin"), part("rainbow", "tail"),
                part("gold", "head"), part("gold", "body"), part("gold", "fin"), part("gold", "tail"),
                part("crystal", "head"), part("crystal", "body"), part("crystal", "fin"), part("crystal", "tail")));
    }

    private static CatalogItem item(String id, ItemCategory category, long price) {
        return new CatalogItem(id, category, price);
    }

    private static CatalogItem part(String set, String piece) {
        return new CatalogItem("part." + set + "." + piece, ItemCategory.FISH_PART, 0);
    }
}
