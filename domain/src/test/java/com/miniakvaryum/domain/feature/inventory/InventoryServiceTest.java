package com.miniakvaryum.domain.feature.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.feature.aquarium.AquariumFeature;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.economy.EconomyConfig;
import com.miniakvaryum.domain.feature.economy.EconomyFeature;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.LedgerEntry;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.api.CatalogItem;
import com.miniakvaryum.domain.feature.inventory.api.FishTank;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.InventoryState;
import com.miniakvaryum.domain.feature.inventory.api.ItemBought;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import com.miniakvaryum.domain.feature.inventory.api.MoveResult;
import com.miniakvaryum.domain.feature.inventory.api.SetFish;
import com.miniakvaryum.domain.feature.inventory.api.PlacedDecoration;
import com.miniakvaryum.domain.feature.inventory.api.PurchaseResult;
import com.miniakvaryum.domain.feature.inventory.api.PurchaseStatus;
import com.miniakvaryum.domain.feature.inventory.api.SandArea;
import com.miniakvaryum.domain.feature.security.SecurityConfig;
import com.miniakvaryum.domain.feature.security.SecurityFeature;
import com.miniakvaryum.domain.feature.tasks.TasksConfig;
import com.miniakvaryum.domain.feature.tasks.TasksFeature;
import com.miniakvaryum.domain.feature.trophies.TrophiesFeature;
import com.miniakvaryum.domain.feature.trophies.TrophyConfig;
import com.miniakvaryum.domain.feature.trophies.api.TrophyService;
import com.miniakvaryum.domain.testsupport.TestGame;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Rules of the shop and the inventory (plan V11, UC-5). A new game has 3 fish, 0 coins and the
 * draft prices of {@link InventoryConfig#defaults()}: hat 40, glasses 50, rock 25, plant 30,
 * fish 80, places 100, 150, 200, 250, 300.
 */
class InventoryServiceTest {

    private final TestGame game = new TestGame();
    private GameSession session;
    private InventoryService inventory;
    private Wallet wallet;
    private int coinGifts;

    @BeforeEach
    void setUp() {
        session = start();
        inventory = session.get(InventoryService.class);
        wallet = session.get(Wallet.class);
    }

    /** Starts (or restarts) the game; the aquarium draws two random numbers per saved fish. */
    private GameSession start() {
        int fish = session == null ? TestGame.threeFish().fish().initialFishCount()
                : session.get(AquariumWorld.class).allFish().size();
        for (int i = 0; i < fish * 2; i++) {
            game.random.doubles(0.5);
        }
        return game.start(new EconomyFeature(EconomyConfig.defaults()),
                new SecurityFeature(SecurityConfig.defaults()),
                new TasksFeature(TasksConfig.defaults()),
                game.bedtime(),
                new AquariumFeature(TestGame.threeFish()),
                new TrophiesFeature(TrophyConfig.defaults()),
                new InventoryFeature(InventoryConfig.defaults()));
    }

    private void giveCoins(long coins) {
        coinGifts++;
        wallet.credit(Currency.COIN, coins, "test", "test:" + coinGifts, 0);
    }

    @Test
    void newGameHasThreePlacesAndOwnsNothing() {
        assertThat(inventory.capacity()).isEqualTo(3);
        assertThat(inventory.fishIds()).hasSize(3);
        assertThat(inventory.aquariumFull()).isTrue();
        assertThat(inventory.owned(ItemCategory.ACCESSORY)).isEmpty();
        assertThat(inventory.owned(ItemCategory.DECORATION)).isEmpty();
        assertThat(inventory.nextCapacityPrice()).hasValue(100);
        assertThat(inventory.maxCapacity()).isEqualTo(8);
    }

    @Test
    void theInventoryKnowsTheKindOfEveryFish() {
        List<String> fish = inventory.allFishIds();

        assertThat(fish).extracting(inventory::fishTypeOf)
                .containsExactly(FishType.BLUE, FishType.SALMON, FishType.KOI);
        assertThatThrownBy(() -> inventory.fishTypeOf("nobody")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buyingAnAccessoryTakesThePriceOnce() {
        giveCoins(100);
        List<ItemBought> events = new ArrayList<>();
        session.events().subscribe(ItemBought.class, events::add);

        PurchaseResult result = inventory.buy("acc.hat");

        assertThat(result.status()).isEqualTo(PurchaseStatus.BOUGHT);
        assertThat(inventory.owns("acc.hat")).isTrue();
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(60);
        LedgerEntry last = wallet.entries().get(wallet.entries().size() - 1);
        assertThat(last.refId()).isEqualTo("shop:1");
        assertThat(last.delta()).isEqualTo(-40);
        assertThat(events).containsExactly(new ItemBought("acc.hat", 40));
    }

    @Test
    void notEnoughCoinsChangesNothingAndSaysHowManyAreMissing() {
        giveCoins(25);
        int entries = wallet.entries().size();

        PurchaseResult result = inventory.buy("acc.glasses");

        assertThat(result.status()).isEqualTo(PurchaseStatus.NOT_ENOUGH_COINS);
        assertThat(result.missingCoins()).isEqualTo(25);
        assertThat(inventory.owns("acc.glasses")).isFalse();
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(25);
        assertThat(wallet.entries()).hasSize(entries);
    }

    @Test
    void exactlyEnoughCoinsIsEnough() {
        giveCoins(25);

        assertThat(inventory.buy("deco.rock").bought()).isTrue();

        assertThat(wallet.balance(Currency.COIN)).isZero();
    }

    @Test
    void anAccessoryCanBeBoughtOncePerPlaceAtTheSamePrice() {
        giveCoins(200);

        assertThat(inventory.buy("acc.hat").bought()).isTrue();
        assertThat(inventory.buy("acc.hat").bought()).isTrue();
        assertThat(inventory.buy("acc.hat").bought()).isTrue();
        // Three places in the aquarium: a fourth hat would have no fish to wear it.
        assertThat(inventory.buy("acc.hat").status()).isEqualTo(PurchaseStatus.ACCESSORY_LIMIT);

        assertThat(inventory.accessoryCount("acc.hat")).isEqualTo(3);
        assertThat(inventory.accessoryLimit()).isEqualTo(3);
        assertThat(inventory.owned(ItemCategory.ACCESSORY)).containsExactly("acc.hat");
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(200 - 3 * 40);
    }

    @Test
    void copiesOfAnAccessoryAreWornByDifferentFish() {
        giveCoins(200);
        inventory.buy("acc.hat");
        inventory.buy("acc.hat");
        String first = inventory.fishIds().get(0);
        String second = inventory.fishIds().get(1);
        String third = inventory.fishIds().get(2);

        inventory.wear("acc.hat", first);
        inventory.wear("acc.hat", second);
        assertThat(inventory.wearersOf("acc.hat")).containsExactly(first, second);
        assertThat(inventory.freeCopies("acc.hat")).isZero();

        // Both copies are worn: the third fish takes the hat of the fish that wore it first.
        inventory.wear("acc.hat", third);
        assertThat(inventory.wearersOf("acc.hat")).containsExactlyInAnyOrder(second, third);
        assertThat(inventory.accessoryOf(first)).isEmpty();

        // Taking one off frees a copy again; the copies stay after a restart.
        inventory.takeOff(second);
        assertThat(inventory.freeCopies("acc.hat")).isEqualTo(1);
        session.saveNow();
        session = start();
        InventoryService later = session.get(InventoryService.class);
        assertThat(later.accessoryCount("acc.hat")).isEqualTo(2);
        assertThat(later.wearersOf("acc.hat")).containsExactly(third);
    }

    @Test
    void anOldSaveCountsAnOwnedAccessoryAsOneCopy() {
        InventoryService old = new InventoryService(InventoryConfig.defaults(), wallet, new ListTank(),
                new SandArea(0, 100, 0, 50), () -> 0, session.events(),
                new InventoryState(0, 0, List.of("acc.hat"), null, null, null, 0, null), () -> { });

        assertThat(old.accessoryCount("acc.hat")).isEqualTo(1);
        assertThat(old.accessoryCount("acc.bow")).isZero();
    }

    @Test
    void decorationsCanBeBoughtManyTimes() {
        giveCoins(200);

        assertThat(inventory.buy("deco.plant").bought()).isTrue();
        assertThat(inventory.buy("deco.plant").bought()).isTrue();
        assertThat(inventory.buy("deco.plant").bought()).isTrue();

        assertThat(inventory.decorationCount("deco.plant")).isEqualTo(3);
        assertThat(inventory.inBag("deco.plant")).isEqualTo(3);
        assertThat(inventory.owned(ItemCategory.DECORATION)).containsExactly("deco.plant");
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(200 - 3 * 30);
    }

    @Test
    void trophyOnlyThingsAndUnknownIdsAreNotForSale() {
        giveCoins(1000);

        for (String id : List.of("acc.crown", "deco.castle", "fish.clown", "part.gold.tail", "no.such.thing")) {
            assertThat(inventory.buy(id).status()).isEqualTo(PurchaseStatus.NOT_FOR_SALE);
        }
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(1000);
        assertThat(inventory.forSale(ItemCategory.ACCESSORY)).extracting(CatalogItem::id)
                .containsExactly("acc.hat", "acc.bow", "acc.glasses", "acc.scarf", "acc.beret", "acc.party",
                        "acc.straw", "acc.detective", "acc.captain", "acc.santa", "acc.pirate", "acc.musketeer",
                        "acc.wizard");
    }

    @Test
    void aFishSwimsInAFreePlaceAndOtherwiseWaitsInTheBag() {
        giveCoins(1000);

        // Akvaryum dolu (3/3): balık yine alınır, çantada bekler (D-148).
        assertThat(inventory.buy("fish.anchovy").bought()).isTrue();
        assertThat(inventory.fishIds()).hasSize(3);
        assertThat(inventory.restingFishIds()).hasSize(1);
        assertThat(inventory.fishTypeOf(inventory.restingFishIds().get(0))).isEqualTo(FishType.ANCHOVY);
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(1000 - 80);

        assertThat(inventory.buyCapacity().bought()).isTrue();
        assertThat(inventory.capacity()).isEqualTo(4);
        assertThat(inventory.buy("fish.mackerel").bought()).isTrue();

        assertThat(inventory.fishIds()).hasSize(4);
        assertThat(inventory.restingFishIds()).hasSize(1);
        assertThat(inventory.aquariumFull()).isTrue();
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(1000 - 80 - 100 - 80);
    }

    @Test
    void placesGetDearerAndStopAtTheMaximum() {
        giveCoins(2000);
        List<Long> paid = new ArrayList<>();
        long before = wallet.balance(Currency.COIN);
        while (inventory.nextCapacityPrice().isPresent()) {
            assertThat(inventory.buyCapacity().bought()).isTrue();
            long now = wallet.balance(Currency.COIN);
            paid.add(before - now);
            before = now;
        }

        assertThat(paid).containsExactly(100L, 150L, 200L, 250L, 300L);
        assertThat(inventory.capacity()).isEqualTo(8);
        assertThat(inventory.buyCapacity().status()).isEqualTo(PurchaseStatus.CAPACITY_AT_MAXIMUM);
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(2000 - 1000);
    }

    @Test
    void anAccessoryIsWornByOneFishAndCanMove() {
        giveCoins(200);
        inventory.buy("acc.hat");
        inventory.buy("acc.glasses");
        String first = inventory.fishIds().get(0);
        String second = inventory.fishIds().get(1);

        inventory.wear("acc.hat", first);
        inventory.wear("acc.hat", second);

        assertThat(inventory.accessoryOf(first)).isEmpty();
        assertThat(inventory.accessoryOf(second)).hasValue("acc.hat");
        assertThat(inventory.wearerOf("acc.hat")).hasValue(second);

        // A fish wears one accessory: the glasses replace the hat, which is free again.
        inventory.wear("acc.glasses", second);
        assertThat(inventory.accessoryOf(second)).hasValue("acc.glasses");
        assertThat(inventory.wearerOf("acc.hat")).isEmpty();

        inventory.takeOff(second);
        assertThat(inventory.accessoryOf(second)).isEmpty();
    }

    @Test
    void wearingNeedsAnOwnedAccessoryAndAFishInTheAquarium() {
        giveCoins(100);
        inventory.buy("acc.hat");
        inventory.buy("deco.rock");
        String fish = inventory.fishIds().get(0);

        assertThatThrownBy(() -> inventory.wear("acc.bow", fish)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> inventory.wear("deco.rock", fish)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> inventory.wear("acc.hat", "no-such-fish")).isInstanceOf(IllegalArgumentException.class);
        assertThat(inventory.wearerOf("acc.hat")).isEmpty();
    }

    @Test
    void decorationsStandWhereTheyArePut() {
        giveCoins(100);
        inventory.buy("deco.rock");
        inventory.buy("deco.rock");
        inventory.buy("deco.shell");

        PlacedDecoration first = inventory.place("deco.rock", 300, 40).orElseThrow();
        PlacedDecoration second = inventory.place("deco.rock", 700, 20).orElseThrow();

        assertThat(inventory.inBag("deco.rock")).isZero();
        assertThat(inventory.decorationCount("deco.rock")).isEqualTo(2);
        assertThat(first.id()).isNotEqualTo(second.id());
        assertThat(inventory.placedDecorations()).containsExactly(
                new PlacedDecoration(first.id(), "deco.rock", 300, 40),
                new PlacedDecoration(second.id(), "deco.rock", 700, 20));
        // Nothing left in the bag: a third rock cannot be put on the sand.
        assertThatThrownBy(() -> inventory.place("deco.rock", 500, 30)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> inventory.place("deco.castle", 500, 30)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void decorationsStayOnTheSand() {
        giveCoins(100);
        inventory.buy("deco.shell");
        SandArea sand = inventory.sand();

        PlacedDecoration placed = inventory.place("deco.shell", -500, 600).orElseThrow();
        assertThat(placed.x()).isEqualTo(sand.minX());
        assertThat(placed.y()).isEqualTo(sand.maxY());

        PlacedDecoration moved = inventory.move(placed.id(), 5000, -10);
        assertThat(moved.id()).isEqualTo(placed.id());
        assertThat(moved.x()).isEqualTo(sand.maxX());
        assertThat(moved.y()).isEqualTo(sand.minY());
    }

    @Test
    void aDecorationCanBeMovedAndTakenBack() {
        giveCoins(100);
        inventory.buy("deco.plant");
        PlacedDecoration placed = inventory.place("deco.plant", 200, 30).orElseThrow();

        inventory.move(placed.id(), 900, 50);
        assertThat(inventory.placedDecorations()).containsExactly(new PlacedDecoration(placed.id(), "deco.plant", 900, 50));

        inventory.takeBack(placed.id());
        assertThat(inventory.placedDecorations()).isEmpty();
        assertThat(inventory.inBag("deco.plant")).isEqualTo(1);
        assertThatThrownBy(() -> inventory.move(placed.id(), 1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> inventory.takeBack(placed.id())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theSandHoldsAtMostMaxPlacedDecorations() {
        InventoryConfig two = new InventoryConfig(3, List.of(100L), 2, InventoryConfig.defaults().catalog());
        InventoryService small = new InventoryService(two, wallet, new ListTank(), new SandArea(0, 100, 0, 50),
                () -> 0, session.events(),
                new InventoryState(0, 0, null, Map.of("deco.rock", 5), null, null, 0, null), () -> { });

        assertThat(small.place("deco.rock", 10, 10)).isPresent();
        assertThat(small.place("deco.rock", 20, 10)).isPresent();
        assertThat(small.place("deco.rock", 30, 10)).isEmpty();
        assertThat(small.placedDecorations()).hasSize(2);
        assertThat(small.inBag("deco.rock")).isEqualTo(3);
    }

    @Test
    void trophyThingsArriveOnceAndABoughtOneIsPaidBack() {
        giveCoins(30 + 3 * 40);
        inventory.buy("deco.plant");                        // the first trophy thing (5 tasks) is the plant
        TrophyService trophies = session.get(TrophyService.class);
        for (int i = 1; i <= 20; i++) {
            trophies.countApproved("t-" + i);
        }

        inventory.buy("acc.hat");                           // the trophy of 20 tasks also gives a hat;
        inventory.buy("acc.hat");                           // with a hat for each of the 3 places
        inventory.buy("acc.hat");                           // there is no room for one more
        trophies.claim(5);                                  // deco.plant: one more plant
        trophies.claim(12);                                 // part.rainbow.tail
        trophies.claim(20);                                 // acc.hat: at the limit, so 40 coins back

        assertThat(inventory.decorationCount("deco.plant")).isEqualTo(2);
        assertThat(inventory.owns("part.rainbow.tail")).isTrue();
        assertThat(inventory.ownedCount("part.rainbow.")).isEqualTo(1);
        long coins = wallet.balance(Currency.COIN);
        assertThat(wallet.entries()).extracting(LedgerEntry::refId).contains("trophy-duplicate:acc.hat");

        // A restart offers the collected trophy things again; nothing is added or paid twice.
        session.saveNow();
        session = start();
        InventoryService later = session.get(InventoryService.class);
        assertThat(later.owned(ItemCategory.ACCESSORY)).containsExactly("acc.hat");
        assertThat(later.decorationCount("deco.plant")).isEqualTo(2);
        assertThat(session.get(Wallet.class).balance(Currency.COIN)).isEqualTo(coins);
    }

    @Test
    void everythingSurvivesARestart() {
        giveCoins(500);
        inventory.buyCapacity();
        inventory.buy("fish.anchovy");
        inventory.buy("acc.scarf");
        inventory.buy("deco.shell");
        String fish = inventory.fishIds().get(3);
        inventory.wear("acc.scarf", fish);
        PlacedDecoration shell = inventory.place("deco.shell", 640, 30).orElseThrow();
        session.saveNow();

        session = start();
        InventoryService later = session.get(InventoryService.class);

        assertThat(later.capacity()).isEqualTo(4);
        assertThat(later.fishIds()).hasSize(4).contains(fish);
        assertThat(later.accessoryOf(fish)).hasValue("acc.scarf");
        assertThat(later.placedDecorations()).containsExactly(shell);
        assertThat(later.owned(ItemCategory.DECORATION)).containsExactly("deco.shell");
        // A new placement after the restart gets a new id.
        later.buy("deco.shell");
        assertThat(later.place("deco.shell", 100, 10).orElseThrow().id()).isNotEqualTo(shell.id());
        // The purchase counter is saved too: the next purchase gets a new refId and is paid.
        assertThat(later.buy("acc.hat").bought()).isTrue();
        Wallet laterWallet = session.get(Wallet.class);
        assertThat(laterWallet.entries().get(laterWallet.entries().size() - 1).refId()).isEqualTo("shop:6");
        assertThat(laterWallet.balance(Currency.COIN)).isEqualTo(500 - 100 - 80 - 60 - 35 - 35 - 40);
    }

    // ------------------------------------------------------------ resting fish (D-090)

    @Test
    void aFishCanRestInTheBagAndComeBack() {
        AquariumWorld world = session.get(AquariumWorld.class);
        String fish = inventory.fishIds().get(1);

        assertThat(inventory.putInBag(fish)).isEqualTo(MoveResult.MOVED);

        assertThat(inventory.fishIds()).hasSize(2).doesNotContain(fish);
        assertThat(inventory.restingFishIds()).containsExactly(fish);
        assertThat(inventory.allFishIds()).hasSize(3);
        assertThat(world.fish()).hasSize(2);
        assertThat(world.isResting(fish)).isTrue();
        assertThat(inventory.aquariumFull()).isFalse();

        assertThat(inventory.putInAquarium(fish)).isEqualTo(MoveResult.MOVED);
        assertThat(inventory.restingFishIds()).isEmpty();
        // Back in its old place in the fixed order.
        assertThat(inventory.fishIds()).isEqualTo(inventory.allFishIds());
    }

    @Test
    void theLastFishStaysInTheWater() {
        List<String> fish = inventory.fishIds();
        inventory.putInBag(fish.get(0));
        inventory.putInBag(fish.get(1));

        assertThat(inventory.putInBag(fish.get(2))).isEqualTo(MoveResult.LAST_FISH);

        assertThat(inventory.fishIds()).containsExactly(fish.get(2));
    }

    @Test
    void aRestingFishNeedsAFreePlaceToComeBack() {
        giveCoins(500);
        String resting = inventory.fishIds().get(0);
        inventory.putInBag(resting);
        // Its place is free now, so a new fish can be bought into it.
        assertThat(inventory.buy("fish.anchovy").bought()).isTrue();

        assertThat(inventory.putInAquarium(resting)).isEqualTo(MoveResult.AQUARIUM_FULL);
        assertThat(inventory.restingFishIds()).containsExactly(resting);

        inventory.buyCapacity();
        assertThat(inventory.putInAquarium(resting)).isEqualTo(MoveResult.MOVED);
        assertThat(inventory.fishIds()).hasSize(4);
    }

    @Test
    void movingNeedsAFishInTheRightPlace() {
        String swimming = inventory.fishIds().get(0);

        assertThatThrownBy(() -> inventory.putInAquarium(swimming)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> inventory.putInBag("no-such-fish")).isInstanceOf(IllegalArgumentException.class);
        inventory.putInBag(swimming);
        assertThatThrownBy(() -> inventory.putInBag(swimming)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aRestingFishKeepsItsAccessoryAndEverythingSurvivesARestart() {
        giveCoins(100);
        inventory.buy("acc.bow");
        String fish = inventory.fishIds().get(2);
        inventory.putInBag(fish);
        inventory.wear("acc.bow", fish);              // a resting fish can be dressed too
        List<String> order = inventory.allFishIds();
        session.saveNow();

        session = start();
        InventoryService later = session.get(InventoryService.class);

        assertThat(later.restingFishIds()).containsExactly(fish);
        assertThat(later.allFishIds()).isEqualTo(order);
        assertThat(later.fishIds()).hasSize(2);
        assertThat(later.accessoryOf(fish)).hasValue("acc.bow");
        assertThat(session.get(AquariumWorld.class).fish()).hasSize(2);
    }

    @Test
    void aTrophyFishBecomesAFishOfItsKindOnce() {
        // The aquarium of a new game is full, so the new fish waits in the bag.
        assertThat(inventory.receive("fish.puffer")).isTrue();

        assertThat(inventory.owns("fish.puffer")).isTrue();
        assertThat(inventory.allFishIds()).hasSize(4);
        String puffer = inventory.allFishIds().get(3);
        assertThat(inventory.fishTypeOf(puffer)).isEqualTo(FishType.PUFFER);
        assertThat(inventory.restingFishIds()).containsExactly(puffer);

        assertThat(inventory.receive("fish.puffer")).isFalse();
        assertThat(inventory.allFishIds()).hasSize(4);
    }

    @Test
    void everyKindOfFishCanBeGotFromTheShopTheTrophyRoadOrASet() {
        Set<FishType> gettable = inventory.catalog().stream().map(CatalogItem::fishType)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        assertThat(gettable).containsExactlyInAnyOrder(FishType.values());
    }

    @Test
    void aBoughtFishIsOfItsKind() {
        giveCoins(500);
        inventory.buyCapacity();

        assertThat(inventory.buy("fish.koi").bought()).isTrue();

        assertThat(inventory.fishTypeOf(inventory.allFishIds().get(3))).isEqualTo(FishType.KOI);
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(500 - 100 - 120);
    }

    @Test
    void onlyFishAndFishPartsSayWhichFishTheyGive() {
        assertThatThrownBy(() -> new CatalogItem("fish.nothing", ItemCategory.FISH, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CatalogItem("acc.fishy", ItemCategory.ACCESSORY, 10, FishType.KOI))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(inventory.item("part.crystal.fin")).map(CatalogItem::fishType).hasValue(FishType.CRYSTAL);
    }

    @Test
    void aTrophyFishSwimsWhenAPlaceIsFree() {
        giveCoins(100);
        inventory.buyCapacity();

        inventory.receive("fish.legend");

        String legend = inventory.allFishIds().get(3);
        assertThat(inventory.fishIds()).contains(legend);
        assertThat(inventory.fishTypeOf(legend)).isEqualTo(FishType.LEGENDARY);
    }

    // ------------------------------------------------------------ part sets (D-091)

    private void receiveSet(String set, int parts) {
        String[] names = {"head", "body", "fin", "tail"};
        for (int i = 0; i < parts; i++) {
            inventory.receive("part." + set + "." + names[i]);
        }
    }

    @Test
    void theThreePartSetsHaveFourPartsEach() {
        assertThat(inventory.partSets()).containsExactly("rainbow", "gold", "crystal");
        assertThat(inventory.partsInSet("gold")).isEqualTo(4);
    }

    @Test
    void aSetCanOnlyBePutTogetherWhenComplete() {
        receiveSet("rainbow", 3);

        assertThat(inventory.ownedParts("rainbow")).isEqualTo(3);
        assertThat(inventory.canCombine("rainbow")).isFalse();
        assertThat(inventory.setsReadyToCombine()).isEmpty();
        assertThatThrownBy(() -> inventory.combine("rainbow")).isInstanceOf(IllegalArgumentException.class);

        receiveSet("rainbow", 4);
        assertThat(inventory.setsReadyToCombine()).containsExactly("rainbow");
    }

    @Test
    void aCompleteSetBecomesAFishOnce() {
        giveCoins(200);
        inventory.buyCapacity();                     // a free place
        receiveSet("gold", 4);

        SetFish made = inventory.combine("gold");

        assertThat(made.inBag()).isFalse();
        assertThat(inventory.fishIds()).contains(made.fishId());
        assertThat(inventory.lookOf(made.fishId())).hasValue("gold");
        assertThat(inventory.fishTypeOf(made.fishId())).isEqualTo(FishType.GOLD);
        assertThat(inventory.isCombined("gold")).isTrue();
        assertThat(inventory.ownedParts("gold")).isEqualTo(4);   // the parts stay in the collection
        assertThat(inventory.canCombine("gold")).isFalse();
        assertThatThrownBy(() -> inventory.combine("gold")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aSetFishWaitsInTheBagWhenTheAquariumIsFullAndEverythingSurvivesARestart() {
        receiveSet("crystal", 4);

        SetFish made = inventory.combine("crystal");

        assertThat(made.inBag()).isTrue();
        assertThat(inventory.restingFishIds()).containsExactly(made.fishId());
        assertThat(inventory.lookOf(inventory.fishIds().get(0))).isEmpty();
        session.saveNow();

        session = start();
        InventoryService later = session.get(InventoryService.class);
        assertThat(later.isCombined("crystal")).isTrue();
        assertThat(later.lookOf(made.fishId())).hasValue("crystal");
        assertThat(later.restingFishIds()).containsExactly(made.fishId());
    }

    /** A fish tank for tests of the service alone. */
    private static final class ListTank implements FishTank {
        private final List<String> fish = new ArrayList<>(List.of("a", "b", "c"));

        @Override
        public List<String> fishIds() {
            return fish;
        }

        @Override
        public List<String> allFishIds() {
            return fish;
        }

        @Override
        public List<String> restingFishIds() {
            return List.of();
        }

        @Override
        public FishType typeOf(String fishId) {
            return FishType.DEFAULT;
        }

        @Override
        public String addFish(FishType type) {
            String id = "f" + fish.size();
            fish.add(id);
            return id;
        }

        @Override
        public void rest(String fishId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void wake(String fishId) {
            throw new UnsupportedOperationException();
        }
    }
}
