package com.miniakvaryum.domain.feature.tasks.api;

import com.miniakvaryum.domain.core.events.EventBus;
import com.miniakvaryum.domain.core.time.GameTime;
import com.miniakvaryum.domain.core.util.IdGenerator;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.TxResult;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.tasks.TasksConfig;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Creates tasks, moves them through their life cycle and pays the reward exactly once.
 *
 * <p>Specification section 9.3. Tests: {@code TaskServiceTest}.
 *
 * <p>Rules:
 * <ul>
 *   <li><b>Parent-only</b> methods call {@code parent.requireUnlocked()} as their first line.</li>
 *   <li><b>Validation</b> (create, update): the title is trimmed and must then have 1 to
 *       {@code titleMaxLength} characters; each reward must be 0 to {@code rewardMax}.
 *       Violations throw {@link IllegalArgumentException}.</li>
 *   <li><b>Unknown id</b>: throw {@link IllegalArgumentException}.</li>
 *   <li><b>Wrong state</b> (for example {@code reportDone} on a PENDING task): throw
 *       {@link IllegalStateException}. The only exception is {@code approve} on an APPROVED
 *       task, which returns {@link ApprovalResult#ALREADY_APPROVED}.</li>
 *   <li>Tasks are immutable records: replace the list element with {@code task.withStatus(...)}.</li>
 *   <li>Call {@code onChange.run()} after every successful change, so that it gets saved.</li>
 *   <li><b>Routines</b> (D-127): tasks that come back every day. {@link #startDay} makes their
 *       tasks for the day; a new day starts at {@link #DAY_START_HOUR}:00 local time. Tasks of a
 *       routine that were not done by then disappear; reported (PENDING) and approved ones stay.
 *       A new routine gets its tasks for today at once. Pausing removes today's open ones; a
 *       routine switched on again gets them back at once.</li>
 * </ul>
 */
public final class TaskService {

    private static final String REWARD_REASON = "task";

    /** Hour of the local day at which routines come back (after the night, D-114: 07:00). */
    public static final int DAY_START_HOUR = 7;
    /** Most times a day a routine can be done. */
    public static final int MAX_TIMES_PER_DAY = 5;

    private final List<Task> tasks;
    private final List<Routine> routines;
    /** The day whose routine tasks were made last; null before the first day. */
    private LocalDate routineDay;
    private final Wallet wallet;
    private final ParentSession parent;
    private final GameTime time;
    private final IdGenerator ids;
    private final TasksConfig config;
    private final EventBus events;
    private final Runnable onChange;

    /**
     * @param initial  saved tasks (an empty list for a new game)
     * @param wallet   receives the rewards
     * @param parent   guards the parent-only methods
     * @param time     trusted game time, used as the time of the reward transactions
     * @param ids      creates ids for new tasks
     * @param config   validation limits
     * @param events   where {@link TaskApproved} is published
     * @param onChange called after every successful change
     */
    public TaskService(List<Task> initial, Wallet wallet, ParentSession parent, GameTime time,
            IdGenerator ids, TasksConfig config, EventBus events, Runnable onChange) {
        this(initial, List.of(), null, wallet, parent, time, ids, config, events, onChange);
    }

    /**
     * @param routines   saved routines (D-127)
     * @param routineDay the day whose routine tasks were made last, or null
     */
    public TaskService(List<Task> initial, List<Routine> routines, LocalDate routineDay, Wallet wallet,
            ParentSession parent, GameTime time, IdGenerator ids, TasksConfig config, EventBus events,
            Runnable onChange) {
        this.tasks = new ArrayList<>(Objects.requireNonNull(initial, "initial"));
        this.routines = new ArrayList<>(Objects.requireNonNull(routines, "routines"));
        this.routineDay = routineDay;
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.parent = Objects.requireNonNull(parent, "parent");
        this.time = Objects.requireNonNull(time, "time");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.config = Objects.requireNonNull(config, "config");
        this.events = Objects.requireNonNull(events, "events");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
    }

    /**
     * Parent only. Creates a new ACTIVE task.
     *
     * <p>Guard, validate, create with {@code ids.next()}, add, {@code onChange}.
     *
     * @return the created task
     * @throws IllegalArgumentException if the title or a reward is invalid
     */
    public Task create(String title, int coins, int food) {
        parent.requireUnlocked();
        String cleanTitle = validTitle(title);
        validateRewards(coins, food);
        Task task = new Task(ids.next(), cleanTitle, coins, food, TaskStatus.ACTIVE);
        tasks.add(task);
        onChange.run();
        return task;
    }

    /**
     * Parent only. Changes title and rewards of an ACTIVE task.
     *
     * <p>Guard, find, check ACTIVE, validate, replace, {@code onChange}.
     *
     * @return the updated task
     * @throws IllegalArgumentException if the id is unknown or the title or a reward is invalid
     * @throws IllegalStateException    if the task is not ACTIVE
     */
    public Task update(String id, String title, int coins, int food) {
        parent.requireUnlocked();
        int index = indexOf(id);
        requireStatus(tasks.get(index), TaskStatus.ACTIVE, "update");
        requireNoRoutine(tasks.get(index), "update");
        String cleanTitle = validTitle(title);
        validateRewards(coins, food);
        Task updated = new Task(id, cleanTitle, coins, food, TaskStatus.ACTIVE);
        tasks.set(index, updated);
        onChange.run();
        return updated;
    }

    /**
     * Parent only. Removes an ACTIVE task.
     *
     * <p>Guard, find, check ACTIVE, remove, {@code onChange}.
     *
     * @throws IllegalArgumentException if the id is unknown
     * @throws IllegalStateException    if the task is not ACTIVE
     */
    public void delete(String id) {
        parent.requireUnlocked();
        int index = indexOf(id);
        requireStatus(tasks.get(index), TaskStatus.ACTIVE, "delete");
        requireNoRoutine(tasks.get(index), "delete");
        tasks.remove(index);
        onChange.run();
    }

    /**
     * Child. Reports a task as done: ACTIVE becomes PENDING. No reward is paid yet.
     *
     * <p>Find, check ACTIVE, replace, {@code onChange}. No parent guard here.
     *
     * @throws IllegalArgumentException if the id is unknown
     * @throws IllegalStateException    if the task is not ACTIVE
     */
    public void reportDone(String id) {
        int index = indexOf(id);
        Task task = tasks.get(index);
        requireStatus(task, TaskStatus.ACTIVE, "report as done");
        tasks.set(index, task.withStatus(TaskStatus.PENDING));
        onChange.run();
    }

    /**
     * Child. Takes back a "Done" that was pressed by mistake: PENDING becomes ACTIVE again, no
     * reward (D-120). A routine's task from an earlier day disappears instead (D-130). Needs no parent PIN, like {@link #reportDone}; once a parent has approved
     * the task it cannot be taken back.
     *
     * @throws IllegalArgumentException if the id is unknown
     * @throws IllegalStateException    if the task is not PENDING
     */
    public void cancelDone(String id) {
        int index = indexOf(id);
        Task task = tasks.get(index);
        requireStatus(task, TaskStatus.PENDING, "cancel the report of");
        backToOpenOrGone(index, task);
        onChange.run();
    }

    /**
     * Parent only. Confirms a PENDING task and pays its reward.
     *
     * <ol>
     *   <li>Guard, find. APPROVED: return {@link ApprovalResult#ALREADY_APPROVED}. ACTIVE: throw
     *       {@link IllegalStateException}.</li>
     *   <li>Credit the coins with refId {@code "task:<id>:coin"} and the food with refId
     *       {@code "task:<id>:food"}, reason {@code "task"}, time {@code time.nowMillis()}.
     *       Skip a reward of 0. Both {@code OK} and {@code ALREADY_APPLIED} count as success:
     *       the refId is what guarantees that a reward is never paid twice, even if the game
     *       crashed between paying and saving the new status.</li>
     *   <li>Replace with status APPROVED, publish {@link TaskApproved}, {@code onChange}.</li>
     * </ol>
     */
    public ApprovalResult approve(String id) {
        parent.requireUnlocked();
        int index = indexOf(id);
        Task task = tasks.get(index);
        if (task.status() == TaskStatus.APPROVED) {
            return ApprovalResult.ALREADY_APPROVED;
        }
        requireStatus(task, TaskStatus.PENDING, "approve");
        long now = time.nowMillis();
        pay(Currency.COIN, task.coinReward(), "task:" + id + ":coin", now);
        pay(Currency.FOOD, task.foodReward(), "task:" + id + ":food", now);
        Task approved = task.withStatus(TaskStatus.APPROVED);
        tasks.set(index, approved);
        events.publish(new TaskApproved(approved));
        onChange.run();
        return ApprovalResult.APPROVED;
    }

    /**
     * Parent only. Sends a PENDING task back to ACTIVE; no reward. A routine's task from an
     * earlier day disappears instead (D-130).
     *
     * <p>Guard, find, check PENDING, replace, {@code onChange}.
     *
     * @throws IllegalArgumentException if the id is unknown
     * @throws IllegalStateException    if the task is not PENDING
     */
    public void reject(String id) {
        parent.requireUnlocked();
        int index = indexOf(id);
        Task task = tasks.get(index);
        requireStatus(task, TaskStatus.PENDING, "reject");
        backToOpenOrGone(index, task);
        onChange.run();
    }

    /** Returns all tasks in creation order. The list is a copy. */
    public List<Task> list() {
        return List.copyOf(tasks);
    }

    /** Returns the tasks with the given status, in creation order. */
    public List<Task> list(TaskStatus status) {
        Objects.requireNonNull(status, "status");
        return tasks.stream().filter(task -> task.status() == status).toList();
    }

    // ------------------------------------------------------------ routines (D-127)

    /** All routines in creation order. The list is a copy. */
    public List<Routine> routines() {
        return List.copyOf(routines);
    }

    /** The day whose routine tasks were made last (for the save); null before the first day. */
    public LocalDate routineDay() {
        return routineDay;
    }

    /**
     * Parent only. Creates a routine that is switched on, and gives the child its tasks for today
     * at once.
     *
     * @throws IllegalArgumentException if the title, a reward or the times a day are invalid
     */
    public Routine createRoutine(String title, int coins, int food, int timesPerDay) {
        parent.requireUnlocked();
        String cleanTitle = validTitle(title);
        validateRewards(coins, food);
        validateTimes(timesPerDay);
        Routine routine = new Routine(ids.next(), cleanTitle, coins, food, timesPerDay, true);
        routines.add(routine);
        addTasks(routine, timesPerDay);
        onChange.run();
        return routine;
    }

    /**
     * Parent only. Changes a routine. Today's open tasks of it take the new title and rewards; more
     * times a day add open tasks for today, fewer remove open ones (reported ones stay).
     *
     * @throws IllegalArgumentException if the id is unknown or a value is invalid
     */
    public Routine updateRoutine(String id, String title, int coins, int food, int timesPerDay) {
        parent.requireUnlocked();
        int index = routineIndex(id);
        String cleanTitle = validTitle(title);
        validateRewards(coins, food);
        validateTimes(timesPerDay);
        Routine old = routines.get(index);
        Routine updated = new Routine(id, cleanTitle, coins, food, timesPerDay, old.active());
        routines.set(index, updated);
        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (id.equals(task.routineId()) && task.status() == TaskStatus.ACTIVE) {
                tasks.set(i, new Task(task.id(), cleanTitle, coins, food, TaskStatus.ACTIVE, id, task.day()));
            }
        }
        if (old.active()) {
            int change = timesPerDay - old.timesPerDay();
            if (change > 0) {
                addTasks(updated, change);
            } else {
                removeOpenTasks(id, -change);
            }
        }
        onChange.run();
        return updated;
    }

    /**
     * Parent only. Pauses a routine (its open tasks of today disappear) or switches it on again
     * (its open tasks for today come back at once, up to its times a day).
     *
     * @throws IllegalArgumentException if the id is unknown
     */
    public void setRoutineActive(String id, boolean active) {
        parent.requireUnlocked();
        int index = routineIndex(id);
        Routine routine = routines.get(index);
        if (routine.active() == active) {
            return;
        }
        routines.set(index, new Routine(id, routine.title(), routine.coinReward(), routine.foodReward(),
                routine.timesPerDay(), active));
        if (active) {
            // Tekrar açılan rutin bugünün açık görevlerini hemen geri getirir.
            long open = tasks.stream().filter(t -> id.equals(t.routineId()) && t.status() == TaskStatus.ACTIVE).count();
            addTasks(routines.get(index), (int) Math.max(0, routine.timesPerDay() - open));
        } else {
            removeOpenTasks(id, Integer.MAX_VALUE);
        }
        onChange.run();
    }

    /**
     * Parent only. Removes a routine and its open tasks; reported and approved tasks stay.
     *
     * @throws IllegalArgumentException if the id is unknown
     */
    public void deleteRoutine(String id) {
        parent.requireUnlocked();
        routines.remove(routineIndex(id));
        removeOpenTasks(id, Integer.MAX_VALUE);
        onChange.run();
    }

    /**
     * Starts the routine day that {@code now} falls on. A day starts at {@link #DAY_START_HOUR}:00
     * local time, so 06:59 still belongs to the day before. On another day than the last one the
     * open routine tasks disappear and every routine that is switched on gets new ones, made for
     * that day. Also a clock set back starts its day again (D-128): it only gives open tasks, and a
     * reward still needs the parents. The same day again changes nothing. The game calls this when
     * the tasks are shown and every second while they are open. No parent PIN needed.
     */
    public void startDay(LocalDateTime now) {
        Objects.requireNonNull(now, "now");
        LocalDate day = now.minusHours(DAY_START_HOUR).toLocalDate();
        if (day.equals(routineDay)) {
            return;
        }
        boolean first = routineDay == null;
        if (!first) {
            // Gün bilgisi olmayan eski rutin görevleri (D-128'den önce yapılmış) bitmekte olan güne aittir.
            String ending = routineDay.toString();
            for (int i = 0; i < tasks.size(); i++) {
                Task task = tasks.get(i);
                if (task.fromRoutine() && task.day() == null) {
                    tasks.set(i, new Task(task.id(), task.title(), task.coinReward(), task.foodReward(), task.status(),
                            task.routineId(), ending));
                }
            }
        }
        routineDay = day;
        if (!first) {
            // Gün döndü: yapılmamış rutin görevleri kaybolur, açık rutinler yeniden gelir.
            tasks.removeIf(task -> task.fromRoutine() && task.status() == TaskStatus.ACTIVE);
            for (Routine routine : routines) {
                if (routine.active()) {
                    addTasks(routine, routine.timesPerDay());
                }
            }
        }
        onChange.run();
    }

    private void addTasks(Routine routine, int count) {
        for (int i = 0; i < count; i++) {
            tasks.add(new Task(ids.next(), routine.title(), routine.coinReward(), routine.foodReward(),
                    TaskStatus.ACTIVE, routine.id(), routineDay == null ? null : routineDay.toString()));
        }
    }

    /** Removes up to {@code count} open tasks of a routine, the newest first. */
    private void removeOpenTasks(String routineId, int count) {
        int left = count;
        for (int i = tasks.size() - 1; i >= 0 && left > 0; i--) {
            Task task = tasks.get(i);
            if (routineId.equals(task.routineId()) && task.status() == TaskStatus.ACTIVE) {
                tasks.remove(i);
                left--;
            }
        }
    }

    private int routineIndex(String id) {
        for (int i = 0; i < routines.size(); i++) {
            if (routines.get(i).id().equals(id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown routine id: " + id);
    }

    private static void validateTimes(int timesPerDay) {
        if (timesPerDay < 1 || timesPerDay > MAX_TIMES_PER_DAY) {
            throw new IllegalArgumentException("A routine is done 1 to " + MAX_TIMES_PER_DAY + " times a day");
        }
    }

    // ------------------------------------------------------------ helpers

    /** Credits one reward; 0 is skipped. A refId that was already used counts as paid. */
    private void pay(Currency currency, int amount, String refId, long now) {
        if (amount == 0) {
            return;
        }
        TxResult result = wallet.credit(currency, amount, REWARD_REASON, refId, now);
        if (result != TxResult.OK && result != TxResult.ALREADY_APPLIED) {
            throw new IllegalStateException("Reward " + refId + " could not be paid: " + result);
        }
    }

    private int indexOf(String id) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).id().equals(id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown task id: " + id);
    }

    /**
     * A reported task that is not done after all (Cancel, Reject) becomes open again. A routine's
     * task from an earlier day disappears instead (D-130): its day is over, and today's tasks of
     * the routine are already there.
     */
    private void backToOpenOrGone(int index, Task task) {
        if (fromEarlierDay(task)) {
            tasks.remove(index);
        } else {
            tasks.set(index, task.withStatus(TaskStatus.ACTIVE));
        }
    }

    /** True for a routine's task made for another day than the current routine day. */
    private boolean fromEarlierDay(Task task) {
        return task.fromRoutine() && task.day() != null && routineDay != null
                && !task.day().equals(routineDay.toString());
    }

    /** A routine's task is changed through its routine ({@link #updateRoutine}, {@link #deleteRoutine}). */
    private static void requireNoRoutine(Task task, String action) {
        if (task.fromRoutine()) {
            throw new IllegalStateException("Cannot " + action + " task " + task.id() + ": it belongs to routine "
                    + task.routineId());
        }
    }

    private static void requireStatus(Task task, TaskStatus expected, String action) {
        if (task.status() != expected) {
            throw new IllegalStateException("Cannot " + action + " task " + task.id() + " in status "
                    + task.status() + "; it must be " + expected);
        }
    }

    private String validTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        if (trimmed.isEmpty() || trimmed.length() > config.titleMaxLength()) {
            throw new IllegalArgumentException("The title must have 1 to " + config.titleMaxLength()
                    + " characters");
        }
        return trimmed;
    }

    private void validateRewards(int coins, int food) {
        if (coins < 0 || coins > config.rewardMax() || food < 0 || food > config.rewardMax()) {
            throw new IllegalArgumentException("Rewards must be between 0 and " + config.rewardMax());
        }
    }
}
