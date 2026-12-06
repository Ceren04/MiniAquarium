package com.miniakvaryum.domain.feature.aquarium;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.miniakvaryum.domain.core.events.EventBus;
import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.module.FeatureContext;
import com.miniakvaryum.domain.core.save.SaveMigrator;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishBrain;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishLeveledUp;
import com.miniakvaryum.domain.feature.aquarium.api.fish.LevelRules;
import com.miniakvaryum.domain.feature.aquarium.api.food.FishFed;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodField;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodService;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Aquarium feature: the fish, the pellets and the simulation that moves them.
 *
 * <p>Provides: {@link AquariumWorld}, {@link FoodService}. Requires: {@link Wallet} (economy).
 * Publishes: {@link FishFed}, {@link FishLeveledUp}.
 *
 * <p>This class creates or loads the fish, credits offline time to their age and saves them.
 * The rules live in the classes under {@code api}: {@code FishBrain}, {@code LevelRules},
 * {@code FoodField}/{@code FoodService} and {@code BubbleField}.
 */
public final class AquariumFeature implements DomainFeature {

    /** Feature id and key of the save section. Never change it. */
    public static final String ID = "aquarium";

    /** 1: id, name, feedCount, aquariumMillis. 2: plus fishType, a number from 1 (D-093). */
    private static final int SECTION_VERSION = 2;

    private final AquariumConfig config;
    private final Gson gson = new Gson();
    /** Last level seen per fish id; runtime only, levels are never saved. */
    private final Map<String, Integer> knownLevels = new HashMap<>();
    private AquariumWorld world;
    private EventBus events;

    public AquariumFeature(AquariumConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void install(FeatureContext ctx) {
        List<FishData> data = ctx.savedSection().map(this::readSection).orElseGet(() -> newGameFish(ctx));

        // Positions are never saved: every fish gets a fresh random position at start-up.
        List<FishEntity> fish = new ArrayList<>();
        for (FishData one : data) {
            // The level before the offline time: a level reached while the app was closed is
            // announced after the first frame, when the UI listens.
            knownLevels.put(one.id(), LevelRules.levelOf(one.feedCount(), one.aquariumMillis(), config.fish()));
            FishEntity entity = new FishEntity(one, randomPosition(ctx.random()));
            // Time that passed while the app was closed counts as time in the aquarium.
            entity.addAquariumMillis(ctx.creditedGap().millis());
            fish.add(entity);
        }

        FoodField field = new FoodField(config);
        FoodService foodService = new FoodService(field, ctx.require(Wallet.class), ctx.time(), ctx.ids(),
                config, ctx.events());
        world = new AquariumWorld(config, fish, field, foodService, new FishBrain(config, ctx.random()));
        events = ctx.events();

        ctx.provide(AquariumWorld.class, world);
        ctx.provide(FoodService.class, foodService);
    }

    @Override
    public void tick(double dtSeconds) {
        world.update(dtSeconds);
        announceLevelUps();
    }

    /** Publishes {@link FishLeveledUp} for every fish whose level went up since the last frame. */
    private void announceLevelUps() {
        for (FishEntity one : world.fish()) {
            int level = world.levelOf(one);
            Integer known = knownLevels.put(one.id(), level);
            if (known != null && level > known) {
                events.publish(new FishLeveledUp(one.id(), level));
            }
        }
    }

    @Override
    public Optional<SaveSection> save() {
        List<FishData> data = world.fish().stream().map(FishEntity::toData).toList();
        return Optional.of(new SaveSection(SECTION_VERSION, gson.toJsonTree(new Section(data))));
    }

    private List<FishData> newGameFish(FeatureContext ctx) {
        List<FishData> fish = new ArrayList<>();
        for (int i = 0; i < config.fish().initialFishCount(); i++) {
            // The fish of a new game get types 1, 2, 3 ..., so they look different (D-093).
            fish.add(new FishData(ctx.ids().next(), null, 0, 0, FishData.FIRST_FISH_TYPE + i));
        }
        return fish;
    }

    /** A random point inside the area fish may use. Draws x first, then y. */
    private Vec2 randomPosition(RandomSource random) {
        WorldConfig w = config.world();
        double x = w.minFishX() + random.nextDouble() * (w.maxFishX() - w.minFishX());
        double y = w.minFishY() + random.nextDouble() * (w.maxFishY() - w.minFishY());
        return new Vec2(x, y);
    }

    private List<FishData> readSection(SaveSection section) {
        Section parsed = gson.fromJson(new SaveMigrator(SECTION_VERSION)
                .step(1, AquariumFeature::addFishTypes).migrate(section.version(), section.data()),
                Section.class);
        if (parsed == null || parsed.fish() == null) {
            throw new IllegalStateException("The '" + ID + "' section of the save file has no fish list");
        }
        return parsed.fish();
    }

    /**
     * Version 1 to 2: every fish gets type 1. A fish type that a test build wrote as a name (for
     * example "BLUE") is replaced too, so the number can be read.
     */
    private static JsonElement addFishTypes(JsonElement json) {
        if (json.isJsonObject() && json.getAsJsonObject().get("fish") instanceof JsonArray fish) {
            for (JsonElement one : fish) {
                if (one.isJsonObject()) {
                    one.getAsJsonObject().addProperty("fishType", FishData.FIRST_FISH_TYPE);
                }
            }
        }
        return json;
    }

    /** Shape of the save section: {@code { "fish": [ ... ] }}. */
    private record Section(List<FishData> fish) {
    }
}
