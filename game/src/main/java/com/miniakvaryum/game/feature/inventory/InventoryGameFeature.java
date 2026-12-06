package com.miniakvaryum.game.feature.inventory;

import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.game.core.GameFeature;
import com.miniakvaryum.game.core.UiContext;

/**
 * UI of the shop and the inventory (plan V11): the treasure chest in the top bar opens the
 * screen "inventory" with the tabs "My things" and "Shop"; "Decorate" opens the screen where
 * decorations are dragged onto the sand. Worn accessories are drawn on the fish and placed
 * decorations on the sand.
 */
public final class InventoryGameFeature implements GameFeature {

    /** Id of the shop and inventory screen. */
    public static final String SCREEN = "inventory";
    /** Id of the screen where decorations are dragged onto the sand. */
    static final String DECORATE_SCREEN = "decorate";

    private static final float BUTTON_PICTURE_HEIGHT = 50f;
    private static final int DECORATION_Z = -85;
    private static final int ACCESSORY_Z = 15;

    @Override
    public String id() {
        return "inventory";
    }

    @Override
    public void install(UiContext ui) {
        InventoryService inventory = ui.session().get(InventoryService.class);
        AquariumWorld world = ui.session().get(AquariumWorld.class);
        InventoryPictures pictures = new InventoryPictures(ui.shapes());

        ui.main().addWorldLayer(DECORATION_Z, new DecorationLayer(inventory, pictures));
        ui.main().addWorldLayer(ACCESSORY_Z, new AccessoryLayer(world, inventory, pictures, ui.main().fishHeads()));
        ui.nav().register(SCREEN, () -> new InventoryScreen(ui, pictures));
        ui.nav().register(DECORATE_SCREEN, () -> new DecorateScreen(ui, pictures));
        ui.main().addPictureButton(pictures.button(), BUTTON_PICTURE_HEIGHT, () -> ui.nav().show(SCREEN));
    }
}
