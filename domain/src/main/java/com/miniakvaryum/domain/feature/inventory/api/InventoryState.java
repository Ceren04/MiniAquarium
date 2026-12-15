package com.miniakvaryum.domain.feature.inventory.api;

import java.util.List;
import java.util.Map;

/**
 * The saved state of the inventory. Missing values (older saves, hand-edited files) count as empty.
 *
 * @param capacity        places for fish; 0 means "not saved yet", the start capacity is used then
 * @param purchases       number of purchases so far; the next refId is {@code shop:<purchases + 1>}
 * @param owned           ids of owned accessories, trophy fish and fish parts (each at most once)
 * @param decorations     decoration id to how many are owned (on the sand and in the bag together)
 * @param worn            fish id to the accessory it wears
 * @param placed          decorations on the sand
 * @param nextPlacementId id for the next decoration put on the sand
 * @param received        trophy things already handed to the inventory
 * @param combinedSets    part sets already put together into a fish (D-091), e.g. "rainbow"
 * @param fishLooks       fish id to the set it was made of (D-091); a fish without an entry is a plain fish
 * @param accessoryCopies accessory id to how many copies are owned (D-123); an owned accessory
 *                        without an entry (saves from before D-123) counts as one
 */
public record InventoryState(int capacity, int purchases, List<String> owned, Map<String, Integer> decorations,
        Map<String, String> worn, List<PlacedDecoration> placed, long nextPlacementId, List<String> received,
        List<String> combinedSets, Map<String, String> fishLooks, Map<String, Integer> accessoryCopies) {

    public InventoryState {
        owned = owned == null ? List.of() : List.copyOf(owned);
        decorations = decorations == null ? Map.of() : Map.copyOf(decorations);
        worn = worn == null ? Map.of() : Map.copyOf(worn);
        placed = placed == null ? List.of() : List.copyOf(placed);
        received = received == null ? List.of() : List.copyOf(received);
        combinedSets = combinedSets == null ? List.of() : List.copyOf(combinedSets);
        fishLooks = fishLooks == null ? Map.of() : Map.copyOf(fishLooks);
        accessoryCopies = accessoryCopies == null ? Map.of() : Map.copyOf(accessoryCopies);
    }

    /** State without the part sets (saves from before D-091 have none). */
    public InventoryState(int capacity, int purchases, List<String> owned, Map<String, Integer> decorations,
            Map<String, String> worn, List<PlacedDecoration> placed, long nextPlacementId, List<String> received) {
        this(capacity, purchases, owned, decorations, worn, placed, nextPlacementId, received, null, null, null);
    }

    /** State of a new game. */
    public static InventoryState empty() {
        return new InventoryState(0, 0, List.of(), Map.of(), Map.of(), List.of(), 0, List.of(), List.of(), Map.of(),
                Map.of());
    }
}
