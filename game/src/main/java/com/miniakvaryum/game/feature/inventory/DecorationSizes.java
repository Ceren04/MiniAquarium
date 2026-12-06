package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Texture;
import java.util.Map;

/** How wide each decoration is drawn on the sand, in world units; the height follows its picture. */
final class DecorationSizes {

    private static final float DEFAULT_WIDTH = 110f;
    private static final Map<String, Float> WIDTHS = Map.of(
            "deco.castle", 170f,
            "deco.chest", 120f,
            "deco.coral", 90f,
            "deco.plant", 100f,
            "deco.shell", 70f,
            "deco.rock", 75f);

    private DecorationSizes() {
    }

    static float width(String decorationId) {
        return WIDTHS.getOrDefault(decorationId, DEFAULT_WIDTH);
    }

    static float height(String decorationId, Texture picture) {
        return width(decorationId) * picture.getHeight() / picture.getWidth();
    }
}
