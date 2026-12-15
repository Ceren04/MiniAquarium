package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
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
import com.miniakvaryum.game.core.ui.CabinLook;
import com.miniakvaryum.game.core.ui.PressButton;
import com.miniakvaryum.game.core.ui.Spinner;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.List;

/**
 * The task list the child sees (specification section 10.5, look D-121). Needs no parent PIN.
 *
 * <pre>
 *  [Back]                      Tasks
 *   +----------------------------------------------------------------+
 *   | To do                                                          |
 *   |   [o] note           [o] note           [o] note      ...  -->   |  ACTIVE: reward, "Done"
 *   |                                                                |
 *   | Waiting for parents                                            |
 *   |   [o] title  reward  (spinner) [Cancel]   [o] ...        -->   |  PENDING (D-111, D-120)
 *   |                                                    Completed: 3|
 *   +----------------------------------------------------------------+
 * </pre>
 * The tasks are paper notes pinned to a see-through sea-green panel in front of the sea
 * backdrop of the shop doors (D-119). Each row scrolls sideways when there are more notes than
 * fit; the "Waiting for parents" part is hidden while nothing waits. The list is rebuilt in
 * {@link #onShow()} and after every action.
 */
final class ChildTasksScreen extends BaseScreen {

    private static final float PANEL_WIDTH = 1100f;
    private static final float ROW_WIDTH = PANEL_WIDTH - UiConfig.GAP * 4;
    private static final float OPEN_NOTE_WIDTH = 310f;
    private static final float OPEN_NOTE_HEIGHT = 200f;
    private static final float WAIT_NOTE_WIDTH = 480f;
    private static final float WAIT_NOTE_HEIGHT = 124f;
    private static final float NOTE_GAP = 34f;
    /** Room above and below the writing on a note (and for the pin). */
    private static final float NOTE_PADDING = 40f;
    private static final float ROW_PADDING = UiConfig.GAP * 1.5f;
    /** Tallest a row of notes gets on the screen; a taller note is cut by the row's edge. */
    private static final float MAX_OPEN_NOTE_HEIGHT = 250f;
    private static final float MAX_WAIT_NOTE_HEIGHT = 190f;
    private static final float ICON = 26f;
    private static final float SPINNER = 40f;
    private static final float DONE_WIDTH = 160f;
    private static final float CANCEL_WIDTH = 130f;
    private static final float[] LEANS = {-1.6f, 1.2f, -0.8f, 1.5f, -1.2f};
    private static final Color PANEL = new Color(0.17f, 0.64f, 0.56f, 0.72f);
    private static final Color BACKDROP_TINT = new Color(0.85f, 0.9f, 0.92f, 1f);
    /** Paper colours of the notes, in turn: yellow, blue, pink, green, orange. */
    private static final Color[] PAPERS = {
        Color.valueOf("FFF6C9"), Color.valueOf("DFF4FF"), Color.valueOf("FFE3EC"),
        Color.valueOf("E5FBE0"), Color.valueOf("FFF0D6"),
    };

    private final UiContext ui;
    private final TaskService tasks;
    private final Table openRow = new Table();
    private final Table waitRow = new Table();
    private final Label waitTitle;
    private final ScrollPane waitScroll;
    private final ScrollPane openScroll;
    private final Label approvedCount;
    private final Table panel = new Table();
    private float sinceDayCheck;
    /** Soft grey of "(yesterday)" on a task that waits from an earlier day (D-128). */
    private static final Color OLD_TEXT = new Color(0.45f, 0.5f, 0.55f, 0.8f);
    private final Cell<ScrollPane> openCell;
    private final Cell<ScrollPane> waitCell;

    ChildTasksScreen(UiContext ui) {
        super(ui.skin());
        this.ui = ui;
        this.tasks = ui.session().get(TaskService.class);
        // Dükkân kapılarının arkasındaki deniz, biraz soluk (D-119); yoksa akvaryumun arka planı.
        Texture sea = ui.shapes().smoothFileOr("inventory/hub-bg.jpg",
                () -> ui.shapes().smoothFileOr("background.png", () -> ui.shapes().rect(4, 4, UiTheme.BACKGROUND)));
        setBackdrop(sea, BACKDROP_TINT);

        Table root = newRootTable();
        root.top().pad(UiConfig.GAP * 2);
        Table header = new Table();
        header.add(button(CoreStrings.BACK, UiSkin.SECONDARY, ui.nav()::showMain))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE).left();
        header.add(new Label(TasksStrings.CHILD_TITLE, skin, UiSkin.TITLE_LIGHT)).expandX();
        header.add().width(UiConfig.MIN_TOUCH_SIZE * 2);   // Back ile dengelemek için boş hücre
        root.add(header).growX().padBottom(UiConfig.GAP).row();

