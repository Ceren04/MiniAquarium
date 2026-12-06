package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.game.core.ui.AccessorySpots;
import com.miniakvaryum.game.core.ui.FishHeads;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Draws the worn accessories on the fish (world layer 15, just in front of the fish). An accessory
 * is fixed to the fish's head (D-108): it is drawn with the head's transform from {@link FishHeads},
 * so it moves, tilts, turns and flips together with the head, and grows with the fish.
 *
 * <p>Every accessory picture is a 256 x 256 square with the thing standing on its bottom edge. It
 * is drawn as a square of {@link AccessorySpots.Spot#width()} world units whose bottom middle sits at
 * ({@link AccessorySpots.Spot#x()}, {@link AccessorySpots.Spot#bottom()}) in head coordinates (the table
 * lives in {@link AccessorySpots}, shared with the profile, D-111): the head picture of a fish facing
 * right is 54 x 56 units with (0, 0) at its lower-left corner (the neck is at (0, 28)).
 *
 * <p>Most accessories lie over the whole fish. Those {@link AccessorySpots#underHead} (the scarf) belong between
 * the body and the head; the fish draws them there through {@link FishHeads.UnderHead}.
 */
final class AccessoryLayer extends Actor {

    private final AquariumWorld world;
    private final InventoryService inventory;
    private final InventoryPictures pictures;
    private final FishHeads heads;
    private final Map<String, TextureRegion> regions = new HashMap<>();
    private final Affine2 scratch = new Affine2();

    AccessoryLayer(AquariumWorld world, InventoryService inventory, InventoryPictures pictures, FishHeads heads) {
        this.world = world;
        this.inventory = inventory;
        this.pictures = pictures;
        this.heads = heads;
        heads.setUnderHead(this::drawUnderHead);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        Color before = batch.getColor().cpy();
        batch.setColor(1f, 1f, 1f, parentAlpha);
        for (FishEntity fish : world.fish()) {
            Optional<String> accessory = inventory.accessoryOf(fish.id());
            Affine2 head = heads.headOf(fish.id());
            if (accessory.isEmpty() || head == null || AccessorySpots.underHead(accessory.get())) {
                continue;
            }
            drawOnHead(batch, accessory.get(), head);
        }
        batch.setColor(before);
    }

    /** Called by a fish while it draws, between its body and its head. */
    private void drawUnderHead(Batch batch, String fishId, Affine2 headToFish, float parentAlpha) {
        Optional<String> accessory = inventory.accessoryOf(fishId);
        if (accessory.isEmpty() || !AccessorySpots.underHead(accessory.get())) {
            return;
        }
        Color before = batch.getColor().cpy();
        batch.setColor(1f, 1f, 1f, parentAlpha);
        drawOnHead(batch, accessory.get(), headToFish);
        batch.setColor(before);
    }

    /** Draws the accessory's square at its spot, with the given head transform. */
    private void drawOnHead(Batch batch, String accessoryId, Affine2 head) {
        AccessorySpots.Spot spot = AccessorySpots.spotOf(accessoryId);
        float size = spot.width();
        scratch.set(head).translate(spot.x() - size / 2f, spot.bottom());
        batch.draw(region(accessoryId), size, size, scratch);
    }

    private TextureRegion region(String accessoryId) {
        return regions.computeIfAbsent(accessoryId, id -> {
            Texture picture = pictures.item(id);
            return new TextureRegion(picture);
        });
    }
}
