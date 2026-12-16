package com.miniakvaryum.domain.feature.security;

import com.google.gson.Gson;
import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.module.FeatureContext;
import com.miniakvaryum.domain.core.save.SaveMigrator;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.security.api.PinService;
import com.miniakvaryum.domain.feature.security.api.PinState;
import com.miniakvaryum.domain.feature.security.api.RecoveryState;
import java.util.Objects;
import java.util.Optional;

/**
 * Security feature: the parent PIN and the "parent area is open" flag.
 *
 * <p>Provides: {@link PinService}, {@link ParentSession}. Requires: nothing. Publishes: nothing.
 *
 * <p>The wiring in this class is complete. The rules live in {@link PinService} and
 * {@link ParentSession}, which are skeletons.
 */
public final class SecurityFeature implements DomainFeature {

    /** Feature id and key of the save section. Never change it. */
    public static final String ID = "security";

    private static final int SECTION_VERSION = 1;

    private final SecurityConfig config;
    private final Gson gson = new Gson();
    private PinService pins;

    public SecurityFeature(SecurityConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void install(FeatureContext ctx) {
        Section saved = ctx.savedSection().map(this::readSection).orElse(new Section(null, null));
        pins = new PinService(saved.pin(), saved.recovery(), ctx.time(), config, ctx::requestSave);
        ctx.provide(PinService.class, pins);
        ctx.provide(ParentSession.class, new ParentSession(pins));
    }

    @Override
    public Optional<SaveSection> save() {
        return Optional.of(new SaveSection(SECTION_VERSION, gson.toJsonTree(
                new Section(pins.state().orElse(null), pins.recoveryState().orElse(null)))));
    }

    private Section readSection(SaveSection section) {
        Section parsed = gson.fromJson(new SaveMigrator(SECTION_VERSION).migrate(section.version(), section.data()),
                Section.class);
        return parsed == null ? new Section(null, null) : parsed;
    }

    /**
     * Shape of the save section: {@code { "pin": { ... }, "recovery": { ... } }}; a part that is not
     * set is left out ({@code {}} while no PIN is set). "recovery" is the secret date (D-142).
     */
    private record Section(PinState pin, RecoveryState recovery) {
    }
}