        panel.setBackground(UiSkin.rounded(skin, PANEL, UiTheme.RADIUS_CARD));
        panel.top().left().pad(UiConfig.GAP * 1.5f, UiConfig.GAP * 2, UiConfig.GAP, UiConfig.GAP * 2);

        panel.add(new Label(TasksStrings.TO_DO, skin, UiSkin.LIGHT)).left().row();
        openRow.left().top().pad(UiConfig.GAP / 2f, UiConfig.GAP / 2f, UiConfig.GAP / 2f, UiConfig.GAP / 2f);
        openScroll = sideways(openRow);
        openCell = panel.add(openScroll).width(ROW_WIDTH).height(OPEN_NOTE_HEIGHT + ROW_PADDING);
        panel.row();

        waitTitle = new Label(TasksStrings.WAITING_FOR_PARENTS, skin, UiSkin.LIGHT);
        panel.add(waitTitle).left().padTop(UiConfig.GAP / 2f).row();
        waitRow.left().top().pad(UiConfig.GAP / 2f, UiConfig.GAP / 2f, UiConfig.GAP / 2f, UiConfig.GAP / 2f);
        waitScroll = sideways(waitRow);
        waitCell = panel.add(waitScroll).width(ROW_WIDTH).height(WAIT_NOTE_HEIGHT + ROW_PADDING);
        panel.row();

