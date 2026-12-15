package com.miniakvaryum.domain.feature.tasks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.feature.economy.EconomyConfig;
import com.miniakvaryum.domain.feature.economy.EconomyFeature;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.security.SecurityConfig;
import com.miniakvaryum.domain.feature.security.SecurityFeature;
import com.miniakvaryum.domain.feature.security.api.ParentAccessException;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.security.api.ParentSessions;
import com.miniakvaryum.domain.feature.tasks.api.Routine;
import com.miniakvaryum.domain.feature.tasks.api.Task;
import com.miniakvaryum.domain.feature.tasks.api.TaskService;
import com.miniakvaryum.domain.feature.tasks.api.TaskStatus;
import com.miniakvaryum.domain.testsupport.TestGame;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Routines: tasks that come back every morning at 07:00, several times a day (D-127). */
class RoutineTest {

    private static final LocalDateTime MONDAY_8 = LocalDateTime.of(2026, 12, 14, 8, 0);

    private final TestGame game = new TestGame();
    private GameSession session;
    private TaskService tasks;
    private Wallet wallet;
    private ParentSession parent;

    @BeforeEach
    void setUp() {
        session = start();
        tasks = session.get(TaskService.class);
        wallet = session.get(Wallet.class);
        parent = session.get(ParentSession.class);
        ParentSessions.forceUnlock(parent);
        tasks.startDay(MONDAY_8);
    }

    private GameSession start() {
        return game.start(new EconomyFeature(EconomyConfig.defaults()),
                new SecurityFeature(SecurityConfig.defaults()),
                new TasksFeature(TasksConfig.defaults()));
    }

    private List<Task> open(Routine routine) {
        return tasks.list(TaskStatus.ACTIVE).stream().filter(t -> routine.id().equals(t.routineId())).toList();
    }

    @Test
    void aNewRoutineGivesItsTasksForTodayAtOnce() {
        Routine teeth = tasks.createRoutine(" Brush teeth ", 5, 1, 3);

        assertThat(teeth.title()).isEqualTo("Brush teeth");
        assertThat(teeth.active()).isTrue();
        assertThat(open(teeth)).extracting(Task::title).containsExactly("Brush teeth", "Brush teeth", "Brush teeth");
    }

