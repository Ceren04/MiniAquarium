package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.aquarium.WorldConfig;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.game.core.GameFeature;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * UI of the aquarium feature: water, sand, pellets, bubbles and fish on the main screen, plus the feed
 * mode ("Feed" button, then tap into the water to drop a pellet).
 *
 * <p>Drawing order (z): background -100 (or water -100 and sand -90), pellets 0, bubbles 5, fish 10. Later features can slot
 * their own layers in between, for example decoration at -50 or dirt at 20.
 */
public final class AquariumGameFeature implements GameFeature {

    private static final float NO_FOOD_MESSAGE_SECONDS = 2f;
    private static final int TAP_BUBBLES_MIN = 3;
    private static final int TAP_BUBBLES_MAX = 5;

    private boolean feedMode;

    @Override
    public String id() {
        return "aquarium";
    }

    @Override
    public void install(UiContext ui) {
        AquariumWorld world = ui.session().get(AquariumWorld.class);
        WorldConfig size = world.config().world();
        AquariumTextures textures = new AquariumTextures(ui.shapes());

        addBackground(ui, textures, size);
        ui.main().addWorldLayer(0, new PelletLayer(world.food(), textures.pellets));
        // Bubbles are decoration, so they use the UI's own random source, see BubbleField.
        RandomSource decorationRandom = ui.decorationRandom();
        BubbleField bubbles = new BubbleField(decorationRandom, size.waterTop(), textures.bubbles.length);
        ui.main().addWorldLayer(5, new BubbleLayer(bubbles, new FishBubbleEmitter(decorationRandom),
                world.fish(), textures.bubbles));
        for (FishEntity fish : world.fish()) {
            ui.main().addWorldLayer(10, new FishActor(fish, textures));
        }

        ui.main().addToggle(AquariumStrings.FEED_BUTTON, on -> feedMode = on);
        ui.main().addWorldTapHandler((x, y) -> {
            if (!feedMode) {
                spawnTapBubbles(bubbles, x, y);
                return false; // bubbles are only decoration: other features may still use the tap
            }
            if (world.dropPellet(x).isEmpty()) {
                  ui.main().showMessage(refusedDropMessage(world), NO_FOOD_MESSAGE_SECONDS);
            }
            return true;
        });

        ui.main().addDebugLine(() -> "Fish: " + world.fish().size() + ", pellets: " + world.food().pellets().size());
    }

    /** A tap in the water blows a small cluster of bubbles of any size. */
    private static void spawnTapBubbles(BubbleField bubbles, double x, double y) {
        int count = TAP_BUBBLES_MIN + (int) (bubbles.between(0, 1) * (TAP_BUBBLES_MAX - TAP_BUBBLES_MIN + 1));
        for (int i = 0; i < count; i++) {
            int variant = (int) (bubbles.between(0, 1) * bubbles.variantCount());
            bubbles.spawn(x + bubbles.between(-25, 25), y + bubbles.between(-15, 15), variant);
        }
    }

    /**
     * The background picture already contains water, light rays, rocks and sand, so one image replaces both
     * rectangles. Without the file the old plain water and sand are drawn.
     */
    private static void addBackground(UiContext ui, AquariumTextures textures, WorldConfig size) {
        float width = (float) size.worldWidth();
        float height = (float) size.worldHeight();
        if (textures.background != null) {
            Image picture = new Image(textures.background);
            picture.setBounds(0, 0, width, height);
            ui.main().addWorldLayer(-100, picture);
            return;
        }
        ui.main().addWorldLayer(-100, rectangle(ui, AquariumTextures.WATER, 0, 0, width, height));
        ui.main().addWorldLayer(-90, rectangle(ui, AquariumTextures.SAND, 0, 0, width, (float) size.waterFloor()));
    }

    private static Image rectangle(UiContext ui, Color color, float x, float y, float width, float height) {
        Image image = new Image(ui.skin().newDrawable(UiSkin.WHITE, color));
        image.setBounds(x, y, width, height);
        return image;
    }

    /** Out of food, or all of it already lying in the water? */
    private static String refusedDropMessage(AquariumWorld world) {
        return world.food().pellets().isEmpty()
            ? AquariumStrings.NO_FOOD_FREE
            : AquariumStrings.FOOD_IN_THE_WATER;
    }
}
