package com.miniakvaryum.game.feature.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.feature.inventory.InventoryConfig;
import com.miniakvaryum.domain.feature.inventory.api.CatalogItem;
import com.miniakvaryum.domain.feature.inventory.api.ItemCategory;
import com.miniakvaryum.game.core.ui.AccessorySpots;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Every thing of the catalog has an English name, and every thing that is not a fish has a picture. */
class ShopItemsTest {

    private static final Path ASSETS = Path.of(System.getProperty("user.dir")).getParent().resolve("assets");

    @Test
    void everyThingHasANameAndEveryNonFishAPicture() {
        for (CatalogItem item : InventoryConfig.defaults().catalog()) {
            assertThat(InventoryStrings.name(item.id())).as(item.id()).isNotEqualTo(item.id());
            if (item.category() != ItemCategory.FISH) {
                // A fish card draws the fish itself (FishPicture); everything else uses its picture file.
                assertThat(ASSETS.resolve("trophies/items/" + item.id() + ".png")).as(item.id()).exists();
            }
        }
    }

    @Test
    void everyAccessoryHasItsOwnPlaceOnTheHead() {
        for (CatalogItem item : InventoryConfig.defaults().catalog()) {
            if (item.category() == ItemCategory.ACCESSORY) {
                assertThat(AccessorySpots.spotOf(item.id())).as(item.id())
                        .isNotSameAs(AccessorySpots.spotOf("acc.no-such-thing"));
            }
        }
    }
}
