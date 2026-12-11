package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.FinishResult;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.GameRun;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.Sounds;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * Base of every game screen. It gives each game the same frame: the top bar (game name,
 * progress "4 / 8", mistakes, the time in the middle-school games, "Quit"), the quit question,
 * the "How to play" hand on the first game, and the result card at the end.
 *
 * <p>A game builds its round in {@link #newGame(GameRun)} into {@link #play} (the area below the
 * top bar, 1280 x {@link #PLAY_HEIGHT}) and calls {@link #right()}, {@link #mistake()},
 * {@link #progress(int, int)} and finally {@link #finish()}.
 */
abstract class PlayScreen extends BaseScreen {

    static final float BAR_HEIGHT = 80f;
    static final float PLAY_HEIGHT = UiConfig.VIEW_HEIGHT - BAR_HEIGHT;

    protected final GamesFlow flow;
    protected final GamesPictures pictures;
    protected final Sounds sounds;
    protected final GameId game;
    /** The area of the game, below the top bar. */
    protected final Group play = new Group();

    private final Group overlay = new Group();
    private final Scene scene;
    private final Table bar;
    private final Label progress;
    private final Label mistakesLabel;
    private final Label timeLabel;
    private GameRun run;
    private int mistakes;
    private float elapsed;
    private boolean running;
    private boolean paused;
    private HowToPlayHand hand;

    /**
     * @param backdrop the background picture of the game
     * @param scene    what moves in front of it
     */
    PlayScreen(GamesFlow flow, GamesPictures pictures, Sounds sounds, GameId game, Texture backdrop, Scene scene) {
        super(flow.ui().skin(), true);
        this.scene = scene;
        this.flow = flow;
        this.pictures = pictures;
        this.sounds = sounds;
        this.game = game;

        setBackdrop(backdrop, Color.WHITE);
        stage.addActor(scene);
        play.setBounds(0, 0, UiConfig.VIEW_WIDTH, PLAY_HEIGHT);
        stage.addActor(play);

        bar = new Table();
        bar.setBackground(GamesLook.fill(skin, GamesLook.TOP_BAR));
        bar.setBounds(0, PLAY_HEIGHT, UiConfig.VIEW_WIDTH, BAR_HEIGHT);
        bar.pad(0, UiConfig.GAP * 2, 0, UiConfig.GAP);
        Label name = GamesLook.label(skin, GamesStrings.game(game), GamesLook.TEXT, Color.WHITE);
        name.setAlignment(Align.left);
        progress = GamesLook.label(skin, "", 30f, Color.WHITE);
        mistakesLabel = GamesLook.label(skin, "", GamesLook.TEXT, Color.WHITE);
        timeLabel = GamesLook.label(skin, "", GamesLook.TEXT, Color.WHITE);
        bar.add(name).width(330).left();
        bar.add(progress).expandX();
        bar.add(mistakesLabel).width(200);
        bar.add(timeLabel).width(130);
        bar.add(button(GamesStrings.QUIT, UiSkin.SECONDARY, this::askQuit)).size(130, UiConfig.MIN_TOUCH_SIZE);
        stage.addActor(bar);

        overlay.setBounds(0, 0, UiConfig.VIEW_WIDTH, UiConfig.VIEW_HEIGHT);
        // Empty parts of the overlay and of the play area let touches through.
        overlay.setTouchable(Touchable.childrenOnly);
        play.setTouchable(Touchable.childrenOnly);
        stage.addActor(overlay);
    }

    // ------------------------------------------------------------ for the games

    /** Builds a new round into {@link #play}; the old content is already removed. */
    protected abstract void newGame(GameRun run);

    /**
     * Shows the "How to play" hand on the first game, with {@link #showHand}. Called after
     * {@link #newGame}. The default shows nothing.
     */
    protected void howToPlay() {
    }

    @Override
    protected Color background() {
        return GamesLook.PLAY_BACKGROUND;
    }

    /** True while the animals of the scene sleep (21:00 to 07:00); game animals stand still too. */
    protected boolean sleeping() {
        return scene.sleeping();
    }

    /** The running game. */
    protected GameRun run() {
        return run;
    }

    /** A right move: a happy sound. */
    protected void right() {
        sounds.play("ui/correct");
    }

    /** A wrong move counts as a mistake (it only changes the stars). */
    protected void mistake() {
        mistakes++;
        sounds.play("ui/wrong");
        mistakesLabel.setText(String.format(GamesStrings.MISTAKES, mistakes));
    }

    /** Seconds since the round began (it stops while the quit question is open). */
    protected float elapsedSeconds() {
        return elapsed;
    }

    protected int mistakes() {
        return mistakes;
    }

    /** "4 / 8" in the top bar. */
    protected void progress(int done, int total) {
        progress.setText(done + " / " + total);
    }

    protected void showHand(HowToPlayHand newHand) {
        hideHand();
        hand = newHand;
        stage.addActor(hand);
    }

    protected void hideHand() {
        if (hand != null) {
            hand.dismiss();
            hand = null;
        }
    }

    /** The round is done: pays the coins and shows the result card after a short moment. */
    protected void finish() {
        if (!running) {
            return;
        }
        running = false;
        hideHand();
        FinishResult result = flow.games().finish(run, mistakes, (long) (elapsed * 1000));
        String time = showsTime() ? GamesStrings.clock((long) (elapsed * 1000)) : null;
        stage.addAction(Actions.sequence(Actions.delay(0.6f), Actions.run(() -> {
            sounds.play("ui/win");
            overlay.addActor(new ResultCard(stage.getWidth(), stage.getHeight(), skin, pictures, sounds, result, time,
                    button(GamesStrings.PLAY_AGAIN, this::playAgain),
                    button(GamesStrings.BACK, UiSkin.SECONDARY, this::leave)));
        })));
    }

    // ------------------------------------------------------------ frame

    /**
     * The background, the scene, the top bar and the overlays fill the window; the game itself
     * keeps its 1280 x 640 area in the middle.
     */
    @Override
    protected void onResize(float width, float height) {
        scene.setSize(width, height);
        bar.setBounds(0, height - BAR_HEIGHT, width, BAR_HEIGHT);
        play.setPosition((width - UiConfig.VIEW_WIDTH) / 2f, Math.max(0f, (height - UiConfig.VIEW_HEIGHT) / 2f));
        overlay.setSize(width, height);
        for (com.badlogic.gdx.scenes.scene2d.Actor child : overlay.getChildren()) {
            child.setSize(width, height);
        }
    }

    @Override
    protected void onShow() {
        flow.ui().settings().setMusicSuppressed(true);
        GameRun started = flow.run();
        if (started != null && !started.equals(run)) {
            begin(started);
        }
    }

    @Override
    public void hide() {
        flow.ui().settings().setMusicSuppressed(false);
    }

    @Override
    protected void update(float delta) {
        if (running && !paused) {
            elapsed += delta;
            if (showsTime()) {
                String text = GamesStrings.clock((long) (elapsed * 1000));
                if (!text.contentEquals(timeLabel.getText())) {
                    timeLabel.setText(text);
                }
            }
        }
    }

    private boolean showsTime() {
        return game.group() == AgeGroup.OCEAN_SCIENTISTS;
    }

    private void begin(GameRun started) {
        run = started;
        mistakes = 0;
        elapsed = 0;
        running = true;
        paused = false;
        hand = null;
        stage.getRoot().clearActions();
        overlay.clearChildren();
        play.clearChildren();
        progress.setText("");
        timeLabel.setText("");
        mistakesLabel.setText(String.format(GamesStrings.MISTAKES, 0));
        newGame(run);
        if (!flow.games().tutorialSeen(game)) {
            howToPlay();
            flow.games().markTutorialSeen(game);
        }
    }

    private void playAgain() {
        flow.start(game, run.level()).ifPresentOrElse(
                text -> showMessage(text, 3f),
                () -> begin(flow.run()));
    }

    private void leave() {
        flow.games().quit(run);
        running = false;
        flow.ui().nav().back();
    }

    private void askQuit() {
        if (!running) {
            leave();
            return;
        }
        paused = true;
        Table dialog = new Table();
        dialog.setBackground(GamesLook.fill(skin, GamesLook.DIM));
        dialog.setFillParent(true);
        dialog.setTouchable(Touchable.enabled);
        Table card = new Table();
        card.setBackground(GamesLook.card(skin));
        card.pad(UiConfig.GAP * 3);
        Label question = GamesLook.label(skin, GamesStrings.QUIT_QUESTION, 30f, GamesLook.NAVY);
        card.add(question).colspan(2).padBottom(UiConfig.GAP * 3).row();
        card.add(button(GamesStrings.QUIT, UiSkin.SECONDARY, this::leave)).size(180, UiConfig.MIN_TOUCH_SIZE).padRight(UiConfig.GAP * 2);
        card.add(button(GamesStrings.KEEP_PLAYING, () -> {
            paused = false;
            dialog.remove();
        })).size(260, UiConfig.MIN_TOUCH_SIZE);
        dialog.add(card);
        overlay.addActor(dialog);
    }
}
