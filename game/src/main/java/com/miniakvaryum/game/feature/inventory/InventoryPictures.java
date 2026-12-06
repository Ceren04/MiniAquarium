package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import java.util.HashMap;
import java.util.Map;

/**
 * Pictures of the things: {@code assets/trophies/items/<id>.png}, the same files as on the trophy
 * road (D-059). A missing file becomes a grey circle, so a new id never breaks the game.
 * Fish have no item picture: their cards show a whole fish ({@code FishPicture}).
 */
final class InventoryPictures {

    private static final int PLACEHOLDER = 96;
    private static final int BACKGROUND_SIZE = 8;
    private static final Color WATER = new Color(0.2f, 0.5f, 0.8f, 1f);

    private final ShapeTextures shapes;
    private final Map<String, Texture> items = new HashMap<>();

    InventoryPictures(ShapeTextures shapes) {
        this.shapes = shapes;
    }

    /** Picture of a thing. */
    Texture item(String itemId) {
        String path = "trophies/items/" + itemId + ".png";
        return items.computeIfAbsent(itemId, key -> shapes.smoothFileOr(path,
                () -> shapes.circle(PLACEHOLDER, Color.LIGHT_GRAY)));
    }

    /** The aquarium background (water and sand), the same picture as on the main screen. */
    Texture background() {
        return items.computeIfAbsent("background", key -> shapes.smoothFileOr("background.png",
                () -> shapes.rect(BACKGROUND_SIZE, BACKGROUND_SIZE, WATER)));
    }

    /** A soft round light, the same as in the learning games; behind the new fish of a part set. */
    Texture glow() {
        return items.computeIfAbsent("glow", key -> shapes.smoothFileOr("games/scenes/glow.png",
                () -> shapes.circle(PLACEHOLDER, new Color(1f, 1f, 1f, 0.35f))));
    }

    /** Picture of the button in the top bar: the treasure chest. */
    Texture button() {
        // The chest cut to its own size (the item picture has empty space above it), so it fills
        // the button and sits in its middle (D-111).
        return items.computeIfAbsent("chest-button", key -> shapes.smoothFileOr("trophies/chest-button.png",
                () -> item("deco.chest")));
    }
}
