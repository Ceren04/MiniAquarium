package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.miniakvaryum.game.core.CoreStrings;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Base class of every screen. It owns a Scene2D {@link Stage} with the shared 1280 x 720
 * viewport, routes input to it, draws it every frame and offers three helpers that all screens
 * need: {@link #button}, {@link #showMessage} and {@link #guarded}.
 *
 * <p>To write a screen: extend this class, keep the {@code UiContext} in a field, build the
 * widgets in the constructor (add them to
 * {@link #stage} or to {@link #newRootTable()}), and refresh changing content in
 * {@link #onShow()} or {@link #update(float)}.
 *
 * <p>The game rules are advanced by {@code MiniAkvaryumGame} before the screen is drawn, on
 * every screen. A screen only reads domain state and calls domain services.
 */
public abstract class BaseScreen extends ScreenAdapter {

    private static final Logger LOG = Logger.getLogger(BaseScreen.class.getName());

    protected final Skin skin;
    protected final Stage stage;

    private final Label message;
    private final Color backdropTint = new Color(Color.WHITE);
    private Texture backdrop;
    private SpriteBatch backdropBatch;
    private float messageSecondsLeft;

    /**
     * @param skin look of the widgets, normally {@code ui.skin()}
     */
    protected BaseScreen(Skin skin) {
        this(skin, true);
    }

    /**
     * @param fillWindow true (the default): the view grows to the shape of the window (at least
     *                   1280 x 720), so the screen fills it; such a screen lays out by
     *                   {@code stage.getWidth()} (tables that fill their parent do that by
     *                   themselves) and reacts in {@link #onResize}. false: a fixed 1280 x 720
     *                   view with dark strips when the window has another shape.
     */
    protected BaseScreen(Skin skin, boolean fillWindow) {
        this.skin = Objects.requireNonNull(skin, "skin");
        this.stage = new Stage(fillWindow
                ? new ExtendViewport(UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT)
                : new FitViewport(UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT));

        message = new Label("", skin, UiSkin.MESSAGE);
        message.setAlignment(Align.center);
        message.setTouchable(Touchable.disabled);
        message.setVisible(false);
    }

    // ------------------------------------------------------------ for subclasses

    /** Called every time this screen becomes visible. Refresh lists and texts here. */
    protected void onShow() {
    }

    /**
     * Called after the size of the view changed (and before the screen is first shown), with the
     * width and height of the stage. Only screens that fill the window need it.
     */
    protected void onResize(float width, float height) {
    }

    /** Called every frame before drawing. Update texts that change continuously here. */
    protected void update(float delta) {
    }

    /**
     * Sets a picture behind everything that always fills the whole window, also the strips
     * that the 16:9 view leaves free when the window has another shape. The picture keeps its
     * proportions and is cut at the edges. {@code null} removes it.
     *
     * @param tint multiplied with the picture, for example gray to make it darker
     */
    protected void setBackdrop(Texture picture, Color tint) {
        backdrop = picture;
        backdropTint.set(tint);
    }

    /** Color behind the widgets: the light blue of the design tokens on every screen. */
    protected Color background() {
        return UiTheme.BACKGROUND;
    }

    /** Creates a table that fills the screen and adds it to the stage: the usual layout root. */
    protected Table newRootTable() {
        Table root = new Table();
        root.setFillParent(true);
        root.pad(UiConfig.GAP * 2);
        stage.addActor(root);
        return root;
    }

    /**
     * Creates a primary button that is big enough to touch and runs {@code action} when clicked.
     * The action is {@link #guarded}. Use {@link UiSkin#SECONDARY} for Back / Cancel and
     * {@link UiSkin#REWARD} for buttons that hand out a reward.
     */
    protected TextButton button(String text, Runnable action) {
        return button(text, "default", action);
    }

    /** Like {@link #button(String, Runnable)} with another style of the skin. */
    protected TextButton button(String text, String styleName, Runnable action) {
        TextButton button = new TextButton(text, skin, styleName);
        button.pad(0, UiTheme.BUTTON_PAD, 0, UiTheme.BUTTON_PAD);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                guarded(action);
            }
        });
        return button;
    }

    /**
     * Shows a short text at the bottom of the screen for the given number of seconds: a rounded
     * toast that fades in, never in the way of a tap.
     */
    public void showMessage(String text, float seconds) {
        message.setText(text);
        message.setVisible(true);
        // Bring to front; a box just big enough for the text, centered near the bottom edge.
        stage.addActor(message);
        message.pack();
        float height = Math.max(UiConfig.MIN_TOUCH_SIZE, message.getPrefHeight());
        message.setBounds((stage.getWidth() - message.getWidth()) / 2, UiConfig.GAP * 2, message.getWidth(), height);
        message.clearActions();
        if (UiMotion.reduced()) {
            message.getColor().a = 1f;
        } else {
            message.getColor().a = 0f;
            message.addAction(Actions.fadeIn(UiTheme.GENTLE));
        }
        messageSecondsLeft = seconds;
    }

    /**
     * Runs an action that calls domain code. If that code is still a skeleton
     * ({@link UnsupportedOperationException} with a "TODO" text), the player sees a short message
     * instead of a crash. This is what keeps the game usable while features are being written.
     */
    protected void guarded(Runnable action) {
        try {
            action.run();
        } catch (UnsupportedOperationException e) {
            LOG.log(Level.INFO, "Skeleton code was called: {0}", e.getMessage());
            String detail = String.valueOf(e.getMessage()).replace("TODO: ", "").replace(" is not implemented yet", "");
            showMessage(CoreStrings.NOT_IMPLEMENTED + ": " + detail, 3f);
        }
    }

    // ------------------------------------------------------------ libGDX life cycle

    @Override
    public final void show() {
        Gdx.input.setInputProcessor(stage);
        if (Gdx.graphics != null) {
            resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
        onShow();
    }

    @Override
    public final void render(float delta) {
        update(delta);
        if (messageSecondsLeft > 0) {
            messageSecondsLeft -= delta;
            if (messageSecondsLeft <= 0) {
                message.setVisible(false);
            }
        }
        ScreenUtils.clear(background());
        drawBackdrop();
        stage.getViewport().apply();
        stage.act(delta);
        stage.draw();
    }

    private void drawBackdrop() {
        if (backdrop == null) {
            return;
        }
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();
        if (backdropBatch == null) {
            backdropBatch = new SpriteBatch();
        }
        Gdx.gl.glViewport(0, 0, width, height);
        backdropBatch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        float scale = Math.max((float) width / backdrop.getWidth(), (float) height / backdrop.getHeight());
        float w = backdrop.getWidth() * scale;
        float h = backdrop.getHeight() * scale;
        backdropBatch.begin();
        backdropBatch.setColor(backdropTint);
        backdropBatch.draw(backdrop, (width - w) / 2f, (height - h) / 2f, w, h);
        backdropBatch.end();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return; // minimized
        }
        stage.getViewport().update(width, height, true);
        for (Actor actor : stage.getRoot().getChildren()) {
            if (actor instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout layout) {
                layout.invalidateHierarchy();
            }
        }
        onResize(stage.getWidth(), stage.getHeight());
    }

    @Override
    public void dispose() {
        stage.dispose();
        if (backdropBatch != null) {
            backdropBatch.dispose();
        }
    }
}
