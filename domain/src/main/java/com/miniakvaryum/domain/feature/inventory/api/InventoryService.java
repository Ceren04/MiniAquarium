package com.miniakvaryum.domain.feature.inventory.api;

import com.miniakvaryum.domain.core.events.EventBus;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.TxResult;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.InventoryConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * Shop, inventory and the size of the aquarium (plan V11, backlog E5.F2 and E5.F3, UC-5).
 *
 * <ul>
 *   <li><b>Shop:</b> {@link #buy} takes the price with {@code Wallet.debit} and the refId
 *       {@code shop:<n>} (n counts the purchases), so the balance can never become negative and no
 *       purchase is paid twice. Not enough coins changes nothing and says how many are missing.</li>
 *   <li><b>Capacity:</b> the number of places for fish. A fish can only be bought while a place is
 *       free; {@link #buyCapacity} adds one place, up to {@link #maxCapacity()}.</li>
 *   <li><b>Accessories:</b> each exists once. One fish wears at most one, and one accessory is worn
 *       by at most one fish; putting it on another fish takes it off the first one.</li>
 *   <li><b>Decorations:</b> can be bought many times. The owned ones are either in the bag or on the
 *       sand, where they stand wherever the child puts them ({@link #place}, {@link #move},
 *       {@link #takeBack}); at most {@code maxPlaced} stand on the sand at once.</li>
 *   <li><b>Trophy road:</b> things from collected trophies are added with {@link #receive}. A
 *       decoration is simply one more; an accessory that was already bought is paid back once.</li>
 * </ul>
 */
public final class InventoryService {

    /** Id used in {@link ItemBought} for a new place in the aquarium. */
    public static final String CAPACITY_ID = "capacity";

    private static final String SHOP_REASON = "shop";
    private static final String REFUND_REASON = "trophy-duplicate";

    private final InventoryConfig config;
    private final Wallet wallet;
    private final FishTank tank;
    private final SandArea sand;
    private final LongSupplier nowMillis;
    private final EventBus events;
    private final Runnable onChange;
    private final Map<String, CatalogItem> catalog = new LinkedHashMap<>();

    private int capacity;
    private int purchases;
    /** Accessories, trophy fish and fish parts: each owned once. */
    private final Set<String> owned = new LinkedHashSet<>();
    /** Decoration id to how many are owned (bag and sand together). */
    private final Map<String, Integer> decorations = new LinkedHashMap<>();
    /** Fish id to the id of the accessory it wears. */
    private final Map<String, String> worn = new LinkedHashMap<>();
    private final List<PlacedDecoration> placed = new ArrayList<>();
    private long nextPlacementId;
    /** Trophy things already handed to the inventory, so a restart does not add them twice. */
    private final Set<String> received = new LinkedHashSet<>();

    /**
     * @param sand     where decorations may stand
     * @param saved    state from the save file, or {@link InventoryState#empty()} in a new game
     * @param onChange called after every change, so that the game gets saved
     */
    public InventoryService(InventoryConfig config, Wallet wallet, FishTank tank, SandArea sand,
            LongSupplier nowMillis, EventBus events, InventoryState saved, Runnable onChange) {
        this.config = Objects.requireNonNull(config, "config");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.tank = Objects.requireNonNull(tank, "tank");
        this.sand = Objects.requireNonNull(sand, "sand");
        this.nowMillis = Objects.requireNonNull(nowMillis, "nowMillis");
        this.events = Objects.requireNonNull(events, "events");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        for (CatalogItem item : config.catalog()) {
            catalog.put(item.id(), item);
        }
        restore(saved);
    }

    /** Takes over a saved state; unknown ids and impossible values are dropped. */
    private void restore(InventoryState saved) {
        // An aquarium never has fewer places than fish (old saves, fish from elsewhere).
        capacity = Math.max(Math.max(saved.capacity(), config.startCapacity()), tank.fishIds().size());
        purchases = Math.max(0, saved.purchases());
        saved.owned().stream().filter(id -> isCategory(id, false)).forEach(owned::add);
        saved.decorations().forEach((id, count) -> {
            if (isCategory(id, true) && count != null && count > 0) {
                decorations.put(id, count);
            }
        });
        saved.worn().forEach((fish, accessory) -> {
            CatalogItem item = catalog.get(accessory);
            if (item != null && item.category() == ItemCategory.ACCESSORY && owned.contains(accessory)
                    && !worn.containsValue(accessory)) {
                worn.put(fish, accessory);
            }
        });
        long highestId = 0;
        for (PlacedDecoration p : saved.placed()) {
            if (placed.size() < config.maxPlaced() && inBag(p.itemId()) > 0) {
                placed.add(new PlacedDecoration(p.id(), p.itemId(), sand.clampX(p.x()), sand.clampY(p.y())));
                highestId = Math.max(highestId, p.id());
            }
        }
        nextPlacementId = Math.max(saved.nextPlacementId(), highestId + 1);
        received.addAll(saved.received());
    }

    private boolean isCategory(String id, boolean decoration) {
        CatalogItem item = catalog.get(id);
        return item != null && (item.category() == ItemCategory.DECORATION) == decoration;
    }

    // ------------------------------------------------------------ catalog

    /** Every thing that can be owned, in shop order. */
    public List<CatalogItem> catalog() {
        return List.copyOf(catalog.values());
    }

    /** The thing with this id, if it exists. */
    public Optional<CatalogItem> item(String id) {
        return Optional.ofNullable(catalog.get(id));
    }

    /** What the shop sells in one category, in shop order. */
    public List<CatalogItem> forSale(ItemCategory category) {
        return catalog.values().stream().filter(i -> i.category() == category && i.forSale()).toList();
    }

    // ------------------------------------------------------------ owned things

    /** True if at least one is owned (fish in the aquarium: see {@link #fishIds()}). */
    public boolean owns(String id) {
        return owned.contains(id) || decorations.getOrDefault(id, 0) > 0;
    }

    /** Owned things of one category, in catalog order (each id once). */
    public List<String> owned(ItemCategory category) {
        return catalog.values().stream()
                .filter(i -> i.category() == category && owns(i.id()))
                .map(CatalogItem::id)
                .toList();
    }

    /** How many owned things have an id that starts with the prefix, e.g. {@code "part.gold."}. */
    public int ownedCount(String idPrefix) {
        return (int) owned.stream().filter(id -> id.startsWith(idPrefix)).count();
    }

    // ------------------------------------------------------------ aquarium places

    /** Ids of the fish in the aquarium. */
    public List<String> fishIds() {
        return tank.fishIds();
    }

    /** Places for fish in the aquarium. */
    public int capacity() {
        return capacity;
    }

    /** The most places the aquarium can have. */
    public int maxCapacity() {
        return config.startCapacity() + config.capacityPrices().size();
    }

    /** True if every place is taken. */
    public boolean aquariumFull() {
        return tank.fishIds().size() >= capacity;
    }

    /** Price of the next place, or empty if the aquarium already has the most places. */
    public OptionalLong nextCapacityPrice() {
        int bought = Math.max(0, capacity - config.startCapacity());
        return bought < config.capacityPrices().size()
                ? OptionalLong.of(config.capacityPrices().get(bought))
                : OptionalLong.empty();
    }

    // ------------------------------------------------------------ shop

    /**
     * Buys one thing (UC-5). Checks in this order: sold at all, already owned (accessories only),
     * a free place (fish), enough coins. Only a {@link PurchaseStatus#BOUGHT} result changes anything.
     * Decorations can be bought again and again; each purchase adds one to the bag.
     */
    public PurchaseResult buy(String itemId) {
        CatalogItem item = catalog.get(itemId);
        if (item == null || !item.forSale()) {
            return PurchaseResult.of(PurchaseStatus.NOT_FOR_SALE);
        }
        if (item.category() == ItemCategory.FISH && aquariumFull()) {
            return PurchaseResult.of(PurchaseStatus.AQUARIUM_FULL);
        }
        if (item.category() == ItemCategory.ACCESSORY && owned.contains(itemId)) {
            return PurchaseResult.of(PurchaseStatus.ALREADY_OWNED);
        }
        PurchaseResult paid = pay(item.price());
        if (!paid.bought()) {
            return paid;
        }
        switch (item.category()) {
            case FISH -> tank.addFish();
            case DECORATION -> decorations.merge(itemId, 1, Integer::sum);
            default -> owned.add(itemId);
        }
        events.publish(new ItemBought(itemId, item.price()));
        onChange.run();
        return paid;
    }

    /** Buys one more place for a fish (backlog E5.F3: "Kapazität erweitern"). */
    public PurchaseResult buyCapacity() {
        OptionalLong price = nextCapacityPrice();
        if (price.isEmpty()) {
            return PurchaseResult.of(PurchaseStatus.CAPACITY_AT_MAXIMUM);
        }
        PurchaseResult paid = pay(price.getAsLong());
        if (!paid.bought()) {
            return paid;
        }
        capacity++;
        events.publish(new ItemBought(CAPACITY_ID, price.getAsLong()));
        onChange.run();
        return paid;
    }

    /** Takes the coins; a refId that was already used means this purchase was paid before. */
    private PurchaseResult pay(long price) {
        long balance = wallet.balance(Currency.COIN);
        if (balance < price) {
            return new PurchaseResult(PurchaseStatus.NOT_ENOUGH_COINS, price - balance);
        }
        TxResult result = wallet.debit(Currency.COIN, price, SHOP_REASON, "shop:" + (purchases + 1), nowMillis.getAsLong());
        switch (result) {
            case OK, ALREADY_APPLIED -> purchases++;
            case INSUFFICIENT_FUNDS -> {
                return new PurchaseResult(PurchaseStatus.NOT_ENOUGH_COINS, price - wallet.balance(Currency.COIN));
            }
            default -> throw new IllegalStateException("Purchase could not be paid: " + result);
        }
        return PurchaseResult.of(PurchaseStatus.BOUGHT);
    }

    // ------------------------------------------------------------ accessories

    /** The accessory a fish wears, if any. */
    public Optional<String> accessoryOf(String fishId) {
        return Optional.ofNullable(worn.get(fishId));
    }

    /** The fish that wears an accessory, if any. */
    public Optional<String> wearerOf(String accessoryId) {
        return worn.entrySet().stream().filter(e -> e.getValue().equals(accessoryId)).map(Map.Entry::getKey).findFirst();
    }

    /**
     * Puts an owned accessory on a fish. If another fish wore it, that fish loses it; if this fish
     * wore another accessory, that one goes back into the inventory.
     *
     * @throws IllegalArgumentException if the accessory is not owned or the fish is not in the aquarium
     */
    public void wear(String accessoryId, String fishId) {
        CatalogItem item = catalog.get(accessoryId);
        if (item == null || item.category() != ItemCategory.ACCESSORY || !owned.contains(accessoryId)) {
            throw new IllegalArgumentException("Not an owned accessory: " + accessoryId);
        }
        if (!tank.fishIds().contains(fishId)) {
            throw new IllegalArgumentException("No such fish in the aquarium: " + fishId);
        }
        wearerOf(accessoryId).ifPresent(worn::remove);
        worn.put(fishId, accessoryId);
        onChange.run();
    }

    /** Takes the accessory off a fish; does nothing if it wears none. */
    public void takeOff(String fishId) {
        if (worn.remove(fishId) != null) {
            onChange.run();
        }
    }

    // ------------------------------------------------------------ decorations

    /** Where decorations may stand. */
    public SandArea sand() {
        return sand;
    }

    /** Most decorations on the sand at the same time. */
    public int maxPlaced() {
        return config.maxPlaced();
    }

    /** How many of a decoration are owned, on the sand and in the bag together. */
    public int decorationCount(String decorationId) {
        return decorations.getOrDefault(decorationId, 0);
    }

    /** How many of a decoration are in the bag, ready to be put on the sand. */
    public int inBag(String decorationId) {
        long onSand = placed.stream().filter(p -> p.itemId().equals(decorationId)).count();
        return (int) (decorationCount(decorationId) - onSand);
    }

    /** Decorations on the sand, in the order they were put there. */
    public List<PlacedDecoration> placedDecorations() {
        return List.copyOf(placed);
    }

    /**
     * Takes a decoration out of the bag and stands it on the sand. A point outside the sand is
     * moved to the nearest point inside.
     *
     * @param x middle of the bottom edge, in world units
     * @param y bottom edge, in world units
     * @return the new placement, or empty if {@link #maxPlaced()} decorations already stand on the sand
     * @throws IllegalArgumentException if no such decoration is in the bag
     */
    public Optional<PlacedDecoration> place(String decorationId, double x, double y) {
        if (!isCategory(decorationId, true) || inBag(decorationId) <= 0) {
            throw new IllegalArgumentException("No such decoration in the bag: " + decorationId);
        }
        if (placed.size() >= config.maxPlaced()) {
            return Optional.empty();
        }
        PlacedDecoration placement = new PlacedDecoration(nextPlacementId++, decorationId, sand.clampX(x), sand.clampY(y));
        placed.add(placement);
        onChange.run();
        return Optional.of(placement);
    }

    /**
     * Moves a decoration that stands on the sand. A point outside the sand is moved to the
     * nearest point inside.
     *
     * @return the moved placement
     * @throws IllegalArgumentException if no decoration with this placement id stands on the sand
     */
    public PlacedDecoration move(long placementId, double x, double y) {
        int index = indexOfPlacement(placementId);
        PlacedDecoration moved = new PlacedDecoration(placementId, placed.get(index).itemId(),
                sand.clampX(x), sand.clampY(y));
        placed.set(index, moved);
        onChange.run();
        return moved;
    }

    /**
     * Takes a decoration off the sand back into the bag.
     *
     * @throws IllegalArgumentException if no decoration with this placement id stands on the sand
     */
    public void takeBack(long placementId) {
        placed.remove(indexOfPlacement(placementId));
        onChange.run();
    }

    private int indexOfPlacement(long placementId) {
        for (int i = 0; i < placed.size(); i++) {
            if (placed.get(i).id() == placementId) {
                return i;
            }
        }
        throw new IllegalArgumentException("No decoration on the sand with id " + placementId);
    }

    // ------------------------------------------------------------ trophy road

    /**
     * Adds a thing from a collected trophy. Each trophy thing is handled once, also after a
     * restart. A decoration is one more in the bag. Another thing that is already owned (an
     * accessory bought before) is paid back once with its shop price (refId
     * {@code trophy-duplicate:<id>}). Unknown ids are only remembered.
     *
     * @return true if the inventory or the wallet changed
     */
    public boolean receive(String itemId) {
        if (!received.add(itemId)) {
            return false;
        }
        CatalogItem item = catalog.get(itemId);
        if (item != null) {
            if (item.category() == ItemCategory.DECORATION) {
                decorations.merge(itemId, 1, Integer::sum);
            } else if (owned.contains(itemId)) {
                if (item.forSale()) {
                    wallet.credit(Currency.COIN, item.price(), REFUND_REASON, "trophy-duplicate:" + itemId,
                            nowMillis.getAsLong());
                }
            } else {
                owned.add(itemId);
            }
        }
        onChange.run();
        return true;
    }

    // ------------------------------------------------------------ save

    /** Everything that must be saved. */
    public InventoryState state() {
        return new InventoryState(capacity, purchases, List.copyOf(owned), Map.copyOf(decorations), Map.copyOf(worn),
                List.copyOf(placed), nextPlacementId, List.copyOf(received));
    }
}
