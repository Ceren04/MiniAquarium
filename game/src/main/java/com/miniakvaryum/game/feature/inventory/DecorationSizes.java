package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Texture;
import java.util.Map;

/** How wide each decoration is drawn on the sand, in world units; the height follows its picture. */
final class DecorationSizes {

    private static final float DEFAULT_WIDTH = 110f;
    private static final Map<String, Float> WIDTHS = Map.ofEntries(
            Map.entry("deco.castle", 170f),
            Map.entry("deco.chest", 120f),
            Map.entry("deco.coral", 90f),
            Map.entry("deco.plant", 100f),
            Map.entry("deco.shell", 70f),
            Map.entry("deco.rock", 75f),
            Map.entry("deco.starfish", 60f),
            Map.entry("deco.clam", 70f),
            Map.entry("deco.driftwood", 120f),
            Map.entry("deco.barrel", 95f),
            Map.entry("deco.sponge", 90f),
            Map.entry("deco.anemone", 85f),
            Map.entry("deco.helmet", 90f),
            Map.entry("deco.anchor", 100f),
            Map.entry("deco.fancoral", 95f),
            Map.entry("deco.arch", 140f),
            Map.entry("deco.pearl", 75f),
            Map.entry("deco.crystals", 90f),
            Map.entry("deco.ruins", 130f));

    private DecorationSizes() {
    }

    static float width(String decorationId) {
        return WIDTHS.getOrDefault(decorationId, DEFAULT_WIDTH);
    }

    static float height(String decorationId, Texture picture) {
        return width(decorationId) * picture.getHeight() / picture.getWidth();
    }
}