        approvedCount = new Label("", skin, UiSkin.LIGHT);
        panel.add(approvedCount).right().expandY().bottom();
        root.add(panel).width(PANEL_WIDTH).growY();
    }

    /** A row that scrolls sideways; the mouse wheel works on it without a click first. */
    private ScrollPane sideways(Table row) {
        ScrollPane scroll = new ScrollPane(row);
        scroll.setScrollingDisabled(false, true);
        scroll.setFadeScrollBars(true);
        scroll.setOverscroll(false, false);
        scroll.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                stage.setScrollFocus(scroll);
            }
        });
        return scroll;
    }

    @Override
    protected void onShow() {
        TaskGroups.startDay(ui, tasks);   // sabah 07:00'den sonra rutin görevler gelir (D-127)
        rebuild();
    }

    /** Checks once a second whether a new routine day started while the list is open. */
    @Override
    protected void update(float delta) {
        sinceDayCheck += delta;
        if (sinceDayCheck >= 1f) {
            sinceDayCheck = 0f;
            if (TaskGroups.startDay(ui, tasks)) {
                rebuild();
            }
        }
    }

    private void rebuild() {
        openRow.clearChildren();
        waitRow.clearChildren();
        List<Task> open = tasks.list(TaskStatus.ACTIVE);
        List<Task> waiting = tasks.list(TaskStatus.PENDING);
        int colour = 0;
        if (open.isEmpty()) {
            Table empty = new Table();
            empty.add(new Label(waiting.isEmpty() ? TasksStrings.NO_TASKS : TasksStrings.ALL_DONE, skin, UiSkin.SOFT));
            openRow.add(note(empty, OPEN_NOTE_WIDTH, OPEN_NOTE_HEIGHT, colour++));
        }
        float openRowHeight = OPEN_NOTE_HEIGHT;
        // Aynı rutinin görevleri tek not: "Brush teeth ×3", Done birini bildirir.
        for (TaskGroups.Group group : TaskGroups.of(open)) {
            Task task = group.first();
            Table body = new Table();
            // Uzun başlık kesilmez: satırlara bölünür, gerekirse kelime tireyle kesilir; not uzar.
            Label title = titleLabel(task, OPEN_NOTE_WIDTH - UiConfig.GAP * 2);
            title.setAlignment(Align.center);
            body.add(title).padBottom(UiConfig.GAP / 2f).row();
            body.add(rewardWithCount(task, group.count())).padBottom(UiConfig.GAP / 2f).row();
            body.add(button(TasksStrings.DONE, () -> reportDone(task))).size(DONE_WIDTH, UiConfig.MIN_TOUCH_SIZE);
            float height = Math.max(OPEN_NOTE_HEIGHT, body.getPrefHeight() + NOTE_PADDING);
            openRowHeight = Math.max(openRowHeight, height);
            openRow.add(note(body, OPEN_NOTE_WIDTH, height, colour++)).top().padRight(NOTE_GAP);
        }
        float waitRowHeight = WAIT_NOTE_HEIGHT;
        for (TaskGroups.Group group : TaskGroups.of(waiting)) {
            Task task = group.first();
            // Başlık ve ödül solda; dönen bekleme işareti (D-111) ve kırmızı Cancel (D-120) sağda.
            Table body = new Table();
            body.pad(0f, UiConfig.GAP, 0f, UiConfig.GAP);
            Table text = new Table();
            Label title = titleLabel(task, WAIT_NOTE_WIDTH - CANCEL_WIDTH - SPINNER - UiConfig.GAP * 5);
            text.add(title).left().row();
            String earlier = TaskGroups.earlierDayText(task, tasks.routineDay());
            if (!earlier.isEmpty()) {
                // Önceki günden kalan, hâlâ onay bekleyen görev: soluk gri "(yesterday)".
                Label old = new Label(earlier, new Label.LabelStyle(skin.getFont("default"), OLD_TEXT));
                text.add(old).left().row();
            }
            text.add(rewardWithCount(task, group.count())).left().padTop(UiConfig.GAP / 4f);
            body.add(text).expandX().left();
            body.add(new Spinner(skin, SPINNER, UiTheme.PRIMARY_DARK)).size(SPINNER).padRight(UiConfig.GAP / 2f);
            body.add(PressButton.rounded(skin, TasksStrings.CANCEL, CabinLook.RED, CabinLook.RED_DARK, Color.WHITE,
                    CANCEL_WIDTH, UiConfig.MIN_TOUCH_SIZE, () -> cancelDone(task))).size(CANCEL_WIDTH, UiConfig.MIN_TOUCH_SIZE);
            float height = Math.max(WAIT_NOTE_HEIGHT, body.getPrefHeight() + NOTE_PADDING);
            waitRowHeight = Math.max(waitRowHeight, height);
            waitRow.add(note(body, WAIT_NOTE_WIDTH, height, colour++)).top().padRight(NOTE_GAP);
        }
        // Satırlar en uzun not kadar yükselir (ama ekrandan taşmaz).
        openCell.height(Math.min(openRowHeight, MAX_OPEN_NOTE_HEIGHT) + ROW_PADDING);
        waitCell.height(Math.min(waitRowHeight, MAX_WAIT_NOTE_HEIGHT) + ROW_PADDING);
        panel.invalidateHierarchy();
        // Bekleyen görev yoksa "Waiting for parents" bölümü görünmez.
        boolean anyWaiting = !waiting.isEmpty();
        waitTitle.setVisible(anyWaiting);
        waitScroll.setVisible(anyWaiting);
        approvedCount.setText(String.format(TasksStrings.APPROVED_COUNT, tasks.list(TaskStatus.APPROVED).size()));
        stage.setScrollFocus(openScroll);
    }

    /** The task's title in lines that fit {@code width}, cut with a hyphen if a word is too long. */
    private Label titleLabel(Task task, float width) {
        Label.LabelStyle style = skin.get(UiSkin.HEADING, Label.LabelStyle.class);
        return new Label(TitleLines.wrap(task.title(), style.font, width), style);
    }

    /** A paper note in the next colour, leaning a little. */
    private TaskNote note(Table body, float width, float height, int index) {
        return new TaskNote(skin, ui.shapes(), width, height, PAPERS[index % PAPERS.length],
                LEANS[index % LEANS.length], body);
    }

    /** The reward chip, with "×2" after it when a routine's task is there more than once. */
    private Table rewardWithCount(Task task, int count) {
        Table row = new Table();
        row.add(rewardChip(task));
        String times = TaskGroups.countText(count);
        if (!times.isEmpty()) {
            Label label = new Label(times, new Label.LabelStyle(skin.getFont(UiSkin.HEADING), CabinLook.PURPLE_DARK));
            row.add(label).padLeft(UiConfig.GAP / 2f);
        }
        return row;
    }

    private Table rewardChip(Task task) {
        Table chip = new Table();
        chip.setBackground(UiSkin.rounded(skin, UiTheme.REWARD));
        chip.pad(UiConfig.GAP / 4f, UiConfig.GAP, UiConfig.GAP / 4f, UiConfig.GAP);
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
        stage.addAction(Actions.run(this::rebuild));
    }

    /** Takes back a "Done" pressed by mistake (D-120); no PIN needed. */
    private void cancelDone(Task task) {
        guarded(() -> {
            try {
                tasks.cancelDone(task.id());
            } catch (IllegalArgumentException | IllegalStateException e) {
                // The parents approved or changed the task meanwhile.
                showMessage(TasksStrings.NOT_POSSIBLE, 2f);
            }
            stage.addAction(Actions.run(this::rebuild));
        });
    }
}
