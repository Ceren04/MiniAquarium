package com.miniakvaryum.domain.feature.games;

import com.google.gson.Gson;
import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.module.FeatureContext;
import com.miniakvaryum.domain.core.save.SaveMigrator;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.feature.bedtime.api.BedtimeService;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.energy.api.EnergyService;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRecord;
import com.miniakvaryum.domain.feature.games.api.GamesService;
import com.miniakvaryum.domain.feature.games.api.Level;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Games feature: the nine learning games of the games plan.
 *
 * <p>Provides: {@link GamesService}. Requires: {@link EnergyService}, {@link BedtimeService},
 * {@link Wallet}. Save section {@code games} v1: records per {@code GAME:LEVEL}, tutorials seen,
 * next run number, last age group.
 */
public final class GamesFeature implements DomainFeature {

    /** Feature id and key of the save section. Never change it. */
    public static final String ID = "games";

    private static final int SECTION_VERSION = 1;

    private final GamesConfig config;
    private final Gson gson = new Gson();
    private GamesService service;

    public GamesFeature(GamesConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void install(FeatureContext ctx) {
        GamesService.Saved saved = ctx.savedSection()
                .map(s -> gson.fromJson(new SaveMigrator(SECTION_VERSION).migrate(s.version(), s.data()), Section.class))
                .map(GamesFeature::fromSection)
                .orElse(GamesService.Saved.empty());
        service = new GamesService(config, ctx.require(EnergyService.class), ctx.require(BedtimeService.class),
                ctx.require(Wallet.class), ctx.time()::nowMillis, ctx.events(), ctx.random(), saved, ctx::requestSave);
        ctx.provide(GamesService.class, service);
    }

    @Override
    public Optional<SaveSection> save() {
        return Optional.of(new SaveSection(SECTION_VERSION, gson.toJsonTree(toSection(service.saved()))));
    }

    private static GamesService.Saved fromSection(Section section) {
        Map<GameId, Map<Level, GameRecord>> records = new EnumMap<>(GameId.class);
        if (section.records() != null) {
            section.records().forEach((key, r) -> {
                String[] parts = key.split(":");
                if (parts.length == 2 && known(GameId.class, parts[0]) && known(Level.class, parts[1])) {
                    records.computeIfAbsent(GameId.valueOf(parts[0]), g -> new EnumMap<>(Level.class))
                            .put(Level.valueOf(parts[1]), r);
                }
            });
        }
        Set<GameId> tutorials = new HashSet<>();
        if (section.tutorialsSeen() != null) {
            section.tutorialsSeen().stream().filter(t -> known(GameId.class, t)).map(GameId::valueOf).forEach(tutorials::add);
        }
        AgeGroup group = section.lastGroup() != null && known(AgeGroup.class, section.lastGroup())
                ? AgeGroup.valueOf(section.lastGroup()) : null;
        return new GamesService.Saved(records, tutorials, section.nextRun(), group);
    }

    private static Section toSection(GamesService.Saved saved) {
        Map<String, GameRecord> records = new HashMap<>();
        saved.records().forEach((game, levels) -> levels.forEach((level, r) -> records.put(game + ":" + level, r)));
        return new Section(records, saved.tutorialsSeen().stream().map(Enum::name).sorted().toList(), saved.nextRun(),
                saved.lastGroup() == null ? null : saved.lastGroup().name());
    }

    private static <E extends Enum<E>> boolean known(Class<E> type, String name) {
        for (E e : type.getEnumConstants()) {
            if (e.name().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** Shape of the save section. */
    private record Section(Map<String, GameRecord> records, List<String> tutorialsSeen, long nextRun,
            String lastGroup) {
    }
}
