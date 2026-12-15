package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.security.api.ParentAccessException;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.tasks.TasksConfig;
import com.miniakvaryum.domain.feature.tasks.api.ApprovalResult;
import com.miniakvaryum.domain.feature.tasks.api.Routine;
import com.miniakvaryum.domain.feature.tasks.api.Task;
import com.miniakvaryum.domain.feature.tasks.api.TaskService;
import com.miniakvaryum.domain.feature.tasks.api.TaskStatus;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.Amount;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.CabinLook;
import com.miniakvaryum.game.core.ui.PressButton;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The parent area (specification section 10.5) in the "captain's cabin" look (D-122). It is
 * opened by the PIN gate after a correct PIN, so the {@code ParentSession} is unlocked while it
 * is visible.
 *
 * <ul>
 *   <li>A wooden clipboard with a brass plate "Parent area" and a sheet of paper on it.</li>
 *   <li>Tabs on the paper: {@link TasksStrings#TAB_TO_CHECK} (PENDING: Approve, Reject),
 *       {@link TasksStrings#TAB_OPEN} (ACTIVE: Edit, Delete) and {@link TasksStrings#TAB_APPROVED},
 *       each with the number of its tasks. The screen opens on "To check" when something waits,
 *       otherwise on "Open".</li>
 *   <li>{@link TasksStrings#NEW_TASK_BUTTON} opens the task form over the board; "Edit" opens
 *       the same form with the task in it (D-027). Enter saves, Escape closes it.</li>
 *   <li>{@link TasksStrings#LOCK_AND_BACK} locks and returns to the main screen. Leaving the
 *       screen in any other way locks too ({@link #hide()}).</li>
 *   <li>Domain errors (validation, wrong state, locked) are shown as short messages.</li>
 * </ul>
 */
final class ParentScreen extends BaseScreen {

    /** The three tabs and the task status each one lists. */
    private enum Tab {
        TO_CHECK(TaskStatus.PENDING, TasksStrings.TAB_TO_CHECK, TasksStrings.HINT_TO_CHECK, TasksStrings.EMPTY_TO_CHECK),
        OPEN(TaskStatus.ACTIVE, TasksStrings.TAB_OPEN, TasksStrings.HINT_OPEN, TasksStrings.EMPTY_OPEN),
        APPROVED(TaskStatus.APPROVED, TasksStrings.TAB_APPROVED, TasksStrings.HINT_APPROVED, TasksStrings.EMPTY_APPROVED);

        private final TaskStatus status;
        private final String name;
        private final String hint;
        private final String empty;

        Tab(TaskStatus status, String name, String hint, String empty) {
            this.status = status;
            this.name = name;
            this.hint = hint;
            this.empty = empty;
        }
    }

    private static final float BOARD_WIDTH = 980f;
    private static final float PLATE_HEIGHT = 64f;
    private static final float RIVET = 14f;
    private static final float TAB_WIDTH = 190f;
    private static final float TAB_HEIGHT = 52f;
    private static final float BADGE = 30f;
    private static final float NEW_TASK_WIDTH = 200f;
    private static final float ROW_HEIGHT = 66f;
    private static final float STRIPE = 8f;
    private static final float TITLE_WIDTH = 300f;
    private static final float CHIP_WIDTH = 190f;
    private static final float WIDE_BUTTON = 140f;
    private static final float NARROW_BUTTON = 130f;
    private static final float BUTTON_HEIGHT = UiConfig.MIN_TOUCH_SIZE - 6f;
    private static final float ICON = 26f;
    private static final float LOCK_ICON = 30f;
    private static final float HINT_SCALE = 0.8f;
    private static final float FIELD_WIDTH = 600f;
    private static final float REWARD_FIELD_WIDTH = 220f;
    private static final float FIELD_HEIGHT = 56f;
    private static final float FORM_BUTTON = 220f;
    private static final float MESSAGE_SECONDS = 2.5f;
    private static final float HELP = 44f;
    private static final int ARROW = 16;
    private static final float NEW_ROUTINE_WIDTH = 170f;
    private static final float ROUTINE_ROW_WIDTH = 380f;
    private static final float ROUTINE_ROW_HEIGHT = 58f;
    private static final float ROUTINE_BADGE = 34f;
    private static final float ROUTINE_TITLE_WIDTH = 170f;
    private static final float PAUSED_ALPHA = 0.55f;
    private static final float TIMES_WIDTH = 50f;
    private static final float STEP = 36f;
    /** Soft grey of "(yesterday)" on a task that waits from an earlier day (D-128). */
    private static final Color OLD_TEXT = new Color(0.45f, 0.5f, 0.55f, 1f);
    private static final Color HELP_FACE = Color.valueOf("F5B820");
    private static final Color HELP_BASE = Color.valueOf("C98A12");
    private static final Color SCRIM = new Color(0.05f, 0.08f, 0.14f, 0.6f);
    /** The game uses the default tasks config (see DomainFeatures); the domain checks again. */
    private static final TasksConfig LIMITS = TasksConfig.defaults();

    private final UiContext ui;
    private final TaskService tasks;
    private final ParentSession parent;
    private final Texture circle;
    private final Texture blank;

    private final Map<Tab, Table> tabBoxes = new EnumMap<>(Tab.class);
    private final Map<Tab, Label> tabNames = new EnumMap<>(Tab.class);
    private final Map<Tab, Label> tabCounts = new EnumMap<>(Tab.class);
    private final Table list = new Table();
    private final Label hint;
    private Tab tab = Tab.OPEN;

    // ---- the task form over the board, and its help window
    private final Table form = new Table();
    private final Table help = new Table();
    private final Label formTitle;
    private final TextField titleField;
    private final TextField coinsField;
    private final TextField foodField;
    private final Table formPaper = new Table();
    /** True while the form is for a routine (D-127), false for a single task. */
    private boolean routineForm;
    /** Id of the routine loaded into the form by tapping its row; null for a new routine. */
    private String editingRoutineId;
    private int formTimes = 1;
    // ---- routines: the folding "Every day" box above the tabs (D-127)
    private final Table routineBox = new Table();
    private boolean routinesOpen;
    private final Texture arrowOpen;
    private final Texture arrowClosed;
    private final Texture coin;
    private float sinceDayCheck;
    /** Id of the task loaded into the form by "Edit"; null while the form creates a new task. */
    private String editingId;

    ParentScreen(UiContext ui) {
        super(ui.skin());
        this.ui = ui;
        this.tasks = ui.session().get(TaskService.class);
        this.parent = ui.session().get(ParentSession.class);
        Texture sea = ui.shapes().smoothFileOr(CabinLook.BACKDROP,
                () -> ui.shapes().smoothFileOr("background.png", () -> ui.shapes().rect(4, 4, UiTheme.BACKGROUND)));
        setBackdrop(sea, CabinLook.BACKDROP_TINT);
        circle = ui.shapes().smoothFileOr("icons/circle.png", () -> ui.shapes().circle(128, Color.WHITE));
        blank = ui.shapes().rect(4, 4, Color.WHITE);
        arrowOpen = ui.shapes().triangle(ARROW, ARROW, CabinLook.PURPLE_DARK, ShapeTextures.Tip.UP);
        arrowClosed = ui.shapes().triangle(ARROW, ARROW, CabinLook.PURPLE_DARK, ShapeTextures.Tip.RIGHT);
        coin = Amount.icon(ui.shapes(), Amount.Kind.COIN);

        Table root = newRootTable();
        root.top();
        // ---- üst satır: kilitle ve geri dön
        Table header = new Table();
        header.add(lockButton()).minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE).left();
        header.add().expandX();
        root.add(header).growX().row();

        // ---- pano: pirinç tabela, ahşap çerçeve, kâğıt
        Table plate = (Table) plate(TasksStrings.PARENT_TITLE).getParent();
        root.add(plate).height(PLATE_HEIGHT).row();
        Table paper = new Table();
        paper.setBackground(UiSkin.outlined(skin, CabinLook.PAPER, CabinLook.INK, 8, 3));
        paper.top().pad(UiConfig.GAP * 1.5f, UiConfig.GAP * 2.5f, UiConfig.GAP, UiConfig.GAP * 2.5f);
        paper.add(routineBox).growX().padBottom(UiConfig.GAP).row();
        paper.add(tabRow()).growX().row();
        paper.add(rule()).growX().height(2f).padTop(UiConfig.GAP).row();
        list.top();
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFadeScrollBars(true);
        scroll.setOverscroll(false, false);
        scroll.setScrollingDisabled(true, false);
        scroll.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                stage.setScrollFocus(scroll);   // fare tekerleği tıklamadan çalışsın
            }
        });
        paper.add(scroll).grow().row();
        hint = new Label("", new Label.LabelStyle(skin.getFont("default"), CabinLook.HINT));
        hint.setFontScale(hint.getStyle().font.getData().scaleX * HINT_SCALE);
        paper.add(hint).padTop(UiConfig.GAP / 2f);

        Table board = new Table();
        board.setBackground(UiSkin.outlined(skin, CabinLook.WOOD, CabinLook.INK, 22, 5));
        board.pad(PLATE_HEIGHT / 2f + UiConfig.GAP, UiConfig.GAP * 2.5f, UiConfig.GAP * 2, UiConfig.GAP * 2.5f);
        board.add(paper).grow();
        // Tabela panonun üst kenarına biner: pano yukarı kayar, tabela önde çizilir.
        root.add(board).width(BOARD_WIDTH).growY().padTop(-PLATE_HEIGHT / 2f);
        plate.toFront();

        // ---- görev formu (panonun üstünde açılır)
        formTitle = new Label(TasksStrings.NEW_TASK, new Label.LabelStyle(skin.getFont(UiSkin.HEADING), CabinLook.INK));
        titleField = field(TasksStrings.TITLE_FIELD, false);
        coinsField = field(TasksStrings.COINS_FIELD, true);
        foodField = field(TasksStrings.FOOD_FIELD, true);
        buildForm();

        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (help.isVisible()) {
                    if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                        closeHelp();
                        return true;
                    }
                    return false;
                }
                if (!form.isVisible()) {
                    return false;
                }
                switch (keycode) {
                    case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> guarded(ParentScreen.this::submitForm);
                    case Input.Keys.ESCAPE -> closeForm();
                    default -> {
                        return false;
                    }
                }
                return true;
            }
        });
    }

    // ------------------------------------------------------------ building

    /** "Lock & back" with a small padlock in front of the text. */
    private TextButton lockButton() {
        TextButton lock = button(TasksStrings.LOCK_AND_BACK, UiSkin.SECONDARY, this::lockAndGoBack);
        Texture padlock = ui.shapes().smoothFileOr(CabinLook.LOCK, () -> ui.shapes().circle(64, CabinLook.BRASS_LIGHT));
        Label text = lock.getLabel();
        lock.clearChildren();
        lock.add(new Image(padlock)).size(LOCK_ICON).padRight(UiConfig.GAP / 2f);
        lock.add(text);
        return lock;
    }

    /** A brass plate with a rivet on each side; returns its text so the form can change it. */
    private Label plate(String title) {
        return plate(new Label(title, new Label.LabelStyle(skin.getFont(UiSkin.HEADING), CabinLook.INK)));
    }

    private Label plate(Label text) {
        Table plate = new Table();
        plate.setBackground(UiSkin.outlined(skin, CabinLook.BRASS, CabinLook.INK, 14, 4));
        plate.pad(0f, UiConfig.GAP * 1.5f, 0f, UiConfig.GAP * 1.5f);
        plate.add(rivet()).size(RIVET).padRight(UiConfig.GAP * 1.5f);
        plate.add(text);
        plate.add(rivet()).size(RIVET).padLeft(UiConfig.GAP * 1.5f);
        return text;
    }

    private Image rivet() {
        Image rivet = new Image(circle);
        rivet.setColor(CabinLook.BRASS_DARK);
        return rivet;
    }

    private Image rule() {
        Image line = new Image(blank);
        line.setColor(CabinLook.RULE);
        return line;
    }

    /** The three tabs on the left, "+ New task" on the right. */
    private Table tabRow() {
        Table row = new Table();
        for (Tab each : Tab.values()) {
            Table box = new Table();
            box.pad(0f, UiConfig.GAP * 1.5f, 0f, UiConfig.GAP);
            Label name = strong(each.name, CabinLook.INK);
            Label count = strong("", Color.WHITE);
            count.setAlignment(Align.center);
            Table badgeBox = new Table();
            badgeBox.add(count);
            box.add(name).expandX().left();
            box.add(badgeBox).size(BADGE);
            box.setTouchable(Touchable.enabled);
            box.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    tab = each;
                    rebuild();
                }
            });
            tabBoxes.put(each, box);
            tabNames.put(each, name);
            tabCounts.put(each, count);
            row.add(box).size(TAB_WIDTH, TAB_HEIGHT).padRight(UiConfig.GAP);
        }
        row.add().expandX();
        row.add(PressButton.rounded(skin, TasksStrings.NEW_TASK_BUTTON, CabinLook.BLUE, CabinLook.BLUE_DARK,
                Color.WHITE, NEW_TASK_WIDTH, BUTTON_HEIGHT, () -> openForm(null)))
                .size(NEW_TASK_WIDTH, BUTTON_HEIGHT);
        return row;
    }

    /** The form for a new or changed task: a small clipboard over a dark layer. */
    private void buildForm() {
        form.setFillParent(true);
        form.setBackground(new TextureRegionDrawable(blank).tint(SCRIM));
        form.setTouchable(Touchable.enabled);   // arkadaki pano tıklanmasın

        formPaper.setBackground(UiSkin.outlined(skin, CabinLook.PAPER, CabinLook.INK, 8, 3));
        formPaper.pad(UiConfig.GAP * 2, UiConfig.GAP * 2.5f, UiConfig.GAP * 2, UiConfig.GAP * 2.5f);

        Table board = new Table();
        board.setBackground(UiSkin.outlined(skin, CabinLook.WOOD, CabinLook.INK, 22, 5));
        board.pad(PLATE_HEIGHT / 2f + UiConfig.GAP, UiConfig.GAP * 2, UiConfig.GAP * 2, UiConfig.GAP * 2);
        board.add(formPaper);

        Table plate = (Table) plate(formTitle).getParent();   // formTitle'ı tabelanın içine koyar
        form.add(plate).height(PLATE_HEIGHT).row();
        // Çerçevenin sağ üst köşesinde sarı "?" butonu; köşeden biraz dışarı taşar.
        Table corner = new Table();
        corner.top().right();
        corner.add(helpButton()).size(HELP, HELP + PressButton.DEPTH).padTop(-HELP / 3f).padRight(-HELP / 3f);
        form.add(new Stack(board, corner)).padTop(-PLATE_HEIGHT / 2f);
        plate.toFront();
        form.setVisible(false);
        stage.addActor(form);
        buildHelp();
    }

    /** A round yellow button with a white "?": opens the reward guide (for now a placeholder). */
    private PressButton helpButton() {
        TextureRegionDrawable round = new TextureRegionDrawable(circle);
        return new PressButton("?", skin.getFont(UiSkin.HEADING), Color.WHITE, round.tint(HELP_BASE),
                round.tint(HELP_FACE), round.tint(PressButton.lighter(HELP_FACE)), HELP, HELP + PressButton.DEPTH,
                this::openHelp);
    }

    /**
     * The reward guide over the form (D-124): a small clipboard with the brass plate "Reward
     * guide", four price-tag cards for the reward levels, a footnote and "Close".
     */
    private void buildHelp() {
        help.setFillParent(true);
        help.setBackground(new TextureRegionDrawable(blank).tint(SCRIM));
        help.setTouchable(Touchable.enabled);

        Table paper = new Table();
        paper.setBackground(UiSkin.outlined(skin, CabinLook.PAPER, CabinLook.INK, 8, 3));
        paper.pad(UiConfig.GAP * 2, UiConfig.GAP * 1.5f, UiConfig.GAP * 1.5f, UiConfig.GAP * 1.5f);
        paper.add(RewardGuide.label(skin, TasksStrings.GUIDE_QUESTION, UiSkin.HEADING, CabinLook.INK, 0.85f))
                .padBottom(UiConfig.GAP * 1.5f).row();
        paper.add(RewardGuide.cards(skin, ui.shapes())).row();
        paper.add(RewardGuide.label(skin, TasksStrings.GUIDE_FOOTNOTE, "default", CabinLook.HINT, HINT_SCALE))
                .padTop(UiConfig.GAP * 1.5f).padBottom(UiConfig.GAP).row();
        paper.add(PressButton.rounded(skin, TasksStrings.CLOSE, CabinLook.BLUE, CabinLook.BLUE_DARK, Color.WHITE,
                FORM_BUTTON, BUTTON_HEIGHT, this::closeHelp)).size(FORM_BUTTON, BUTTON_HEIGHT);

        Table board = new Table();
        board.setBackground(UiSkin.outlined(skin, CabinLook.WOOD, CabinLook.INK, 22, 5));
        board.pad(PLATE_HEIGHT / 2f + UiConfig.GAP, UiConfig.GAP * 2, UiConfig.GAP * 2, UiConfig.GAP * 2);
        board.add(paper);
        Table plate = (Table) plate(TasksStrings.GUIDE_TITLE).getParent();
        help.add(plate).height(PLATE_HEIGHT).row();
        help.add(board).padTop(-PLATE_HEIGHT / 2f);
        plate.toFront();
        help.setVisible(false);
        stage.addActor(help);
    }

    private void openHelp() {
        help.setVisible(true);
        help.toFront();
        stage.setKeyboardFocus(null);
    }

    private void closeHelp() {
        help.setVisible(false);
        stage.setKeyboardFocus(titleField);
    }

    /**
     * Fills the form for what it is opened for: a task (Cancel, Create task / Save changes) or a
     * routine (also "Times a day" with - and +, purple Save routine, and Delete when changing one).
     */
    private void fillForm(boolean editing) {
        formPaper.clearChildren();
        formPaper.add(new Label(TasksStrings.TITLE_FIELD, skin, UiSkin.SOFT)).left().row();
        formPaper.add(titleField).size(FIELD_WIDTH, FIELD_HEIGHT).padBottom(UiConfig.GAP).row();
        formPaper.add(new Label(TasksStrings.REWARD_FIELD, skin, UiSkin.SOFT)).left().row();
        Table rewards = new Table();
        rewards.add(withIcon(Amount.Kind.COIN, coinsField)).left();
        rewards.add().expandX();
        rewards.add(withIcon(Amount.Kind.FOOD, foodField)).right();
        formPaper.add(rewards).width(FIELD_WIDTH).padBottom(UiConfig.GAP).row();
        if (routineForm) {
            formPaper.add(new Label(TasksStrings.TIMES_FIELD, skin, UiSkin.SOFT)).left().row();
            Table times = new Table();
            Label count = strong(String.valueOf(formTimes), CabinLook.INK);
            count.setAlignment(Align.center);
            times.add(stepButton("-", () -> changeTimes(-1, count))).size(STEP, STEP + PressButton.DEPTH);
            times.add(count).width(STEP * 1.2f);
            times.add(stepButton("+", () -> changeTimes(1, count))).size(STEP, STEP + PressButton.DEPTH);
            times.add(RewardGuide.label(skin, TasksStrings.ROUTINE_COMES_BACK, "default", CabinLook.HINT, HINT_SCALE))
                    .padLeft(UiConfig.GAP).expandX().left();
            formPaper.add(times).width(FIELD_WIDTH).padBottom(UiConfig.GAP * 1.5f).row();
        } else {
            formPaper.add().height(UiConfig.GAP).row();
        }
        Table buttons = new Table();
        boolean canDelete = routineForm && editing;
        float width = canDelete ? (FIELD_WIDTH - UiConfig.GAP * 2) / 3f : FORM_BUTTON;
        if (canDelete) {
            buttons.add(PressButton.rounded(skin, TasksStrings.DELETE, CabinLook.ROSE, CabinLook.ROSE_DARK,
                    CabinLook.RED_DARK, width, BUTTON_HEIGHT, () -> guarded(this::deleteRoutine)))
                    .size(width, BUTTON_HEIGHT).padRight(UiConfig.GAP);
        }
        buttons.add(PressButton.rounded(skin, TasksStrings.CANCEL, Color.WHITE, UiTheme.BORDER, UiTheme.PRIMARY_DARK,
                width, BUTTON_HEIGHT, this::closeForm)).size(width, BUTTON_HEIGHT);
        buttons.add().width(canDelete ? UiConfig.GAP : FIELD_WIDTH - FORM_BUTTON * 2);
        String save = routineForm ? TasksStrings.SAVE_ROUTINE
                : editing ? TasksStrings.SAVE_CHANGES : TasksStrings.CREATE_TASK;
        buttons.add(PressButton.rounded(skin, save, routineForm ? CabinLook.PURPLE : CabinLook.BLUE,
                routineForm ? CabinLook.PURPLE_DARK : CabinLook.BLUE_DARK, Color.WHITE, width, BUTTON_HEIGHT,
                () -> guarded(this::submitForm))).size(width, BUTTON_HEIGHT);
        formPaper.add(buttons);
    }

    private PressButton stepButton(String text, Runnable action) {
        return PressButton.rounded(skin, text, CabinLook.PURPLE_LIGHT, CabinLook.PURPLE, CabinLook.PURPLE_DARK,
                STEP, STEP + PressButton.DEPTH, action);
    }

    private void changeTimes(int by, Label count) {
        formTimes = Math.max(1, Math.min(TaskService.MAX_TIMES_PER_DAY, formTimes + by));
        count.setText(String.valueOf(formTimes));
    }

    /** A reward field with its picture (coin or food) in front of it. */
    private Table withIcon(Amount.Kind kind, TextField field) {
        Table box = new Table();
        box.add(new Image(Amount.icon(ui.shapes(), kind))).size(ICON + 8f).padRight(UiConfig.GAP / 2f);
        box.add(field).size(REWARD_FIELD_WIDTH, FIELD_HEIGHT);
        return box;
    }

    private TextField field(String hint, boolean digitsOnly) {
        TextField field = new TextField("", skin);
        field.setMessageText(hint);
        if (digitsOnly) {
            field.setTextFieldFilter(new TextField.TextFieldFilter.DigitsOnlyFilter());
            // One digit more than the highest reward: a too large value can be typed and is then
            // refused with a message, instead of the extra digit being dropped without a word.
            field.setMaxLength(String.valueOf(LIMITS.rewardMax()).length() + 1);
        }
        return field;
    }

    @Override
    protected void onShow() {
        closeForm();
        TaskGroups.startDay(ui, tasks);   // sabah 07:00'den sonra rutinler yeniden gelir
        // Onay bekleyen varsa önce o sekme açılır: ebeveynin yapacağı iş orada.
        tab = tasks.list(TaskStatus.PENDING).isEmpty() ? Tab.OPEN : Tab.TO_CHECK;
        rebuild();
    }

    /** Checks once a second whether a new routine day started (07:00) while the screen is open. */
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

    /** Leaving the parent area in any way locks it (also when the window is closed). */
    @Override
    public void hide() {
        parent.lock();
        closeForm();
    }

    // ------------------------------------------------------------ actions

    /** Opens the form empty (task null) or with a task to change. */
    private void openForm(Task task) {
        routineForm = false;
        editingRoutineId = null;
        editingId = task == null ? null : task.id();
        formTitle.setText(task == null ? TasksStrings.NEW_TASK : TasksStrings.EDIT_TASK);
        titleField.setText(task == null ? "" : task.title());
        coinsField.setText(task == null ? "" : String.valueOf(task.coinReward()));
        foodField.setText(task == null ? "" : String.valueOf(task.foodReward()));
        fillForm(task != null);
        showForm();
    }

    /** Opens the form for a new routine (null) or for changing one (D-127). */
    private void openRoutineForm(Routine routine) {
        routineForm = true;
        editingId = null;
        editingRoutineId = routine == null ? null : routine.id();
        formTimes = routine == null ? 1 : routine.timesPerDay();
        formTitle.setText(routine == null ? TasksStrings.NEW_ROUTINE : TasksStrings.EDIT_ROUTINE);
        titleField.setText(routine == null ? "" : routine.title());
        coinsField.setText(routine == null ? "" : String.valueOf(routine.coinReward()));
        foodField.setText(routine == null ? "" : String.valueOf(routine.foodReward()));
        fillForm(routine != null);
        showForm();
    }

    private void showForm() {
        form.setVisible(true);
        form.toFront();
        stage.setKeyboardFocus(titleField);
        titleField.setCursorPosition(titleField.getText().length());
    }

    private void closeForm() {
        help.setVisible(false);
        editingId = null;
        editingRoutineId = null;
        form.setVisible(false);
        stage.setKeyboardFocus(null);
    }

    private void submitForm() {
        int coins = number(coinsField);
        int food = number(foodField);
        String title = titleField.getText();
        if (routineForm) {
            String routineId = editingRoutineId;
            int times = formTimes;
            boolean saved = act(() -> {
                if (routineId == null) {
                    tasks.createRoutine(title, coins, food, times);
                } else {
                    tasks.updateRoutine(routineId, title, coins, food, times);
                }
                showMessage(TasksStrings.ROUTINE_SAVED, MESSAGE_SECONDS);
            });
            if (saved) {
                closeForm();
                routinesOpen = true;   // yeni rutin hemen görünsün
            }
            rebuild();
            return;
        }
        boolean created = editingId == null;
        boolean done = act(() -> {
            if (created) {
                tasks.create(title, coins, food);
                showMessage(TasksStrings.TASK_CREATED, MESSAGE_SECONDS);
            } else {
                tasks.update(editingId, title, coins, food);
                showMessage(TasksStrings.TASK_SAVED, MESSAGE_SECONDS);
            }
        });
        if (done) {
            closeForm();
            tab = Tab.OPEN;   // yeni ya da değişen görev "Open" sekmesinde görünür
        }
        rebuild();
    }

    private void deleteRoutine() {
        String routineId = editingRoutineId;
        if (routineId == null) {
            return;
        }
        if (act(() -> tasks.deleteRoutine(routineId))) {
            showMessage(TasksStrings.ROUTINE_DELETED, MESSAGE_SECONDS);
            closeForm();
        }
        rebuild();
    }

    private void setActive(Routine routine, boolean active) {
        guarded(() -> {
            act(() -> tasks.setRoutineActive(routine.id(), active));
            rebuild();
        });
    }

    private void delete(Task task) {
        act(() -> tasks.delete(task.id()));
        rebuild();
    }

    private void approve(Task task) {
        act(() -> {
            ApprovalResult result = tasks.approve(task.id());
            showMessage(result == ApprovalResult.APPROVED
                    ? String.format(TasksStrings.APPROVED_MESSAGE, task.coinReward(), task.foodReward())
                    : TasksStrings.ALREADY_APPROVED, MESSAGE_SECONDS);
        });
        rebuild();
    }

    private void reject(Task task) {
        act(() -> tasks.reject(task.id()));
        rebuild();
    }

    private void lockAndGoBack() {
        parent.lock();
        ui.nav().showMain();
    }

    /**
     * Runs a domain call and turns its expected failures into a short message.
     *
     * @return true if the call succeeded
     */
    private boolean act(Runnable call) {
        try {
            call.run();
            return true;
        } catch (ParentAccessException e) {
            showMessage(TasksStrings.LOCKED, MESSAGE_SECONDS);
        } catch (IllegalArgumentException e) {
            showMessage(String.format(TasksStrings.INVALID_TASK, LIMITS.titleMaxLength(), LIMITS.rewardMax()),
                    MESSAGE_SECONDS);
        } catch (IllegalStateException e) {
            showMessage(TasksStrings.NOT_POSSIBLE, MESSAGE_SECONDS);
        }
        return false;
    }

    // ------------------------------------------------------------ display

    private void rebuild() {
        fillRoutines();
        refreshTabs();
        hint.setText(tab.hint);
        list.clearChildren();
        List<Task> shown = shown(tab);
        if (shown.isEmpty()) {
            list.add(new Label(tab.empty, skin, UiSkin.SOFT)).padTop(UiConfig.GAP * 3);
            return;
        }
        // Aynı rutinin görevleri tek satır: "Brush teeth ×2", her Approve birini onaylar.
        for (TaskGroups.Group group : TaskGroups.of(shown)) {
            addRow(group);
            list.add(rule()).growX().height(2f).row();
        }
    }

    /** The tasks of a tab. "Open" leaves out the routines' tasks: they are managed in the routine box. */
    private List<Task> shown(Tab each) {
        List<Task> all = tasks.list(each.status);
        return each == Tab.OPEN ? all.stream().filter(task -> !task.fromRoutine()).toList() : all;
    }

    /** The folding purple "Every day (n)" box with "+ Routine" and, when open, every routine. */
    private void fillRoutines() {
        List<Routine> routines = tasks.routines();
        routineBox.clearChildren();
        routineBox.setBackground(UiSkin.outlined(skin, CabinLook.PURPLE_LIGHT, CabinLook.PURPLE, 14, 3));
        routineBox.pad(UiConfig.GAP * 0.5f, UiConfig.GAP, UiConfig.GAP * 0.5f, UiConfig.GAP * 0.5f);

        Table header = new Table();
        Image arrow = new Image(routinesOpen ? arrowOpen : arrowClosed);
        if (routinesOpen) {
            // Yukarı bakan üçgen ters çevrilir: açıkken aşağı bakar.
            arrow.setOrigin(ARROW / 2f, ARROW / 2f);
            arrow.setRotation(180f);
        }
        header.add(arrow).size(ARROW).padRight(UiConfig.GAP / 2f);
        header.add(strong(String.format(TasksStrings.ROUTINES_HEADER, routines.size()), CabinLook.PURPLE_DARK));
        header.add().expandX();
        header.setTouchable(Touchable.enabled);
        header.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                routinesOpen = !routinesOpen;   // kutu açılır / kapanır
                rebuild();
            }
        });
        Table top = new Table();
        top.add(header).expandX().fillX().height(BUTTON_HEIGHT);
        top.add(PressButton.rounded(skin, TasksStrings.NEW_ROUTINE_BUTTON, CabinLook.PURPLE, CabinLook.PURPLE_DARK,
                Color.WHITE, NEW_ROUTINE_WIDTH, BUTTON_HEIGHT - PressButton.DEPTH, () -> openRoutineForm(null)))
                .size(NEW_ROUTINE_WIDTH, BUTTON_HEIGHT - PressButton.DEPTH);
        routineBox.add(top).growX().row();
        if (!routinesOpen) {
            return;
        }
        if (routines.isEmpty()) {
            routineBox.add(new Label(TasksStrings.NO_ROUTINES, skin, UiSkin.SOFT)).padTop(UiConfig.GAP / 2f)
                    .padBottom(UiConfig.GAP / 2f).row();
            return;
        }
        Table grid = new Table();
        grid.top().left();
        for (int i = 0; i < routines.size(); i++) {
            grid.add(routineRow(routines.get(i))).size(ROUTINE_ROW_WIDTH, ROUTINE_ROW_HEIGHT)
                    .pad(UiConfig.GAP / 4f, 0f, UiConfig.GAP / 4f, i % 2 == 0 ? UiConfig.GAP / 2f : 0f);
            if (i % 2 == 1) {
                grid.row();
            }
        }
        // En çok iki sıra görünür; fazlası kutunun içinde kaydırılır.
        int lines = (routines.size() + 1) / 2;
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(true);
        float rowStep = ROUTINE_ROW_HEIGHT + UiConfig.GAP / 2f;
        routineBox.add(scroll).growX().height(Math.min(lines, 2) * rowStep).padTop(UiConfig.GAP / 4f).row();
    }

    /** One routine: times a day, title, coins and the on/off switch; tapping the row changes it. */
    private Table routineRow(Routine routine) {
        Table row = new Table();
        row.setBackground(UiSkin.outlined(skin, UiTheme.SURFACE, UiTheme.BORDER, 12, 2));
        row.pad(0f, UiConfig.GAP * 0.6f, 0f, UiConfig.GAP * 0.6f);
        Table badge = new Table();
        badge.setBackground(new TextureRegionDrawable(circle).tint(CabinLook.PURPLE));
        badge.add(RewardGuide.label(skin, routine.timesPerDay() + "×", "strong", Color.WHITE, 0.75f));
        row.add(badge).size(ROUTINE_BADGE).padRight(UiConfig.GAP * 0.6f);
        Table text = new Table();
        Label title = strong(routine.title(), CabinLook.INK);
        title.setEllipsis(true);
        text.add(title).width(ROUTINE_TITLE_WIDTH).left().row();
        String often = routine.timesPerDay() == 1 ? TasksStrings.ROUTINE_ONCE
                : String.format(TasksStrings.ROUTINE_TIMES, routine.timesPerDay());
        text.add(RewardGuide.label(skin, often, "default", CabinLook.PURPLE_DARK, 0.7f)).left();
        row.add(text).expandX().left();
        Image coinImage = new Image(coin);
        row.add(coinImage).size(ICON).padRight(UiConfig.GAP / 4f);
        row.add(strong(String.valueOf(routine.coinReward()), CabinLook.INK)).padRight(UiConfig.GAP * 0.6f);
        row.add(new RoutineSwitch(skin, circle, routine.active(), active -> setActive(routine, active)))
                .size(RoutineSwitch.WIDTH, RoutineSwitch.HEIGHT);
        if (!routine.active()) {
            row.getColor().a = PAUSED_ALPHA;   // duraklatılmış rutin soluk görünür
        }
        row.setTouchable(Touchable.enabled);
        row.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (event.getTarget() instanceof RoutineSwitch) {
                    return;   // aç/kapa düğmesine basıldı, düzenleme açılmasın
                }
                openRoutineForm(routine);
            }
        });
        return row;
    }

    /** The chosen tab is light navy with white text; the others are cream. Badges show the counts. */
    private void refreshTabs() {
        for (Tab each : Tab.values()) {
            boolean chosen = each == tab;
            int count = shown(each).size();
            tabBoxes.get(each).setBackground(UiSkin.outlined(skin, chosen ? CabinLook.TAB : CabinLook.CREAM,
                    CabinLook.INK, 12, 3));
            tabNames.get(each).setColor(chosen ? Color.WHITE : CabinLook.INK);
            tabCounts.get(each).setText(String.valueOf(count));
            // Kontrol bekleyen görev varsa rozet kırmızı: ebeveynin dikkatini çeker.
            Color badge = each == Tab.TO_CHECK && count > 0 ? CabinLook.RED : CabinLook.CREAM_DARK;
            ((Table) tabCounts.get(each).getParent()).setBackground(new TextureRegionDrawable(circle).tint(badge));
        }
    }

    private void addRow(TaskGroups.Group group) {
        Task task = group.first();
        Table row = new Table();
        Image stripe = new Image(blank);
        stripe.setColor(task.status() == TaskStatus.APPROVED ? CabinLook.GREEN : CabinLook.BRASS);
        row.add(stripe).size(STRIPE, ROW_HEIGHT - UiConfig.GAP);

        Label title = strong(task.title(), CabinLook.INK);
        title.setEllipsis(true);
        title.setAlignment(Align.left);
        String times = TaskGroups.countText(group.count());
        Table both = new Table();
        if (times.isEmpty()) {
            both.add(title).width(TITLE_WIDTH).left();
        } else {
            // "Brush teeth ×2": rutinin birden fazla görevi tek satırda.
            both.add(title).maxWidth(TITLE_WIDTH - TIMES_WIDTH).left();
            both.add(strong(times, CabinLook.PURPLE_DARK)).width(TIMES_WIDTH).padLeft(UiConfig.GAP / 2f).left();
            both.add().expandX();
        }
        String earlier = task.status() == TaskStatus.APPROVED ? "" : TaskGroups.earlierDayText(task, tasks.routineDay());
        if (!earlier.isEmpty()) {
            // Önceki günden kalan, onay bekleyen görev: soluk gri "(yesterday)" (D-128).
            both.row();
            both.add(RewardGuide.label(skin, earlier, "default", OLD_TEXT, HINT_SCALE)).colspan(3).left();
        }
        row.add(both).width(TITLE_WIDTH).padLeft(UiConfig.GAP * 1.5f);
        row.add(rewardChip(task)).width(CHIP_WIDTH).left();
        row.add().expandX();
        switch (task.status()) {
            case PENDING -> {
                row.add(rowButton(TasksStrings.APPROVE, CabinLook.GREEN, CabinLook.GREEN_DARK, Color.WHITE,
                        WIDE_BUTTON, () -> approve(task))).padRight(UiConfig.GAP);
                row.add(rowButton(TasksStrings.REJECT, CabinLook.RED, CabinLook.RED_DARK, Color.WHITE,
                        NARROW_BUTTON, () -> reject(task)));
            }
            case ACTIVE -> {
                row.add(rowButton(TasksStrings.EDIT, Color.WHITE, UiTheme.BORDER, UiTheme.PRIMARY_DARK,
                        WIDE_BUTTON, () -> openForm(task))).padRight(UiConfig.GAP);
                row.add(rowButton(TasksStrings.DELETE, CabinLook.ROSE, CabinLook.ROSE_DARK, CabinLook.RED_DARK,
                        NARROW_BUTTON, () -> delete(task)));
            }
            case APPROVED -> {
                Table chip = new Table();
                chip.setBackground(UiSkin.rounded(skin, UiTheme.SUCCESS));
                Label done = new Label(TasksStrings.STATUS_APPROVED, skin, UiSkin.LIGHT);
                chip.add(done);
                row.add(chip).size(WIDE_BUTTON + NARROW_BUTTON + UiConfig.GAP, BUTTON_HEIGHT - PressButton.DEPTH);
            }
        }
        list.add(row).growX().height(ROW_HEIGHT).padRight(UiConfig.GAP).row();
    }

    private PressButton rowButton(String text, Color face, Color base, Color label, float width, Runnable action) {
        return PressButton.rounded(skin, text, face, base, label, width, BUTTON_HEIGHT, () -> guarded(action));
    }

    private Table rewardChip(Task task) {
        Table chip = new Table();
        chip.setBackground(UiSkin.rounded(skin, UiTheme.REWARD));
        chip.pad(UiConfig.GAP / 4f, UiConfig.GAP, UiConfig.GAP / 4f, UiConfig.GAP);
        chip.add(Amount.coinsAndFood(skin, ui.shapes(), task.coinReward(), task.foodReward(), ICON));
        return chip;
    }

    /** Empty means 0. The digits-only filter and the length limit keep the text a small number (at most 4 digits). */
    private static int number(TextField field) {
        String text = field.getText().trim();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    /** A label in the strong (button) font. */
    private Label strong(String text, Color color) {
        return new Label(text, new Label.LabelStyle(skin.getFont("strong"), color));
    }
}
