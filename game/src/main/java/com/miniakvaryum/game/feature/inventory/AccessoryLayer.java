package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import java.util.Map;
import java.util.Optional;

/**
 * Draws the worn accessories on the fish (world layer 15, just in front of the fish). Each
 * accessory sits at a fixed place on the head of a fish facing right and is mirrored with the
 * fish. The small up-and-down tilt of the fish body is not followed yet.
 */
final class AccessoryLayer extends Actor {

    /** Where an accessory sits: center relative to the fish center (fish facing right) and width. */
    private record Spot(float x, float y, float width) {
    }

    private static final Spot DEFAULT_SPOT = new Spot(40f, 36f, 44f);
    private static final Map<String, Spot> SPOTS = Map.of(
            "acc.hat", new Spot(40f, 40f, 50f),
            "acc.crown", new Spot(40f, 40f, 46f),
            "acc.bow", new Spot(22f, 34f, 38f),
            "acc.glasses", new Spot(52f, 6f, 40f),
            "acc.scarf", new Spot(18f, -12f, 48f));

    private final AquariumWorld world;
    private final InventoryService inventory;
    private final InventoryPictures pictures;

    AccessoryLayer(AquariumWorld world, InventoryService inventory, InventoryPictures pictures) {
        this.world = world;
        this.inventory = inventory;
        this.pictures = pictures;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        Color before = batch.getColor().cpy();
        batch.setColor(1f, 1f, 1f, parentAlpha);
        for (FishEntity fish : world.fish()) {
            Optional<String> accessory = inventory.accessoryOf(fish.id());
            if (accessory.isEmpty()) {
                continue;
            }
            Texture picture = pictures.item(accessory.get());
            Spot spot = SPOTS.getOrDefault(accessory.get(), DEFAULT_SPOT);
            int facing = fish.state().facing();
            float width = spot.width();
            float height = width * picture.getHeight() / picture.getWidth();
            float centerX = (float) fish.state().position().x() + spot.x() * facing;
            float centerY = (float) fish.state().position().y() + spot.y();
            batch.draw(picture, centerX - width / 2, centerY - height / 2, width, height,
                    0, 0, picture.getWidth(), picture.getHeight(), facing < 0, false);
        }
        batch.setColor(before);
    }
}
