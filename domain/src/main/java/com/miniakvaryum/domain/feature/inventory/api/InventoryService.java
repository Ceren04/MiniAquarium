package com.miniakvaryum.domain.feature.inventory.api;

import com.miniakvaryum.domain.core.events.EventBus;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.TxResult;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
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
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/**
 * Shop, inventory and the size of the aquarium (plan V11, backlog E5.F2 and E5.F3, UC-5).
 *
 * <ul>
 *   <li><b>Shop:</b> {@link #buy} takes the price with {@code Wallet.debit} and the refId
 *       {@code shop:<n>} (n counts the purchases), so the balance can never become negative and no
 *       purchase is paid twice. Not enough coins changes nothing and says how many are missing.</li>
 *   <li><b>Capacity:</b> the number of places for swimming fish. A fish can only be bought while a
 *       place is free; {@link #buyCapacity} adds one place, up to {@link #maxCapacity()}.</li>
 *   <li><b>Resting fish</b> (D-090): a fish can be taken out of the water into the bag
 *       ({@link #putInBag}) and put back while a place is free ({@link #putInAquarium}). A resting
 *       fish takes no place and uses no energy. The last swimming fish always stays.</li>
 *   <li><b>Accessories</b> (D-123): can be bought again, at the same price, up to one copy for every
 *       place in the aquarium ({@link #accessoryLimit()}). One fish wears at most one accessory, and
 *       each copy is worn by at most one fish. Putting an accessory on a fish uses a free copy; with
 *       no free copy left it moves from the fish that wore it first. Trophy-only accessories (the
 *       crown) come once.</li>
 *   <li><b>Decorations:</b> can be bought many times. The owned ones are either in the bag or on the
 *       sand, where they stand wherever the child puts them ({@link #place}, {@link #move},
 *       {@link #takeBack}); at most {@code maxPlaced} stand on the sand at once.</li>
 *   <li><b>Trophy road:</b> things from collected trophies are added with {@link #receive}. A
 *       decoration is simply one more; an accessory that was already bought is one more copy, or,
 *       at the limit, paid back once.</li>
 *   <li><b>Part sets</b> (D-091): fish parts are ids {@code part.<set>.<part>}. When all parts of a
 *       set are owned, {@link #combine} makes one fish of that set, once. The parts stay in the
 *       collection; the fish swims if a place is free, otherwise it waits in the bag.</li>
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
    /** nextInt(bound) of the session's random source, for the surprise boxes. */
    private final IntUnaryOperator random;
    private int purchases;
    /** Accessories, trophy fish and fish parts that are owned (each id once). */
    private final Set<String> owned = new LinkedHashSet<>();
    /** Owned accessory id to how many copies there are (at least 1). */
    private final Map<String, Integer> accessoryCopies = new LinkedHashMap<>();
    /** Decoration id to how many are owned (bag and sand together). */
    private final Map<String, Integer> decorations = new LinkedHashMap<>();
    /** Fish id to the id of the accessory it wears. */
    private final Map<String, String> worn = new LinkedHashMap<>();
    private final List<PlacedDecoration> placed = new ArrayList<>();
    private long nextPlacementId;
    /** Trophy things already handed to the inventory, so a restart does not add them twice. */
    private final Set<String> received = new LinkedHashSet<>();
    /** Part sets already put together into a fish. */
    private final Set<String> combinedSets = new LinkedHashSet<>();
    /** Fish id to the set it was made of. */
    private final Map<String, String> fishLooks = new LinkedHashMap<>();

    /**
     * @param sand     where decorations may stand
     * @param saved    state from the save file, or {@link InventoryState#empty()} in a new game
     * @param onChange called after every change, so that the game gets saved
     */
    public InventoryService(InventoryConfig config, Wallet wallet, FishTank tank, SandArea sand,
            LongSupplier nowMillis, EventBus events, InventoryState saved, Runnable onChange) {
        this(config, wallet, tank, sand, nowMillis, events, saved, onChange, bound -> 0);
    }

    /**
     * @param random picks what comes out of a surprise box (D-145)
     */
    public InventoryService(InventoryConfig config, Wallet wallet, FishTank tank, SandArea sand,
            LongSupplier nowMillis, EventBus events, InventoryState saved, Runnable onChange,
            IntUnaryOperator random) {
        this.random = Objects.requireNonNull(random, "random");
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
        // Older saves (before D-123) have no copies: an owned accessory is one copy.
        for (String id : owned) {
            if (catalog.get(id).category() == ItemCategory.ACCESSORY) {
                accessoryCopies.put(id, Math.max(1, saved.accessoryCopies().getOrDefault(id, 1)));
            }
        }
        saved.worn().forEach((fish, accessory) -> {
            CatalogItem item = catalog.get(accessory);
            if (item != null && item.category() == ItemCategory.ACCESSORY && owned.contains(accessory)
                    && freeCopies(accessory) > 0) {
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
        saved.combinedSets().stream().filter(set -> partSets().contains(set)).forEach(combinedSets::add);
        fishLooks.putAll(saved.fishLooks());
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

    /** Ids of the swimming fish. */
    public List<String> fishIds() {
        return tank.fishIds();
    }

    /** Ids of every fish of the child, swimming or resting, in a fixed order (for names like "Fish 2"). */
    public List<String> allFishIds() {
        return tank.allFishIds();
    }

    /** Ids of the fish resting in the bag. */
    public List<String> restingFishIds() {
        return tank.restingFishIds();
    }

    /**
     * The kind of one of the child's fish, swimming or resting, so its card shows the right fish.
     *
     * @throws IllegalArgumentException if there is no fish with this id
     */
    public FishType fishTypeOf(String fishId) {
        return tank.typeOf(fishId);
    }

    /**
     * Takes a swimming fish out of the water into the bag. It keeps its accessory.
     *
     * @return {@link MoveResult#LAST_FISH} if it is the only swimming fish, otherwise {@link MoveResult#MOVED}
     * @throws IllegalArgumentException if no fish with this id is swimming
     */
    public MoveResult putInBag(String fishId) {
        if (!tank.fishIds().contains(fishId)) {
            throw new IllegalArgumentException("No swimming fish with id " + fishId);
        }
        if (tank.fishIds().size() <= 1) {
            return MoveResult.LAST_FISH;
        }
        tank.rest(fishId);
        onChange.run();
        return MoveResult.MOVED;
    }

    /**
     * Puts a resting fish back into the water.
     *
     * @return {@link MoveResult#AQUARIUM_FULL} if every place is taken, otherwise {@link MoveResult#MOVED}
     * @throws IllegalArgumentException if no fish with this id is resting
     */
    public MoveResult putInAquarium(String fishId) {
        if (!tank.restingFishIds().contains(fishId)) {
            throw new IllegalArgumentException("No resting fish with id " + fishId);
        }
        if (aquariumFull()) {
            return MoveResult.AQUARIUM_FULL;
        }
        tank.wake(fishId);
        onChange.run();
        return MoveResult.MOVED;
    }

    /** Places for fish in the aquarium. */
    public int capacity() {
        return capacity;
    }

    /** The most places the aquarium can have. */
    public int maxCapacity() {
        return config.startCapacity() + config.capacityPrices().size();
    }

    /** True if every place is taken by a swimming fish. */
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
     * enough coins. Only a {@link PurchaseStatus#BOUGHT} result changes anything. A new fish swims
     * if a place is free, otherwise it waits in the bag (D-148); a full aquarium does not stop the
     * purchase. Decorations can be bought again and again; each purchase adds one to the bag.
     */
    public PurchaseResult buy(String itemId) {
        CatalogItem item = catalog.get(itemId);
        if (item == null || !item.forSale()) {
            return PurchaseResult.of(PurchaseStatus.NOT_FOR_SALE);
        }
        if (item.category() == ItemCategory.ACCESSORY && accessoryCount(itemId) >= accessoryLimit()) {
            return PurchaseResult.of(PurchaseStatus.ACCESSORY_LIMIT);
        }
        PurchaseResult paid = pay(item.price());
        if (!paid.bought()) {
            return paid;
        }
        switch (item.category()) {
            case FISH -> addFishOrRest(item.fishType());   // yer yoksa çantaya (D-148)
            case DECORATION -> decorations.merge(itemId, 1, Integer::sum);
            case ACCESSORY -> addAccessoryCopy(itemId);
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
    // ------------------------------------------------------------ surprise boxes (D-145)

    /** Price of the fish box, chosen by the product owner. */
    public static final long SURPRISE_FISH_PRICE = 110;
    /** Prices of the accessory and decoration box: the average worth of what comes out, plus 7 %, like the fish box. */
    public static final long SURPRISE_ACCESSORY_PRICE = 55;
    public static final long SURPRISE_DECORATION_PRICE = 45;
    /** Weights are counted in steps this fine, so 1/price stays exact enough. */
    private static final long WEIGHT_SCALE = 1_000_000L;

    /** Price of the surprise box of a category (fish, accessories or decorations). */
    public static long surprisePrice(ItemCategory category) {
        return switch (category) {
            case FISH -> SURPRISE_FISH_PRICE;
            case ACCESSORY -> SURPRISE_ACCESSORY_PRICE;
            case DECORATION -> SURPRISE_DECORATION_PRICE;
            default -> throw new IllegalArgumentException("No surprise box for " + category);
        };
    }

    /**
     * What can come out of the surprise box of a category right now, with each chance. Every thing
     * that the shop sells in that category can come out; the more it costs, the rarer it is (the
     * weight is 1 / price). Accessories that the child already has once for every place are left
     * out. Sorted from the most to the least likely.
     */
    public List<SurpriseChance> surpriseChances(ItemCategory category) {
        Map<String, Long> weights = surpriseWeights(category);
        long total = weights.values().stream().mapToLong(Long::longValue).sum();
        List<SurpriseChance> chances = new ArrayList<>();
        weights.forEach((id, weight) -> chances.add(new SurpriseChance(id, 100.0 * weight / total)));
        chances.sort((a, b) -> Double.compare(b.percent(), a.percent()));
        return chances;
    }

    /**
     * Buys and opens the surprise box of a category: pays its price, picks one thing by the
     * chances of {@link #surpriseChances} and adds it like a bought one (a fish swims in, or waits
     * in the bag while the aquarium is full (D-148); an accessory or decoration goes into the bag).
     * Refused without a change, like {@link #buy}, if there is no accessory left to get or if the
     * coins are not enough.
     */
    public SurpriseResult openSurpriseBox(ItemCategory category) {
        long price = surprisePrice(category);
        Map<String, Long> weights = surpriseWeights(category);
        if (weights.isEmpty()) {
            return SurpriseResult.refused(PurchaseStatus.ACCESSORY_LIMIT);
        }
        PurchaseResult paid = pay(price);
        if (!paid.bought()) {
            return SurpriseResult.refused(paid.status());
        }
        String itemId = pick(weights);
        CatalogItem item = catalog.get(itemId);
        String fishId = null;
        switch (category) {
            case FISH -> fishId = addFishOrRest(item.fishType());
            case DECORATION -> decorations.merge(itemId, 1, Integer::sum);
            default -> addAccessoryCopy(itemId);
        }
        events.publish(new ItemBought(itemId, price));
        onChange.run();
        return new SurpriseResult(PurchaseStatus.BOUGHT, itemId, fishId);
    }

    /** Weight of everything that can come out: WEIGHT_SCALE / price, in catalog order. */
    private Map<String, Long> surpriseWeights(ItemCategory category) {
        surprisePrice(category);   // only fish, accessories and decorations have a box
        Map<String, Long> weights = new LinkedHashMap<>();
        for (CatalogItem item : catalog.values()) {
            if (item.category() != category || !item.forSale()) {
                continue;
            }
            if (category == ItemCategory.ACCESSORY && accessoryCount(item.id()) >= accessoryLimit()) {
                continue;   // her yer için bir tane zaten var
            }
            weights.put(item.id(), WEIGHT_SCALE / item.price());
        }
        return weights;
    }

    private String pick(Map<String, Long> weights) {
        long total = weights.values().stream().mapToLong(Long::longValue).sum();
        long roll = random.applyAsInt((int) total);
        for (Map.Entry<String, Long> entry : weights.entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) {
                return entry.getKey();
            }
        }
        throw new IllegalStateException("No surprise picked");
    }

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

    /** The first fish that wears an accessory, if any. */
    public Optional<String> wearerOf(String accessoryId) {
        return worn.entrySet().stream().filter(e -> e.getValue().equals(accessoryId)).map(Map.Entry::getKey).findFirst();
    }

    /** Every fish that wears this accessory, in the order they put it on. */
    public List<String> wearersOf(String accessoryId) {
        return worn.entrySet().stream().filter(e -> e.getValue().equals(accessoryId)).map(Map.Entry::getKey).toList();
    }

    /** How many copies of an accessory are owned; 0 if none. */
    public int accessoryCount(String accessoryId) {
        return accessoryCopies.getOrDefault(accessoryId, 0);
    }

    /** Copies of an accessory that no fish wears. */
    public int freeCopies(String accessoryId) {
        return accessoryCount(accessoryId) - wearersOf(accessoryId).size();
    }

    /** Most copies of one accessory: one for every place in the aquarium (D-123). */
    public int accessoryLimit() {
        return capacity;
    }

    private void addAccessoryCopy(String accessoryId) {
        owned.add(accessoryId);
        accessoryCopies.merge(accessoryId, 1, Integer::sum);
    }

    /**
     * Puts an owned accessory on a fish. A free copy is used if there is one; otherwise the fish
     * that wore it first loses it. If this fish wore another accessory, that one goes back into
     * the inventory. Nothing changes if the fish already wears this accessory.
     *
     * @throws IllegalArgumentException if the accessory is not owned or there is no such fish (swimming or resting)
     */
    public void wear(String accessoryId, String fishId) {
        CatalogItem item = catalog.get(accessoryId);
        if (item == null || item.category() != ItemCategory.ACCESSORY || !owned.contains(accessoryId)) {
            throw new IllegalArgumentException("Not an owned accessory: " + accessoryId);
        }
        if (!tank.allFishIds().contains(fishId)) {
            throw new IllegalArgumentException("No such fish: " + fishId);
        }
        if (accessoryId.equals(worn.get(fishId))) {
            return;
        }
        if (freeCopies(accessoryId) <= 0) {
            wearerOf(accessoryId).ifPresent(worn::remove);
        }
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
     * restart. A decoration is one more in the bag. A fish (D-104) is also put into the aquarium as a
     * fish of its kind; it swims if a place is free, otherwise it waits in the bag. Another thing
     * that is already owned (an accessory bought before) is paid back once with its shop price
     * (refId {@code trophy-duplicate:<id>}). Unknown ids are only remembered.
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
            } else if (item.category() == ItemCategory.ACCESSORY
                    && (!owned.contains(itemId) || accessoryCount(itemId) < accessoryLimit())) {
                addAccessoryCopy(itemId);   // bir kopya daha; sınırdaysa aşağıda parası geri ödenir
            } else if (owned.contains(itemId)) {
                if (item.forSale()) {
                    wallet.credit(Currency.COIN, item.price(), REFUND_REASON, "trophy-duplicate:" + itemId,
                            nowMillis.getAsLong());
                }
            } else {
                owned.add(itemId);
                if (item.category() == ItemCategory.FISH) {
                    addFishOrRest(item.fishType());
                }
            }
        }
        onChange.run();
        return true;
    }

    // ------------------------------------------------------------ part sets (D-091)

    private static final String PART_PREFIX = "part.";

    /** The part sets in catalog order, e.g. "rainbow", "gold", "crystal". */
    public List<String> partSets() {
        Set<String> sets = new LinkedHashSet<>();
        for (CatalogItem item : catalog.values()) {
            String set = setOf(item.id());
            if (item.category() == ItemCategory.FISH_PART && set != null) {
                sets.add(set);
            }
        }
        return List.copyOf(sets);
    }

    /** How many parts the set has. */
    public int partsInSet(String set) {
        String prefix = PART_PREFIX + set + ".";
        return (int) catalog.keySet().stream().filter(id -> id.startsWith(prefix)).count();
    }

    /** How many parts of the set are owned. */
    public int ownedParts(String set) {
        return ownedCount(PART_PREFIX + set + ".");
    }

    /** True once the set was put together into a fish. */
    public boolean isCombined(String set) {
        return combinedSets.contains(set);
    }

    /** True if every part of the set is owned and no fish was made of it yet. */
    public boolean canCombine(String set) {
        int parts = partsInSet(set);
        return parts > 0 && !isCombined(set) && ownedParts(set) == parts;
    }

    /** Sets that can be put together now (for the "!" on the collection). */
    public List<String> setsReadyToCombine() {
        return partSets().stream().filter(this::canCombine).toList();
    }

    /**
     * Puts the parts of a complete set together into a new fish. It swims if a place is free,
     * otherwise it waits in the bag. Each set gives its fish once.
     *
     * @throws IllegalArgumentException if a part is missing or the set was already put together
     */
    public SetFish combine(String set) {
        if (!canCombine(set)) {
            throw new IllegalArgumentException("Set cannot be put together: " + set);
        }
        boolean full = aquariumFull();
        String fishId = addFishOrRest(setFishType(set));
        combinedSets.add(set);
        fishLooks.put(fishId, set);
        onChange.run();
        return new SetFish(set, fishId, full);
    }

    /** Puts a new fish of this kind into the aquarium, or into the bag when no place is free. */
    private String addFishOrRest(FishType type) {
        boolean full = aquariumFull();
        String fishId = tank.addFish(type);
        if (full) {
            tank.rest(fishId);
        }
        return fishId;
    }

    /** The kind of fish a set becomes: the one its parts carry (D-104). */
    private FishType setFishType(String set) {
        String prefix = PART_PREFIX + set + ".";
        return catalog.values().stream().filter(item -> item.id().startsWith(prefix)).findFirst()
                .map(CatalogItem::fishType)
                .orElseThrow(() -> new IllegalArgumentException("Unknown set: " + set));
    }

    /** The set a fish was made of, or empty for a plain fish. */
    public Optional<String> lookOf(String fishId) {
        return Optional.ofNullable(fishLooks.get(fishId));
    }

    /** "rainbow" for "part.rainbow.tail", otherwise null. */
    private static String setOf(String partId) {
        if (!partId.startsWith(PART_PREFIX)) {
            return null;
        }
        int dot = partId.indexOf('.', PART_PREFIX.length());
        return dot < 0 ? null : partId.substring(PART_PREFIX.length(), dot);
    }

    // ------------------------------------------------------------ save

    /** Everything that must be saved. */
    public InventoryState state() {
        return new InventoryState(capacity, purchases, List.copyOf(owned), Map.copyOf(decorations), Map.copyOf(worn),
                List.copyOf(placed), nextPlacementId, List.copyOf(received), List.copyOf(combinedSets),
                Map.copyOf(fishLooks), Map.copyOf(accessoryCopies));
    }
}
