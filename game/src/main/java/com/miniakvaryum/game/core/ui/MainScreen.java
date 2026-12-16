package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.core.session.GameSession;
import com.miniakvaryum.domain.core.time.CreditedGap;
import com.miniakvaryum.game.core.CoreStrings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The main screen. It is deliberately empty: it only provides the frame described in
 * {@link MainLayout}, and features fill it. No feature needs to edit this class.
 */
public final class MainScreen extends BaseScreen implements MainLayout {

    private static final float BAR_HEIGHT = 80f;
    /** Touch screens report at most this many fingers at once (libGDX pointer indices). */
    private static final int MAX_FINGERS = 20;
    /** Space between the floating top bar and the window edge. */
    private static final float BAR_MARGIN = 10f;
    /** The menu is at least this wide, so short entries are still easy to hit. */
    private static final float MENU_MIN_WIDTH = 240f;
    private static final float MENU_ICON_WIDTH = 26f;
    private static final float MENU_ICON_LINE = 4f;

    private record Layer(int z, Actor actor) {
    }

    private record Status(Label label, Supplier<String> text) {
    }

    private final Group world = new Group();
    private final List<Layer> layers = new ArrayList<>();
    private final Table statusCells = new Table();
    private final Table buttonCells = new Table();
    private final List<Status> statuses = new ArrayList<>();
    private final List<WorldTapHandler> tapHandlers = new ArrayList<>();
    private final List<WorldDragHandler> dragHandlers = new ArrayList<>();
    private final float[] lastFingerX = new float[MAX_FINGERS];
    private final float[] lastFingerY = new float[MAX_FINGERS];
    private final List<Supplier<String>> debugLines = new ArrayList<>();
    private final FishHeads fishHeads = new FishHeads();
    private final Label debug;
    private final Actor tapArea = new Actor();
    private final Table bar = new Table();
    /** The other buttons (D-140): a list under the "Menu" button, open only after a tap on it. */
    private final Table menu = new Table();
    private final List<Button> menuEntries = new ArrayList<>();
    private final List<Image> menuIconLines = new ArrayList<>();
    private final Cell<Actor> menuCell;
    /** Created with the first entry, so a game without such buttons has no empty menu. */
    private TextButton menuButton;
    /** True from a tap that only closed the menu until the finger is lifted: it moves nothing. */
    private boolean tapClosedMenu;

