package com.miniakvaryum.domain.feature.inventory;

import com.google.gson.Gson;
import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.module.FeatureContext;
import com.miniakvaryum.domain.core.save.SaveMigrator;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.inventory.api.FishTank;
import com.miniakvaryum.domain.feature.inventory.api.InventoryService;
import com.miniakvaryum.domain.feature.inventory.api.InventoryState;
import com.miniakvaryum.domain.feature.inventory.api.SandArea;
import com.miniakvaryum.domain.feature.trophies.api.ItemReward;
import com.miniakvaryum.domain.feature.trophies.api.TrophyClaimed;
import com.miniakvaryum.domain.feature.trophies.api.TrophyService;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Inventory feature: shop, owned things, accessories, decorations and the places for fish
 * (plan V11, backlog E5.F2 and E5.F3).
 *
 * <p>Provides: {@link InventoryService}. Requires: {@link Wallet}, {@link AquariumWorld},
 * {@link TrophyService}. Listens to: {@link TrophyClaimed}.
 *
 * <p>At every start the things of all collected trophies are offered to the inventory; the ones
 * it already received are skipped. So a save from before this feature gets the trophy things at
 * once, and a crash between collecting and saving loses nothing.
 */
public final class InventoryFeature implements DomainFeature {

    /** Feature id and key of the save section. Never change it. */
    public static final String ID = "inventory";

    private static final int SECTION_VERSION = 1;
    private static final double SAND_SIDE_MARGIN = 40;
    private static final double SAND_BOTTOM = 6;
    private static final double SAND_ABOVE_FLOOR = 30;

    private final InventoryConfig config;
    private final Gson gson = new Gson();
    private InventoryService service;

    public InventoryFeature(InventoryConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void install(FeatureContext ctx) {
        AquariumWorld world = ctx.require(AquariumWorld.class);
        TrophyService trophies = ctx.require(TrophyService.class);
        InventoryState saved = ctx.savedSection()
                .map(s -> gson.fromJson(new SaveMigrator(SECTION_VERSION).migrate(s.version(), s.data()),
                        InventoryState.class))
                .orElseGet(InventoryState::empty);
        FishTank tank = new FishTank() {
            @Override
            public List<String> fishIds() {
                return world.fish().stream().map(FishEntity::id).toList();
            }

            @Override
            public List<String> allFishIds() {
                return world.allFish().stream().map(FishEntity::id).toList();
            }

            @Override
            public List<String> restingFishIds() {
                return world.restingFish().stream().map(FishEntity::id).toList();
            }

            @Override
            public FishType typeOf(String fishId) {
                return world.allFish().stream().filter(f -> f.id().equals(fishId)).findFirst()
                        .map(FishEntity::fishType)
                        .orElseThrow(() -> new IllegalArgumentException("no fish with id " + fishId));
            }

            @Override
            public void rest(String fishId) {
                world.restFish(fishId);
            }

            @Override
            public void wake(String fishId) {
                world.wakeFish(fishId);
            }

            @Override
            public String addFish(FishType type) {
                // A bought fish starts in the middle of the water, without a random number, so
                // that the scripted random numbers of the fish behavior stay the same.
                double width = world.config().world().worldWidth();
                double middleY = (world.config().world().minFishY() + world.config().world().maxFishY()) / 2;
                Vec2 start = new Vec2(width / 2, middleY);
                String id = ctx.ids().next();
                // Every new fish gets its kind right away (D-100): the one of the shop item, trophy or set (D-104).
                world.addFish(new FishEntity(new FishData(id, null, 0, 0, type), start));
                return id;
            }
        };
        service = new InventoryService(config, ctx.require(Wallet.class), tank, sandOf(world), ctx.time()::nowMillis,
                ctx.events(),
                saved == null ? InventoryState.empty() : saved, ctx::requestSave, ctx.random()::nextInt);
        for (ItemReward item : trophies.earnedItems()) {
            service.receive(item.itemId());
        }
        ctx.events().subscribe(TrophyClaimed.class, e -> {
            if (e.milestone().reward() instanceof ItemReward item) {
                service.receive(item.itemId());
            }
        });
        ctx.provide(InventoryService.class, service);
    }

    /**
     * The sand: a little room left and right, and from just above the bottom edge to a little
     * above {@code waterFloor}, where the sand of the background picture ends.
     */
    private static SandArea sandOf(AquariumWorld world) {
        double width = world.config().world().worldWidth();
        double floor = world.config().world().waterFloor();
        return new SandArea(SAND_SIDE_MARGIN, width - SAND_SIDE_MARGIN, SAND_BOTTOM, floor + SAND_ABOVE_FLOOR);
    }

    @Override
    public Optional<SaveSection> save() {
        return Optional.of(new SaveSection(SECTION_VERSION, gson.toJsonTree(service.state())));
    }
}
