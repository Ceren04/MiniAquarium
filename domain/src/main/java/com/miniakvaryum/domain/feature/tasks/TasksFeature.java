package com.miniakvaryum.domain.feature.tasks;

import com.google.gson.Gson;
import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.module.FeatureContext;
import com.miniakvaryum.domain.core.save.SaveMigrator;
import com.miniakvaryum.domain.core.save.SaveSection;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.tasks.api.Routine;
import com.miniakvaryum.domain.feature.tasks.api.Task;
import com.miniakvaryum.domain.feature.tasks.api.TaskApproved;
import com.miniakvaryum.domain.feature.tasks.api.TaskService;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Tasks feature: parents create tasks, the child reports them, parents approve, rewards are paid.
 *
 * <p>Provides: {@link TaskService}. Requires: {@link Wallet} (economy), {@link ParentSession}
 * (security). Publishes: {@link TaskApproved}.
 *
 * <p>The wiring in this class is complete. The rules live in {@link TaskService}, which is a
 * skeleton.
 */
public final class TasksFeature implements DomainFeature {

    /** Feature id and key of the save section. Never change it. */
    public static final String ID = "tasks";

    private static final int SECTION_VERSION = 1;

    private final TasksConfig config;
    private final Gson gson = new Gson();
    private TaskService service;

    public TasksFeature(TasksConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void install(FeatureContext ctx) {
        Section saved = ctx.savedSection().map(this::readSection).orElse(new Section(List.of(), null, null));
        List<Routine> routines = saved.routines() == null ? List.of() : saved.routines();
        LocalDate day = saved.routineDay() == null ? null : LocalDate.parse(saved.routineDay());
        service = new TaskService(saved.tasks(), routines, day, ctx.require(Wallet.class),
                ctx.require(ParentSession.class), ctx.time(), ctx.ids(), config, ctx.events(), ctx::requestSave);
        ctx.provide(TaskService.class, service);
    }

    @Override
    public Optional<SaveSection> save() {
        // Rutin yoksa bu alanlar hiç yazılmaz: eski kayıtlar aynen geri yazılır.
        List<Routine> routines = service.routines().isEmpty() ? null : service.routines();
        String day = service.routineDay() == null ? null : service.routineDay().toString();
        return Optional.of(new SaveSection(SECTION_VERSION, gson.toJsonTree(new Section(service.list(), routines, day))));
    }

    private Section readSection(SaveSection section) {
        Section parsed = gson.fromJson(new SaveMigrator(SECTION_VERSION).migrate(section.version(), section.data()),
                Section.class);
        if (parsed == null || parsed.tasks() == null) {
            throw new IllegalStateException("The '" + ID + "' section of the save file has no task list");
        }
        return parsed;
    }

    /**
     * Shape of the save section: {@code { "tasks": [ ... ], "routines": [ ... ], "routineDay": "2026-12-15" }};
     * the last two only once there are routines (D-127).
     */
    private record Section(List<Task> tasks, List<Routine> routines, String routineDay) {
    }
}
