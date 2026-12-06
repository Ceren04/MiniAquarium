package com.miniakvaryum.domain.feature.inventory;

import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.inventory.api.CatalogItem;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
        Map<String, FishType> setFish = new HashMap<>();
        for (CatalogItem item : catalog) {
            if (!ids.add(item.id())) {
                throw new IllegalArgumentException("duplicate item id: " + item.id());
            }
            if (item.category() == ItemCategory.FISH_PART) {
                // "part.<set>.<piece>": every part of one set must become the same fish.
                String[] pieces = item.id().split("\\.");
                String set = pieces.length > 1 ? pieces[1] : item.id();
                FishType before = setFish.putIfAbsent(set, item.fishType());
                if (before != null && before != item.fishType()) {
                    throw new IllegalArgumentException("the parts of set " + set + " give different fish");
                }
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
                fish("fish.clown", 0, FishType.CLOWN),
                fish("fish.puffer", 0, FishType.PUFFER),
                fish("fish.legend", 0, FishType.LEGENDARY),
                // Every other kind of fish is sold in the shop (D-105); draft prices, fancier fish cost more.
                // The clown fish is not sold: it comes with the trophy road and is the default kind.
                fish("fish.anchovy", 80, FishType.ANCHOVY),
                fish("fish.mackerel", 80, FishType.MACKEREL),
                fish("fish.beige", 80, FishType.BEIGE),
                fish("fish.brown", 80, FishType.BROWN),
                fish("fish.salmon", 100, FishType.SALMON),
                fish("fish.dot", 100, FishType.DOT),
                fish("fish.cat", 100, FishType.CAT),
                fish("fish.halibut", 100, FishType.HALIBUT),
                fish("fish.yellow", 100, FishType.YELLOW),
                fish("fish.white", 100, FishType.WHITE),
                fish("fish.blue", 120, FishType.BLUE),
                fish("fish.koi", 120, FishType.KOI),
                fish("fish.jet", 200, FishType.JET),
                fish("fish.jade", 200, FishType.JADE),
                // Accessories
                item("acc.hat", ItemCategory.ACCESSORY, 40),
                item("acc.bow", ItemCategory.ACCESSORY, 40),
                item("acc.glasses", ItemCategory.ACCESSORY, 50),
                item("acc.scarf", ItemCategory.ACCESSORY, 60),
                item("acc.crown", ItemCategory.ACCESSORY, 0),
                // More hats for the shop (D-108); draft prices.
                item("acc.beret", ItemCategory.ACCESSORY, 30),
                item("acc.party", ItemCategory.ACCESSORY, 30),
                item("acc.straw", ItemCategory.ACCESSORY, 45),
                item("acc.detective", ItemCategory.ACCESSORY, 50),
                item("acc.captain", ItemCategory.ACCESSORY, 60),
                item("acc.santa", ItemCategory.ACCESSORY, 60),
                item("acc.pirate", ItemCategory.ACCESSORY, 80),
                item("acc.musketeer", ItemCategory.ACCESSORY, 80),
                item("acc.wizard", ItemCategory.ACCESSORY, 90),
                // Decorations
                item("deco.rock", ItemCategory.DECORATION, 25),
                item("deco.plant", ItemCategory.DECORATION, 30),
                item("deco.shell", ItemCategory.DECORATION, 35),
                item("deco.coral", ItemCategory.DECORATION, 60),
                // More decorations for the shop (D-107); draft prices.
                item("deco.starfish", ItemCategory.DECORATION, 20),
                item("deco.clam", ItemCategory.DECORATION, 35),
                item("deco.driftwood", ItemCategory.DECORATION, 40),
                item("deco.barrel", ItemCategory.DECORATION, 40),
                item("deco.sponge", ItemCategory.DECORATION, 45),
                item("deco.anemone", ItemCategory.DECORATION, 45),
                item("deco.helmet", ItemCategory.DECORATION, 50),
                item("deco.anchor", ItemCategory.DECORATION, 55),
                item("deco.fancoral", ItemCategory.DECORATION, 60),
                item("deco.arch", ItemCategory.DECORATION, 70),
                item("deco.pearl", ItemCategory.DECORATION, 75),
                item("deco.crystals", ItemCategory.DECORATION, 80),
                item("deco.ruins", ItemCategory.DECORATION, 90),
                item("deco.chest", ItemCategory.DECORATION, 0),
                item("deco.castle", ItemCategory.DECORATION, 0),
                // Fish parts: three sets of four, trophy road only
                part("rainbow", "head", FishType.RAINBOW), part("rainbow", "body", FishType.RAINBOW),
                part("rainbow", "fin", FishType.RAINBOW), part("rainbow", "tail", FishType.RAINBOW),
                part("gold", "head", FishType.GOLD), part("gold", "body", FishType.GOLD),
                part("gold", "fin", FishType.GOLD), part("gold", "tail", FishType.GOLD),
                part("crystal", "head", FishType.CRYSTAL), part("crystal", "body", FishType.CRYSTAL),
                part("crystal", "fin", FishType.CRYSTAL), part("crystal", "tail", FishType.CRYSTAL)));
    }

    private static CatalogItem item(String id, ItemCategory category, long price) {
        return new CatalogItem(id, category, price);
    }

    private static CatalogItem fish(String id, long price, FishType type) {
        return new CatalogItem(id, ItemCategory.FISH, price, type);
    }

    /** A part of a set; every part carries the kind of fish the whole set becomes. */
    private static CatalogItem part(String set, String piece, FishType setFish) {
        return new CatalogItem("part." + set + "." + piece, ItemCategory.FISH_PART, 0, setFish);
    }
}
