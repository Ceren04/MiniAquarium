package com.miniakvaryum.domain.feature.tasks.api;

/**
 * A task that comes back every day (D-127), for example "Brush teeth" three times a day. Every
 * morning at {@link TaskService#DAY_START_HOUR} the game makes {@code timesPerDay} ordinary
 * tasks from it ({@link Task#routineId()}); each one is reported, approved and paid on its own.
 *
 * @param id          unique id
 * @param title       what to do
 * @param coinReward  coins for each time
 * @param foodReward  food for each time
 * @param timesPerDay how many times a day, 1 to {@link TaskService#MAX_TIMES_PER_DAY}
 * @param active      false while the parent has paused it: it does not come back
 */
public record Routine(String id, String title, int coinReward, int foodReward, int timesPerDay, boolean active) {
}
