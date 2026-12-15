package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.game.core.ui.ShapeTextures;

/**
 * A fish of the inventory in its own little fishbowl (D-118): the back of the bowl (water, sand,
 * a plant), the whole fish of its kind ({@link FishPicture}) in the water, then the glass with its
 * rim and shine in front. The two bowl pictures are {@code assets/inventory/bowl-back.png} and
 * {@code bowl-front.png}, drawn for the game.
 */
final class FishBowlPicture extends Group {

    /** Width : height of the bowl pictures (560 x 472). */
    static final float ASPECT = 560f / 472f;
    /** The fish is this part of the bowl's width wide. */
    private static final float FISH_WIDTH = 0.52f;
    /** Middle of the fish, measured from the bottom, as a part of the bowl's height. */
    private static final float FISH_Y = 0.40f;

    /** @param accessoryId the accessory the fish wears, or null */
    FishBowlPicture(ShapeTextures shapes, InventoryPictures pictures, FishType type, String accessoryId, float width,
            float height) {
        setSize(width, height);
        setTouchable(Touchable.disabled);
        // Kâse resmin içine oranını bozmadan yerleşir.
        float bowlHeight = Math.min(height, width / ASPECT);
        float bowlWidth = bowlHeight * ASPECT;
        float x = (width - bowlWidth) / 2f;
        float y = (height - bowlHeight) / 2f;

        Image back = new Image(pictures.bowlBack());
        back.setBounds(x, y, bowlWidth, bowlHeight);
        addActor(back);

        // Balık suyun içinde, kâsenin ortasında.
        float fishWidth = bowlWidth * FISH_WIDTH;
        float fishHeight = bowlHeight * 0.4f;
        // Balık taktığı aksesuarla birlikte görünür.
        FishPicture fish = new FishPicture(shapes, type, fishWidth, fishHeight, accessoryId,
                accessoryId == null ? null : pictures.item(accessoryId));
        fish.setPosition(x + (bowlWidth - fishWidth) / 2f, y + bowlHeight * FISH_Y - fishHeight / 2f);
        addActor(fish);

        Image front = new Image(pictures.bowlFront());
        front.setBounds(x, y, bowlWidth, bowlHeight);
        addActor(front);
    }
}
