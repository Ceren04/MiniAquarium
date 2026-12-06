package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.tasks.api.Task;
import com.miniakvaryum.domain.feature.tasks.api.TaskService;
import com.miniakvaryum.domain.feature.tasks.api.TaskStatus;
import com.miniakvaryum.game.core.CoreStrings;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.Amount;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.Spinner;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.List;

/**
 * The task list the child sees (specification section 10.5). Needs no parent PIN.
 *
 * <ul>
 *   <li>ACTIVE tasks: title, rewards and a button {@link TasksStrings#DONE} that calls
 *       {@code reportDone}.</li>
 *   <li>PENDING tasks: title and a turning wait sign ({@link com.miniakvaryum.game.core.ui.Spinner}).</li>
 *   <li>The number of APPROVED tasks, and a back button.</li>
 * </ul>
 * The list is rebuilt in {@link #onShow()} and after every action.
 */
final class ChildTasksScreen extends BaseScreen {

    private static final float TITLE_WIDTH = 560f;
    private static final float LIST_WIDTH = 1000f;
    private static final float LIST_HEIGHT = 440f;
    private static final float ROW_WIDTH = LIST_WIDTH - UiConfig.GAP * 2;
    private static final float ACTION_WIDTH = 190f;
    private static final float CHIP_WIDTH = 200f;
    private static final float ICON = 28f;
    private static final float SPINNER = 44f;

    private final UiContext ui;
    private final TaskService tasks;
    private final Table list = new Table();
    private final Label approvedCount;

    ChildTasksScreen(UiContext ui) {
        super(ui.skin());
        this.ui = ui;
        this.tasks = ui.session().get(TaskService.class);

        Table root = newRootTable();
        root.add(new Label(TasksStrings.CHILD_TITLE, skin, UiSkin.TITLE)).padBottom(UiConfig.GAP * 2).row();

        list.top();
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFadeScrollBars(false);
        root.add(scroll).size(LIST_WIDTH, LIST_HEIGHT).padBottom(UiConfig.GAP * 2).row();

        approvedCount = new Label("", skin, UiSkin.SOFT);
        root.add(approvedCount).padBottom(UiConfig.GAP * 2).row();
        root.add(button(CoreStrings.BACK, UiSkin.SECONDARY, ui.nav()::showMain)).minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE);
    }

    @Override
    protected void onShow() {
        rebuild();
    }

    private void rebuild() {
        list.clearChildren();
        List<Task> open = tasks.list(TaskStatus.ACTIVE);
        List<Task> waiting = tasks.list(TaskStatus.PENDING);
        if (open.isEmpty() && waiting.isEmpty()) {
            Table empty = new Table();
            empty.setBackground(UiSkin.card(skin));
            empty.add(new Label(TasksStrings.NO_TASKS, skin, UiSkin.SOFT));
            list.add(empty).width(ROW_WIDTH).pad(UiConfig.GAP / 2);
        }
        for (Task task : open) {
            Table row = taskRow(task);
            row.add(button(TasksStrings.DONE, () -> reportDone(task)))
                    .size(ACTION_WIDTH, UiConfig.MIN_TOUCH_SIZE);
            list.add(row).width(ROW_WIDTH).pad(UiConfig.GAP / 2).row();
        }
        for (Task task : waiting) {
            Table row = taskRow(task);
            // A turning "wait" sign instead of the words, until the parents approve (D-111).
            row.add(new Spinner(skin, SPINNER, UiTheme.PRIMARY_DARK)).width(ACTION_WIDTH).height(UiConfig.MIN_TOUCH_SIZE);
            list.add(row).width(ROW_WIDTH).pad(UiConfig.GAP / 2).row();
        }
        approvedCount.setText(String.format(TasksStrings.APPROVED_COUNT, tasks.list(TaskStatus.APPROVED).size()));
    }

    /** A white rounded row with the title and a yellow reward chip; the caller adds the action. */
    private Table taskRow(Task task) {
        Table row = new Table();
        row.setBackground(UiSkin.rounded(skin, UiTheme.CARD, UiTheme.RADIUS_CARD));
        row.pad(UiConfig.GAP, UiConfig.GAP * 2, UiConfig.GAP, UiConfig.GAP);
        Label title = new Label(task.title(), skin);
        title.setEllipsis(true);
        title.setAlignment(Align.left);
        row.add(title).width(TITLE_WIDTH).left();
        // Fixed columns, so the chip and the action never move or run over each other (D-111).
        row.add(rewardChip(task)).width(CHIP_WIDTH).left().padRight(UiConfig.GAP);
        row.add().expandX();
        return row;
    }

    private Table rewardChip(Task task) {
        Table chip = new Table();
        chip.setBackground(UiSkin.rounded(skin, UiTheme.REWARD));
        chip.pad(UiConfig.GAP / 2f, UiConfig.GAP, UiConfig.GAP / 2f, UiConfig.GAP);
        chip.add(Amount.coinsAndFood(skin, ui.shapes(), task.coinReward(), task.foodReward(), ICON));
        return chip;
    }

    private void reportDone(Task task) {
        try {
            tasks.reportDone(task.id());
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The list was out of date (for example the parent changed the task meanwhile).
            showMessage(TasksStrings.NOT_POSSIBLE, 2f);
        }
        rebuild();
    }
}
