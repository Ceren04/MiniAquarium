package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import java.util.HashMap;
import java.util.Map;

/**
 * Pictures of the things: {@code assets/trophies/items/<id>.png}, the same files as on the trophy
 * road (D-059). A missing file becomes a grey circle, so a new id never breaks the game.
 * The plain shop fish has no item picture; its card shows the body of the aquarium fish.
 */
final class InventoryPictures {

    private static final int PLACEHOLDER = 96;
    private static final String PLAIN_FISH = "fish.basic";
    private static final int BACKGROUND_SIZE = 8;
    private static final Color WATER = new Color(0.2f, 0.5f, 0.8f, 1f);

    private final ShapeTextures shapes;
    private final Map<String, Texture> items = new HashMap<>();

    InventoryPictures(ShapeTextures shapes) {
        this.shapes = shapes;
    }

    /** Picture of a thing. */
    Texture item(String itemId) {
        String path = PLAIN_FISH.equals(itemId) ? "fish/body.png" : "trophies/items/" + itemId + ".png";
        return items.computeIfAbsent(itemId, key -> shapes.smoothFileOr(path,
                () -> shapes.circle(PLACEHOLDER, Color.LIGHT_GRAY)));
    }

    /** Picture of a fish in the aquarium. */
    Texture fish() {
        return item(PLAIN_FISH);
    }

    /** The aquarium background (water and sand), the same picture as on the main screen. */
    Texture background() {
        return items.computeIfAbsent("background", key -> shapes.smoothFileOr("background.png",
                () -> shapes.rect(BACKGROUND_SIZE, BACKGROUND_SIZE, WATER)));
    }

    /** Picture of the button in the top bar: the treasure chest. */
    Texture button() {
        return item("deco.chest");
    }
}
