package com.miniakvaryum.domain.feature.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.feature.aquarium.AquariumFeature;
import com.miniakvaryum.domain.feature.economy.EconomyConfig;
import com.miniakvaryum.domain.feature.economy.EconomyFeature;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import com.miniakvaryum.domain.feature.inventory.api.PurchaseStatus;
import com.miniakvaryum.domain.feature.inventory.api.SurpriseChance;
import com.miniakvaryum.domain.feature.inventory.api.SurpriseResult;
import com.miniakvaryum.domain.feature.security.SecurityConfig;
import com.miniakvaryum.domain.feature.security.SecurityFeature;
import com.miniakvaryum.domain.feature.tasks.TasksConfig;
import com.miniakvaryum.domain.feature.tasks.TasksFeature;
import com.miniakvaryum.domain.feature.trophies.TrophiesFeature;
import com.miniakvaryum.domain.feature.trophies.TrophyConfig;
import com.miniakvaryum.domain.testsupport.TestGame;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The surprise boxes of the shop (D-145): one per shelf; everything the shelf sells can come out,
 * the dearer the rarer (weight 1 / price). A new game has 3 fish in 3 places and 0 coins.
 */
class SurpriseBoxTest {

    /** Sum of 1 000 000 / price over the fish for sale: 4 x 80, 6 x 100, 2 x 120, 2 x 200. */
    private static final int FISH_WEIGHT_TOTAL = 4 * 12_500 + 6 * 10_000 + 2 * 8_333 + 2 * 5_000;

    private final TestGame game = new TestGame();
    private GameSession session;
    private InventoryService inventory;
    private Wallet wallet;
    private int coinGifts;

    @BeforeEach
    void setUp() {
        for (int i = 0; i < 6; i++) {
            game.random.doubles(0.5);   // start places of the three fish
        }
        session = game.start(new EconomyFeature(EconomyConfig.defaults()),
                new SecurityFeature(SecurityConfig.defaults()),
                new TasksFeature(TasksConfig.defaults()),
                game.bedtime(),
                new AquariumFeature(TestGame.threeFish()),
                new TrophiesFeature(TrophyConfig.defaults()),
                new InventoryFeature(InventoryConfig.defaults()));
        inventory = session.get(InventoryService.class);
        wallet = session.get(Wallet.class);
    }

    private void giveCoins(long coins) {
        coinGifts++;
        wallet.credit(Currency.COIN, coins, "test", "test:" + coinGifts, 0);
    }

    @Test
    void theBoxesCost110And55And45() {
        assertThat(InventoryService.surprisePrice(ItemCategory.FISH)).isEqualTo(110L);
        assertThat(InventoryService.surprisePrice(ItemCategory.ACCESSORY)).isEqualTo(55L);
        assertThat(InventoryService.surprisePrice(ItemCategory.DECORATION)).isEqualTo(45L);
    }

    @Test
    void everyFishOfTheShopCanComeOutAndTheDearerTheRarer() {
        List<SurpriseChance> chances = inventory.surpriseChances(ItemCategory.FISH);

        assertThat(chances).hasSize(14);
        assertThat(chances.stream().mapToDouble(SurpriseChance::percent).sum()).isBetween(99.999, 100.001);
        // An 80 fish is 2.5 times as likely as a 200 fish.
        double anchovy = chance(chances, "fish.anchovy");
        double jet = chance(chances, "fish.jet");
        assertThat(anchovy).isBetween(9.1, 9.2);
        assertThat(jet).isBetween(3.6, 3.7);
        assertThat(chances.get(0).percent()).isGreaterThan(chances.get(chances.size() - 1).percent());
    }

    @Test
    void theFishBoxPaysAndANewFishSwims() {
        giveCoins(100 + 110);
        inventory.buyCapacity();                              // a free place first
        game.random.ints(0);                                   // the first fish of the shop

        SurpriseResult result = inventory.openSurpriseBox(ItemCategory.FISH);

        assertThat(result.opened()).isTrue();
        assertThat(result.itemId()).isEqualTo("fish.anchovy");
        assertThat(result.fishId()).isNotNull();
        assertThat(inventory.fishIds()).hasSize(4);
        assertThat(wallet.balance(Currency.COIN)).isZero();
    }

    @Test
    void theLastNumberGivesTheRarestFish() {
        giveCoins(100 + 110);
        inventory.buyCapacity();
        game.random.ints(FISH_WEIGHT_TOTAL - 1);

        assertThat(inventory.openSurpriseBox(ItemCategory.FISH).itemId()).isEqualTo("fish.jade");
    }

    @Test
    void withAFullAquariumTheFishWaitsInTheBag() {
        giveCoins(110);
        game.random.ints(0);

        SurpriseResult result = inventory.openSurpriseBox(ItemCategory.FISH);

        assertThat(result.opened()).isTrue();
        assertThat(inventory.fishIds()).hasSize(3);
        assertThat(inventory.restingFishIds()).containsExactly(result.fishId());
        assertThat(wallet.balance(Currency.COIN)).isZero();
    }

    @Test
    void tooFewCoinsOpenNothing() {
        giveCoins(44);

        SurpriseResult result = inventory.openSurpriseBox(ItemCategory.DECORATION);

        assertThat(result.status()).isEqualTo(PurchaseStatus.NOT_ENOUGH_COINS);
        assertThat(result.itemId()).isNull();
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(44L);
        assertThat(inventory.owned(ItemCategory.DECORATION)).isEmpty();
    }

    @Test
    void theDecorationBoxPutsOneMoreIntoTheBag() {
        giveCoins(45);
        game.random.ints(0);                                   // the first decoration of the shop

        SurpriseResult result = inventory.openSurpriseBox(ItemCategory.DECORATION);

        assertThat(result.itemId()).isEqualTo("deco.rock");
        assertThat(inventory.decorationCount("deco.rock")).isEqualTo(1);
        assertThat(wallet.balance(Currency.COIN)).isZero();
    }

    @Test
    void anAccessoryThatIsThereForEveryPlaceCannotComeOut() {
        giveCoins(3 * 40 + 55);
        inventory.buy("acc.hat");
        inventory.buy("acc.hat");
        inventory.buy("acc.hat");

        List<SurpriseChance> chances = inventory.surpriseChances(ItemCategory.ACCESSORY);
        assertThat(chances.stream().map(SurpriseChance::itemId).toList()).doesNotContain("acc.hat", "acc.crown");
        assertThat(chances).hasSize(12);

        game.random.ints(0);                                   // now the first is the bow
        SurpriseResult result = inventory.openSurpriseBox(ItemCategory.ACCESSORY);
        assertThat(result.itemId()).isEqualTo("acc.bow");
        assertThat(inventory.accessoryCount("acc.bow")).isEqualTo(1);
    }

    private static double chance(List<SurpriseChance> chances, String itemId) {
        return chances.stream().filter(c -> c.itemId().equals(itemId)).findFirst().orElseThrow().percent();
    }
}