    /**
     * @param session used for the built-in lines of the debug overlay
     * @param skin    look of the widgets
     */
    public MainScreen(GameSession session, Skin skin) {
        super(skin);

        // 1. Back: the world. Not touchable itself; taps are caught by the layer above.
        world.setTouchable(Touchable.disabled);
        stage.addActor(world);

        // 2. Middle: an invisible actor over the whole screen that receives taps into the water.
        tapArea.setBounds(0, 0, UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
        tapArea.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                rememberFinger(pointer, x, y);
                if (menu.isVisible()) {
                    // A tap next to the open menu only closes it, like on a phone.
                    closeMenu();
                    tapClosedMenu = true;
                    return true;
                }
                guarded(() -> dispatchTap(x, y));
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                tapClosedMenu = false;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (pointer < 0 || pointer >= MAX_FINGERS || tapClosedMenu) {
                    return;
                }
                float fromX = lastFingerX[pointer];
                float fromY = lastFingerY[pointer];
                rememberFinger(pointer, x, y);
                guarded(() -> dispatchDrag(fromX, fromY, x, y));
            }
        });
        stage.addActor(tapArea);

        // 3. Front: the top bar floats over the water: a glass panel with the status on the left,
        // the toggles (Feed) and the "Menu" button on the right; every other button is in the menu
        // (D-140). Empty parts of the bar let taps fall through to the aquarium.
        statusCells.setBackground(UiSkin.rounded(skin, UiTheme.GLASS, UiTheme.RADIUS_CARD));
        statusCells.pad(0, UiConfig.GAP * 1.5f, 0, UiConfig.GAP * 0.5f);
        bar.pad(BAR_MARGIN, BAR_MARGIN, BAR_MARGIN, BAR_MARGIN);
        bar.add(statusCells).left().height(UiConfig.MIN_TOUCH_SIZE);
        bar.add().expandX();
        bar.add(buttonCells).right();
        menuCell = bar.add((Actor) null).right();
        layoutBar(UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
        stage.addActor(bar);

        menu.setBackground(UiSkin.rounded(skin, UiTheme.GLASS, UiTheme.RADIUS_CARD));
        menu.pad(UiConfig.GAP);
        menu.setVisible(false);
        stage.addActor(menu);

        debug = new Label("", skin);
        debug.setAlignment(Align.topLeft);
        debug.setTouchable(Touchable.disabled);
        debug.setBounds(UiConfig.GAP * 2, 0, UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT - BAR_HEIGHT - UiConfig.GAP);
        debug.setVisible(false);
        stage.addActor(debug);

        // F3 toggles the debug overlay. Key events go to the stage root when nothing has focus.
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.F3) {
                    debug.setVisible(!debug.isVisible());
                    return true;
                }
                return false;
            }
        });

        addDebugLine(() -> "FPS: " + Gdx.graphics.getFramesPerSecond());
        addDebugLine(() -> "Game time: " + session.time().nowMillis() + " ms");
        addDebugLine(() -> {
            CreditedGap gap = session.creditedGap();
            return "Credited gap: " + gap.millis() + " ms, source " + gap.source() + ", capped " + gap.capped();
        });
    }

    private void rememberFinger(int pointer, float x, float y) {
        if (pointer >= 0 && pointer < MAX_FINGERS) {
            lastFingerX[pointer] = x;
            lastFingerY[pointer] = y;
        }
    }

    /**
     * The world (aquarium, fish, dirt, night, dev bar) is made for 1280 x 720 and is stretched to
     * the window, so the aquarium always fills it; the top bar keeps its normal size and is as wide
     * as the window. Handlers get world coordinates.
     */
    @Override
    protected void onResize(float width, float height) {
        world.setScale(width / UiConfig.VIEW_WIDTH, height / UiConfig.VIEW_HEIGHT);
        tapArea.setBounds(0, 0, width, height);
        layoutBar(width, height);
        layoutMenu();
        debug.setBounds(UiConfig.GAP * 2, 0, width, height - BAR_HEIGHT - UiConfig.GAP);
    }

    private void layoutBar(float width, float height) {
        bar.setBounds(0, height - BAR_HEIGHT - BAR_MARGIN, width, BAR_HEIGHT + BAR_MARGIN);
    }

    /** The menu hangs under the right end of the top bar. */
    private void layoutMenu() {
        menu.pack();
        float width = Math.max(MENU_MIN_WIDTH, menu.getPrefWidth());
        float height = menu.getPrefHeight();
        menu.setBounds(stage.getWidth() - BAR_MARGIN - width,
                stage.getHeight() - BAR_HEIGHT - BAR_MARGIN * 2 - height, width, height);
    }

    private void toggleMenu() {
        if (menu.isVisible()) {
            closeMenu();
        } else {
            layoutMenu();
            menu.setVisible(true);
            menu.toFront();
        }
    }

    private void closeMenu() {
        menu.setVisible(false);
    }

    /** Puts a button into the menu; the menu closes when it is used. */
    private void addToMenu(Button entry) {
        if (menuButton == null) {
            createMenuButton();
        }
        entry.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                closeMenu();
            }
        });
        menuEntries.add(entry);
        menu.add(entry).growX().minHeight(UiConfig.MIN_TOUCH_SIZE)
                .padTop(menuEntries.size() == 1 ? 0 : UiConfig.GAP * 0.5f).row();
        layoutMenu();
    }

    /** "Menu" with three lines in front of it, the sign people know from phones. */
    private void createMenuButton() {
        menuButton = button(CoreStrings.MENU, this::toggleMenu);
        Table icon = new Table();
        for (int i = 0; i < 3; i++) {
            Image line = new Image(skin.newDrawable(UiSkin.WHITE, Color.WHITE));
            menuIconLines.add(line);
            icon.add(line).size(MENU_ICON_WIDTH, MENU_ICON_LINE).padTop(i == 0 ? 0 : MENU_ICON_LINE * 1.25f).row();
        }
        Label text = menuButton.getLabel();
        menuButton.clearChildren();
        menuButton.add(icon).padRight(UiConfig.GAP * 0.75f);
        menuButton.add(text);
        menuButton.pad(0, UiConfig.GAP * 1.5f, 0, UiConfig.GAP * 1.5f);
        paintMenuIcon();
        menuCell.setActor(menuButton);
        menuCell.minSize(UiConfig.MIN_TOUCH_SIZE).padLeft(UiConfig.GAP * 0.75f);
    }

    private void paintMenuIcon() {
        Color color = menuButton.getLabel().getStyle().fontColor;
        for (Image line : menuIconLines) {
            line.setColor(color == null ? Color.WHITE : color);
        }
    }

    /**
     * A button in the closed menu that asks for attention (the reward style, for example the
     * trophies when a reward is waiting) lights up the "Menu" button, so the child still sees it.
     */
    private void showMenuAttention() {
        if (menuButton == null) {
            return;
        }
        TextButton.TextButtonStyle reward = skin.get(UiSkin.REWARD, TextButton.TextButtonStyle.class);
        boolean waiting = false;
        for (Button entry : menuEntries) {
            waiting |= entry.getStyle() == reward;
        }
        TextButton.TextButtonStyle wanted = waiting ? reward : skin.get(TextButton.TextButtonStyle.class);
        if (menuButton.getStyle() != wanted) {
            menuButton.setStyle(wanted);
            paintMenuIcon();
        }
    }

    private Vector2 toWorld(float x, float y) {
        return world.stageToLocalCoordinates(new Vector2(x, y));
    }

    private void dispatchDrag(float stageFromX, float stageFromY, float stageToX, float stageToY) {
        Vector2 from = toWorld(stageFromX, stageFromY);
        Vector2 to = toWorld(stageToX, stageToY);
        float fromX = from.x;
        float fromY = from.y;
        float toX = to.x;
        float toY = to.y;
        for (WorldDragHandler handler : dragHandlers) {
            if (handler.onDrag(fromX, fromY, toX, toY)) {
                return;
            }
        }
    }

    private void dispatchTap(float stageX, float stageY) {
        Vector2 at = toWorld(stageX, stageY);
        for (WorldTapHandler handler : tapHandlers) {
            if (handler.onTap(at.x, at.y)) {
                return;
            }
        }
    }

    /** Coming back from another screen, the menu is closed. */
    @Override
    protected void onShow() {
        closeMenu();
    }

    @Override
    protected void update(float delta) {
        showMenuAttention();
        for (Status status : statuses) {
            status.label().setText(status.text().get());
        }
        if (debug.isVisible()) {
            StringBuilder text = new StringBuilder();
            for (Supplier<String> line : debugLines) {
                text.append(line.get()).append('\n');
            }
            debug.setText(text);
        }
    }

    /** Only seen for a moment before the aquarium is drawn over the whole window. */
    @Override
    protected Color background() {
        return UiTheme.PRIMARY_DARK;
    }

    // ------------------------------------------------------------ MainLayout

    @Override
    public void addWorldLayer(int z, Actor actor) {
        // Keep the children of the world group sorted by z; equal z keeps registration order.
        int index = 0;
        while (index < layers.size() && layers.get(index).z() <= z) {
            index++;
        }
        layers.add(index, new Layer(z, actor));
        world.addActorAt(index, actor);
    }

    @Override
    public void addStatus(Supplier<String> text) {
        Label label = new Label(text.get(), skin);
        statuses.add(new Status(label, text));
        statusCells.add(label).padRight(UiConfig.GAP * 1.5f);
    }

    @Override
    public void addStatusWidget(Actor widget) {
        statusCells.add(widget).padRight(UiConfig.GAP * 1.5f);
    }

    @Override
    public TextButton addButton(String label, Runnable onClick) {
        TextButton button = button(label, onClick);
        button.pad(0, UiConfig.GAP * 1.5f, 0, UiConfig.GAP * 1.5f);
        addToMenu(button);
        return button;
    }

    @Override
    public Button addPictureButton(Texture picture, float height, Runnable onClick) {
        // A white (secondary) button, so a colorful picture reads well on it.
        Button button = new Button(skin.get(UiSkin.SECONDARY, Button.ButtonStyle.class));
        Image image = new Image(picture);
        image.setScaling(Scaling.fit);
        float width = height * picture.getWidth() / picture.getHeight();
        button.add(image).size(width, height).pad(UiConfig.GAP / 3f, UiConfig.GAP, UiConfig.GAP / 3f, UiConfig.GAP);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                guarded(onClick);
            }
        });
        addToMenu(button);
        return button;
    }

    @Override
    public TextButton addToggle(String label, Consumer<Boolean> onToggle) {
        TextButton[] holder = new TextButton[1];
        holder[0] = button(label, UiSkin.TOGGLE, () -> {
            closeMenu();
            onToggle.accept(holder[0].isChecked());
        });
        holder[0].pad(0, UiConfig.GAP * 1.5f, 0, UiConfig.GAP * 1.5f);
        buttonCells.add(holder[0]).minSize(UiConfig.MIN_TOUCH_SIZE).padLeft(UiConfig.GAP * 0.75f);
        return holder[0];
    }

    @Override
    public void addWorldTapHandler(WorldTapHandler handler) {
        tapHandlers.add(handler);
    }

    @Override
    public void addWorldDragHandler(WorldDragHandler handler) {
        dragHandlers.add(handler);
    }

    @Override
    public FishHeads fishHeads() {
        return fishHeads;
    }

    @Override
    public void addDebugLine(Supplier<String> line) {
        debugLines.add(line);
    }
}
