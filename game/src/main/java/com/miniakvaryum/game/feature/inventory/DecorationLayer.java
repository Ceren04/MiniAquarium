package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.PlacedDecoration;
import java.util.Comparator;
import java.util.List;

/**
 * Draws the decorations on the sand (world layer -85: in front of the sand, behind pellets and
 * fish), each where the child put it. The ones further back (higher on the sand) are drawn first,
 * so nearer ones cover them.
 */
final class DecorationLayer extends Actor {

    private final InventoryService inventory;
    private final InventoryPictures pictures;

    DecorationLayer(InventoryService inventory, InventoryPictures pictures) {
        this.inventory = inventory;
        this.pictures = pictures;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        List<PlacedDecoration> placed = inventory.placedDecorations();
        if (placed.isEmpty()) {
            return;
        }
        Color before = batch.getColor().cpy();
        batch.setColor(1f, 1f, 1f, parentAlpha);
        for (PlacedDecoration decoration : backToFront(placed)) {
            Texture picture = pictures.item(decoration.itemId());
            float width = DecorationSizes.width(decoration.itemId());
            float height = DecorationSizes.height(decoration.itemId(), picture);
            batch.draw(picture, (float) decoration.x() - width / 2, (float) decoration.y(), width, height);
        }
        batch.setColor(before);
    }

    /** Higher on the sand first; equal heights keep the order they were put in. */
    static List<PlacedDecoration> backToFront(List<PlacedDecoration> placed) {
        return placed.stream().sorted(Comparator.comparingDouble(PlacedDecoration::y).reversed()).toList();
    }
}
