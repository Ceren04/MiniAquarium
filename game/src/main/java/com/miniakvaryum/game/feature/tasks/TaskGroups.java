package com.miniakvaryum.game.feature.tasks;

import com.miniakvaryum.domain.core.time.LocalClock;
import com.miniakvaryum.domain.feature.tasks.api.Task;
import com.miniakvaryum.domain.feature.tasks.api.TaskService;
import com.miniakvaryum.game.core.UiContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Helpers for routines (D-127) shared by the child's and the parent's screen: the tasks of one
 * routine are shown as one row with "×2", and the routine day is started from the local clock.
 */
final class TaskGroups {

    /** Tasks shown as one row: all tasks of one routine, or a single task of the parent. */
    record Group(List<Task> tasks) {

        /** The task a button acts on (Done, Approve, Cancel...): the oldest one. */
        Task first() {
            return tasks.get(0);
        }

        int count() {
            return tasks.size();
        }
    }

    private TaskGroups() {
    }

    /** Groups the tasks of the same routine, in the order their first task appears. */
    static List<Group> of(List<Task> tasks) {
        Map<String, List<Task>> groups = new LinkedHashMap<>();
        for (Task task : tasks) {
            // Rutin olmayan her görev kendi grubunda; aynı rutinin görevleri bir arada.
            // Önceki günden kalanlar ayrı satır: "(yesterday)" etiketi onlarda görünür.
            String key = task.fromRoutine() ? "r:" + task.routineId() + ":" + task.day() : "t:" + task.id();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(task);
        }
        return groups.values().stream().map(Group::new).toList();
    }

    /** "×3" for three, nothing for one (the count starts at 2). */
    static String countText(int count) {
        return count >= 2 ? String.format(TasksStrings.GROUP_COUNT, count) : "";
    }

    /**
     * "(yesterday)" or "(3 days ago)" for a routine's task made for an earlier day than today's
     * routine day (D-128); empty for today's tasks and for tasks without a day.
     */
    static String earlierDayText(Task task, LocalDate today) {
        if (task.day() == null || today == null) {
            return "";
        }
        LocalDate day;
        try {
            day = LocalDate.parse(task.day());
        } catch (java.time.format.DateTimeParseException e) {
            return "";
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(day, today);
        if (days <= 0) {
            return "";
        }
        return days == 1 ? TasksStrings.YESTERDAY : String.format(TasksStrings.DAYS_AGO, days);
    }

    /**
     * Starts the routine day of the local clock (07:00 starts a new day).
     *
     * @return true if a new day started, so the screen should be built again
     */
    static boolean startDay(UiContext ui, TaskService tasks) {
        LocalDate before = tasks.routineDay();
        ui.session().find(LocalClock.class).ifPresent(clock -> tasks.startDay(clock.now()));
        return !Objects.equals(before, tasks.routineDay());
    }
}
