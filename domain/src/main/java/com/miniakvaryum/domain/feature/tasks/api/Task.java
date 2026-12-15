package com.miniakvaryum.domain.feature.tasks.api;

/**
 * A real-life task a parent created for the child. Immutable: a change produces a new Task
 * with the same id.
 *
 * @param id         unique id
 * @param title      what to do, for example "Tidy your room"
 * @param coinReward coins paid on approval (0 or more)
 * @param foodReward food paid on approval (0 or more)
 * @param status     where the task is in its life cycle
 * @param routineId  the routine this task was made from for one day (D-127), or null for a task
 *                   the parent created once
 * @param day        the routine day the task was made for ("2026-12-15", D-128), or null if not known
 */
public record Task(String id, String title, int coinReward, int foodReward, TaskStatus status, String routineId,
                   String day) {

    /** A task the parent created once (no routine). */
    public Task(String id, String title, int coinReward, int foodReward, TaskStatus status) {
        this(id, title, coinReward, foodReward, status, null, null);
    }

    /** Returns a copy of this task with another status. */
    public Task withStatus(TaskStatus newStatus) {
        return new Task(id, title, coinReward, foodReward, newStatus, routineId, day);
    }

    /** True if the task was made from a routine. */
    public boolean fromRoutine() {
        return routineId != null;
    }
}