    @Test
    void eachTimeIsReportedApprovedAndPaidOnItsOwn() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 3);
        List<Task> today = open(teeth);

        tasks.reportDone(today.get(0).id());
        tasks.reportDone(today.get(1).id());
        tasks.approve(today.get(0).id());

        assertThat(wallet.balance(Currency.COIN)).isEqualTo(5);
        assertThat(open(teeth)).hasSize(1);
        assertThat(tasks.list(TaskStatus.PENDING)).hasSize(1);
        tasks.approve(today.get(1).id());
        assertThat(wallet.balance(Currency.COIN)).isEqualTo(10);
    }

    @Test
    void theNextMorningUndoneTasksDisappearAndNewOnesCome() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 2);
        List<Task> today = open(teeth);
        tasks.reportDone(today.get(0).id());       // done, waits for the parents

        tasks.startDay(MONDAY_8.plusHours(14));    // 22:00, still Monday
        assertThat(open(teeth)).hasSize(1);
        tasks.startDay(MONDAY_8.plusHours(22).plusMinutes(59));   // Tuesday 06:59: still Monday's day
        assertThat(open(teeth)).hasSize(1);

        tasks.startDay(MONDAY_8.plusHours(23));    // Tuesday 07:00
        assertThat(open(teeth)).extracting(Task::id).hasSize(2).doesNotContain(today.get(1).id());
        // The reported one of Monday still waits for the parents.
        assertThat(tasks.list(TaskStatus.PENDING)).extracting(Task::id).containsExactly(today.get(0).id());
    }

    @Test
    void anotherDayAlsoBackwardsStartsAgainButTheSameDayDoesNot() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 1);
        tasks.startDay(MONDAY_8.plusDays(1));
        String tuesday = open(teeth).get(0).id();
        tasks.startDay(MONDAY_8.plusDays(1).plusHours(5));
        assertThat(open(teeth)).extracting(Task::id).containsExactly(tuesday);

        // The developer clock (or the device clock) goes back to Monday: Monday starts again.
        tasks.startDay(MONDAY_8);
        assertThat(open(teeth)).hasSize(1).extracting(Task::id).doesNotContain(tuesday);
        assertThat(open(teeth)).extracting(Task::day).containsExactly("2026-12-14");
    }

    @Test
    void aWaitingTaskWithoutADayGetsTheDayThatEnds() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 1);
        Task made = open(teeth).get(0);
        // As saved before D-128: no day.
        TaskService old = new TaskService(List.of(new Task(made.id(), made.title(), 5, 1, TaskStatus.PENDING,
                teeth.id(), null)), tasks.routines(), MONDAY_8.toLocalDate(), wallet, parent, session.time(),
                () -> "new-id", TasksConfig.defaults(), session.events(), () -> { });

        old.startDay(MONDAY_8.plusDays(1));

        assertThat(old.list(TaskStatus.PENDING)).extracting(Task::day).containsExactly("2026-12-14");
    }

    @Test
    void aTaskFromAnEarlierDayThatIsCancelledOrRejectedDisappears() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 2);
        List<Task> monday = open(teeth);
        tasks.reportDone(monday.get(0).id());
        tasks.reportDone(monday.get(1).id());
        tasks.startDay(MONDAY_8.plusDays(1));

        tasks.cancelDone(monday.get(0).id());   // the child takes it back on Tuesday
        tasks.reject(monday.get(1).id());       // the parents say no on Tuesday

        assertThat(tasks.list(TaskStatus.PENDING)).isEmpty();
        assertThat(open(teeth)).extracting(Task::day).containsExactly("2026-12-15", "2026-12-15");
        assertThat(wallet.balance(Currency.COIN)).isZero();
    }

    @Test
    void todaysTaskThatIsCancelledIsOpenAgain() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 1);
        String id = open(teeth).get(0).id();
        tasks.reportDone(id);

        tasks.cancelDone(id);

        assertThat(open(teeth)).extracting(Task::id).containsExactly(id);
    }

    @Test
    void eachTaskKnowsTheDayItWasMadeFor() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 1);
        String monday = open(teeth).get(0).id();
        tasks.reportDone(monday);

        tasks.startDay(MONDAY_8.plusDays(1));

        assertThat(tasks.list(TaskStatus.PENDING)).extracting(Task::day).containsExactly("2026-12-14");
        assertThat(open(teeth)).extracting(Task::day).containsExactly("2026-12-15");
    }

    @Test
    void aPausedRoutineLosesItsOpenTasksUntilSwitchedOnAgain() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 2);

        tasks.setRoutineActive(teeth.id(), false);
        assertThat(open(teeth)).isEmpty();
        tasks.startDay(MONDAY_8.plusDays(1));
        assertThat(open(teeth)).isEmpty();

        // Switched on again, today's open tasks come back at once, and again every morning.
        tasks.setRoutineActive(teeth.id(), true);
        assertThat(open(teeth)).hasSize(2);
        tasks.startDay(MONDAY_8.plusDays(2));
        assertThat(open(teeth)).hasSize(2);
    }

    @Test
    void changingARoutineChangesTodaysOpenTasks() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 2);
        tasks.reportDone(open(teeth).get(0).id());

        tasks.updateRoutine(teeth.id(), "Brush your teeth", 6, 2, 3);
        assertThat(open(teeth)).extracting(Task::title).containsExactly("Brush your teeth", "Brush your teeth");
        assertThat(open(teeth)).extracting(Task::coinReward).containsExactly(6, 6);
        tasks.updateRoutine(teeth.id(), "Brush your teeth", 6, 2, 1);
        assertThat(open(teeth)).isEmpty();
        assertThat(tasks.list(TaskStatus.PENDING)).hasSize(1);
    }

    @Test
    void deletingARoutineKeepsWhatWasReported() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 2);
        tasks.reportDone(open(teeth).get(0).id());

        tasks.deleteRoutine(teeth.id());

        assertThat(tasks.routines()).isEmpty();
        assertThat(tasks.list(TaskStatus.ACTIVE)).isEmpty();
        assertThat(tasks.list(TaskStatus.PENDING)).hasSize(1);
    }

    @Test
    void aRoutinesTaskIsChangedOnlyThroughTheRoutine() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 1);
        String id = open(teeth).get(0).id();

        assertThatThrownBy(() -> tasks.update(id, "x", 1, 1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> tasks.delete(id)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void routinesAreForParentsAndChecked() {
        assertThatThrownBy(() -> tasks.createRoutine("Brush teeth", 5, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> tasks.createRoutine("Brush teeth", 5, 1, TaskService.MAX_TIMES_PER_DAY + 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> tasks.updateRoutine("nope", "x", 1, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        parent.lock();
        assertThatThrownBy(() -> tasks.createRoutine("Brush teeth", 5, 1, 1))
                .isInstanceOf(ParentAccessException.class);
    }

    @Test
    void routinesAndTheirDayAreSaved() {
        Routine teeth = tasks.createRoutine("Brush teeth", 5, 1, 2);
        tasks.setRoutineActive(teeth.id(), false);
        Routine bed = tasks.createRoutine("Make the bed", 5, 1, 1);
        session.saveNow();

        GameSession later = start();
        TaskService loaded = later.get(TaskService.class);

        assertThat(loaded.routines()).extracting(Routine::title).containsExactly("Brush teeth", "Make the bed");
        assertThat(loaded.routines().get(0).active()).isFalse();
        assertThat(loaded.routineDay()).isEqualTo(MONDAY_8.toLocalDate());
        assertThat(loaded.list(TaskStatus.ACTIVE)).extracting(Task::routineId).containsExactly(bed.id());
        // Same day again: nothing new.
        loaded.startDay(MONDAY_8.plusHours(3));
        assertThat(loaded.list(TaskStatus.ACTIVE)).hasSize(1);
    }
}
