package com.miniakvaryum.domain.feature.mood;

import com.google.gson.Gson;
import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.module.FeatureContext;
import com.miniakvaryum.domain.core.save.SaveMigrator;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.food.FishFed;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.dirt.api.DirtService;
import com.miniakvaryum.domain.feature.mood.api.MoodService;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Mood feature: fish are happy, normal or unhappy depending on feeding and dirt.
 *
 * <p>Provides: {@link MoodService}. Requires: {@link AquariumWorld}, {@link DirtService}.
 * Listens to: {@link FishFed}.
 */
public final class MoodFeature implements DomainFeature {

    /** Feature id and key of the save section. Never change it. */
    public static final String ID = "mood";

    private static final int SECTION_VERSION = 1;

    private final MoodConfig config;
    private final Gson gson = new Gson();
    private MoodService service;

    public MoodFeature(MoodConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void install(FeatureContext ctx) {
        Map<String, Long> saved = ctx.savedSection()
                .map(s -> gson.fromJson(new SaveMigrator(SECTION_VERSION).migrate(s.version(), s.data()), Section.class))
                .map(Section::lastFedMillis)
                .orElse(Map.of());
        AquariumWorld world = ctx.require(AquariumWorld.class);
        DirtService dirt = ctx.require(DirtService.class);
        service = new MoodService(saved == null ? Map.of() : saved,
                world.allFish().stream().map(FishEntity::id).toList(),
                () -> ctx.time().nowMillis(), dirt::levelPercent, config, ctx::requestSave);
        ctx.events().subscribe(FishFed.class, e -> service.fed(e.fishId()));
        ctx.provide(MoodService.class, service);
    }

    @Override
    public Optional<SaveSection> save() {
        return Optional.of(new SaveSection(SECTION_VERSION,
                gson.toJsonTree(new Section(service.savedLastFedMillis()))));
    }

    /** Shape of the save section: {@code { "lastFedMillis": { "f-1": 1700000000000 } }}. */
    private record Section(Map<String, Long> lastFedMillis) {
    }
}
