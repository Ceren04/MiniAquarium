package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.WorldConfig;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishLeveledUp;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.dirt.api.DirtService;
import com.miniakvaryum.domain.feature.mood.api.Mood;
import com.miniakvaryum.domain.feature.mood.api.MoodService;
import com.miniakvaryum.game.core.GameFeature;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.UiSkin;
import java.util.Optional;
import java.util.function.Function;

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
    private static final float LEVEL_UP_MESSAGE_SECONDS = 3f;
    /** In front of the dirt on the glass (20). */
    private static final int INFO_CARD_Z = 30;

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
        // Mood is its own feature; without it every fish is drawn as happy.
        Function<String, Mood> moods = ui.session().find(MoodService.class)
                .<Function<String, Mood>>map(service -> service::moodOf)
                .orElse(id -> Mood.HAPPY);
        for (FishEntity fish : world.fish()) {
            ui.main().addWorldLayer(10, new FishActor(fish, world, moods, textures));
        }
        // The info card of one fish, only when the mood feature is there (D-090).
        Optional<MoodService> moodService = ui.session().find(MoodService.class);
        Optional<FishInfoPanel> card = moodService.map(service -> new FishInfoPanel(ui.skin(), service, size,
                world::levelOf, fish -> nameOf(world, fish.id()), textures));
        card.ifPresent(panel -> ui.main().addWorldLayer(INFO_CARD_Z, panel));
        Optional<DirtService> dirt = ui.session().find(DirtService.class);
        ui.session().events().subscribe(FishLeveledUp.class, e -> ui.main().showMessage(
                String.format(AquariumStrings.LEVEL_UP, nameOf(world, e.fishId()), e.level()), LEVEL_UP_MESSAGE_SECONDS));

        ui.main().addToggle(AquariumStrings.FEED_BUTTON, on -> {
            feedMode = on;
            card.ifPresent(FishInfoPanel::hide);
        });
        ui.main().addWorldTapHandler((x, y) -> {
            if (!feedMode) {
                if (card.isPresent() && tapOnCard(card.get(), world, ui, x, y)) {
                    return true;
                }
                boolean onDirt = dirt.isPresent() && dirt.get().hasSpotAt(x, y);
                if (card.isPresent() && tapOnFishCard(card.get(), world, onDirt, x, y)) {
                    return true; // a tap on a fish opens (or closes) its card, without bubbles
                }
                if (onDirt) {
                    return false; // the dirt feature wipes the spot; no bubbles behind the glass
                }
                spawnTapBubbles(bubbles, x, y);
                // The pictures above are decoration; the game rules get their own bubbles at the same
                // place, and fish nearby swim to them (D-089).
                world.blowBubbles(x, y);
                return false; // other features may still use the tap
            }
            if (world.dropPellet(x).isEmpty()) {
                  ui.main().showMessage(refusedDropMessage(world), NO_FOOD_MESSAGE_SECONDS);
            }
            return true;
        });

        ui.main().addDebugLine(() -> "Fish: " + world.fish().size() + ", pellets: " + world.food().pellets().size());
    }

    /**
     * A tap on the open card: a skin arrow gives the fish the previous or next model and saves at once
     * (D-093); a tap anywhere else on the card is used up, so the card stays open.
     *
     * @return true if the tap was on the card
     */
    private static boolean tapOnCard(FishInfoPanel card, AquariumWorld world, UiContext ui, float x, float y) {
        int arrow = card.arrowAt(x, y);
        if (arrow != 0) {
            FishEntity fish = card.shownFish();
            int type = arrow < 0 ? FishModels.previous(fish.fishType()) : FishModels.next(fish.fishType());
            if (world.changeFishType(fish.id(), type)) {
                ui.session().requestSave();
            }
            return true;
        }
        return card.covers(x, y);
    }

    /**
     * A tap on a fish opens its card; a second tap on the same fish closes it. A tap anywhere else
     * closes an open card and is not used up (bubbles, dirt). A dirt spot on the glass is in front of
     * the fish, so a tap on a spot wipes it, opens nothing and blows no bubbles (D-092).
     *
     * @return true if the tap hit a fish
     */
    private static boolean tapOnFishCard(FishInfoPanel card, AquariumWorld world, boolean onDirt,
            float x, float y) {
        FishEntity hit = onDirt ? null : fishAt(world, x, y);
        if (hit == null) {
            card.hide();
            return false;
        }
        if (hit == card.shownFish()) {
            card.hide();
        } else {
            card.show(hit);
        }
        return true;
    }

    /** The fish drawn under (x, y), the one in front (added last) if several overlap, or null. */
    private static FishEntity fishAt(AquariumWorld world, double x, double y) {
        for (int i = world.fish().size() - 1; i >= 0; i--) {
            FishEntity fish = world.fish().get(i);
            Vec2 at = fish.state().position();
            float size = FishAnimationMath.levelScale(world.levelOf(fish));
            if (FishInfoMath.hits(at.x(), at.y(), size, x, y)) {
                return fish;
            }
        }
        return null;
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

    /** The fish's name, or "Fish 1", "Fish 2" ... by its place in the aquarium, like the profile. */
    private static String nameOf(AquariumWorld world, String fishId) {
        for (int i = 0; i < world.fish().size(); i++) {
            FishEntity fish = world.fish().get(i);
            if (fish.id().equals(fishId)) {
                String name = fish.toData().name();
                return name != null && !name.isBlank() ? name : String.format(AquariumStrings.FISH_NUMBER, i + 1);
            }
        }
        return String.format(AquariumStrings.FISH_NUMBER, 0);
    }

    /** Out of food, or all of it already lying in the water? */
    private static String refusedDropMessage(AquariumWorld world) {
        return world.food().pellets().isEmpty()
            ? AquariumStrings.NO_FOOD_FREE
            : AquariumStrings.FOOD_IN_THE_WATER;
    }
}
