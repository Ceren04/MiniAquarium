package com.miniakvaryum.game.feature.security;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.miniakvaryum.domain.feature.security.SecurityConfig;
import com.miniakvaryum.domain.feature.security.api.ParentSession;
import com.miniakvaryum.domain.feature.security.api.PinService;
import com.miniakvaryum.domain.feature.security.api.PinState;
import com.miniakvaryum.domain.feature.security.api.RecoveryState;
import com.miniakvaryum.domain.feature.security.api.VerifyResult;
import com.miniakvaryum.game.core.CoreStrings;
import com.miniakvaryum.game.core.UiContext;
import com.miniakvaryum.game.core.ui.BaseScreen;
import com.miniakvaryum.game.core.ui.CabinLook;
import com.miniakvaryum.game.core.ui.PressButton;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;

/**
 * The PIN gate in front of the parent area (specification section 10.5), in the "captain's
 * cabin" look of the parents' screens (D-122): a brass porthole over the darkened sea, with the
 * title, the PIN slots and round brass keys inside it.
 *
 * <ul>
 *   <li>No PIN set yet: the parent types a new PIN twice ({@link SecurityStrings#SET_PIN},
 *       {@link SecurityStrings#REPEAT_PIN}). When both match, the PIN is set and the gate
 *       continues as if it had just been entered.</li>
 *   <li>Otherwise: {@link SecurityStrings#ENTER_PIN}; OK calls {@code ParentSession.unlock}.</li>
 *   <li>Input: round keys (0 to 9, C to clear, OK) and the digit keys of the keyboard;
 *       Backspace deletes, Enter confirms, Escape goes back. A typed digit lights a dot in its
 *       slot.</li>
 *   <li>A wrong PIN shows the attempts left; a lockout shows the remaining seconds and counts
 *       down with game time.</li>
 *   <li>A correct PIN opens the screen whose id was passed in. Without a secret date yet (new
 *       game, or a save from before D-140) the parent first chooses one, typed as DD/MM/YYYY.</li>
 *   <li>"Forgot PIN?" (top right, only when a secret date exists) asks for the secret date; the
 *       right date lets the parent choose a new PIN twice, a wrong one locks for 30 seconds.</li>
 * </ul>
 */
final class ParentGateScreen extends BaseScreen {

    /** Steps of the gate. */
    private enum Mode {
        SET_FIRST, SET_CONFIRM, ENTER,
        /** Choose the secret date for a forgotten PIN (new game, or an old one at its next entry). */
        SET_DATE,
        /** "Forgot PIN?": type the secret date. */
        RECOVER,
        /** After the right date: the new PIN, twice. */
        NEW_FIRST, NEW_CONFIRM
    }

    /** Size of the porthole picture; the navy inside is a circle of 572 px around its middle. */
    private static final float PORTHOLE = 660f;
    private static final float KEY = 66f;
    private static final float KEY_GAP_X = 22f;
    /** Tuşlar arası boşluk biraz dar: açıklamanın aşağı inmesi başlığı ve tuşları kaydırmasın. */
    private static final float KEY_GAP_Y = 4f;
    private static final float PROMPT_DROP = 16f;
    private static final float SLOT_WIDTH = 44f;
    private static final float SLOT_HEIGHT = 54f;
    private static final float DOT = 20f;
    private static final float MESSAGE_SECONDS = 2.5f;
    private static final float SUBTITLE_SCALE = 0.85f;
    private static final long MILLIS_PER_SECOND = 1_000L;
    /** A date is typed as DDMMYYYY. */
    private static final int DATE_DIGITS = 8;
    /** British order, day first, like in Turkish: D = day, M = month, Y = year. */
    private static final String DATE_PATTERN = "DD/MM/YYYY";
    private static final float DATE_DIGIT_WIDTH = 24f;
    private static final float DATE_SLASH_WIDTH = 16f;
    private static final float DATE_HINT_SCALE = 0.7f;
    /** Size of the sea backdrop and where the lid of its treasure chest is (0..1, from the lower left). */
    private static final float BACKDROP_WIDTH = 1920f;
    private static final float BACKDROP_HEIGHT = 1080f;
    private static final float CHEST_X = 0.845f;
    private static final float CHEST_Y = 0.25f;
    private static final float TAIL_WIDTH = 56f;
    private static final float TAIL_HEIGHT = 36f;
    /** The tail lies this far over the box, so it covers the box's lower edge. */
    private static final float TAIL_OVERLAP = 6f;
    private static final float TAIL_LEFT = 20f;
    /** x of the tail's tip inside the tail picture. */
    private static final float TAIL_TIP = 17f;
    private static final float POP_FROM = 0.3f;
    private static final float POP_DELAY = 0.35f;
    private static final float POP_SECONDS = 0.35f;
    /** Light red of wrong PIN and lockout texts: readable on the navy. */
    private static final Color STATUS = Color.valueOf("FF9C8A");
    private static final Color SUBTITLE = Color.valueOf("C9D6E2");

    private final UiContext ui;
    private final String afterUnlockScreenId;
    private final PinService pins;
    private final ParentSession parent;
    /** The game uses the default security config (see DomainFeatures); the domain checks again. */
    private final int pinLength = SecurityConfig.defaults().pinLength();

    private final Label prompt;
    private final Label status;
    private final Image[] dots;
    /** The PIN slots, or in their place the typed date "21.06.20__" (D-140). */
    private final Table pinSlots;
    private final Table dateBox;
    private final Label[] dateDigits;
    private final Cell<?> slotsCell;
    private final TextButton forgot;
    private final Label speechText;
    private final Group speech;
    /** A smooth white circle, tinted for the keys and the dots. */
    private final Texture circle;

    private final StringBuilder typed = new StringBuilder();
    private Mode mode = Mode.ENTER;
    /** The first entry while a new PIN is being set; cleared as soon as it is no longer needed. */
    private String firstEntry;
    /** Game time at which the current lockout ends; 0 while not locked. */
    private long lockedUntilGameMillis;

    /**
     * @param afterUnlockScreenId id of the screen to open after a correct PIN
     */
    ParentGateScreen(UiContext ui, String afterUnlockScreenId) {
        super(ui.skin());
        this.ui = ui;
        this.afterUnlockScreenId = afterUnlockScreenId;
        this.pins = ui.session().get(PinService.class);
        this.parent = ui.session().get(ParentSession.class);
        Texture sea = ui.shapes().smoothFileOr(CabinLook.BACKDROP,
                () -> ui.shapes().smoothFileOr("background.png", () -> ui.shapes().rect(4, 4, UiTheme.BACKGROUND)));
        setBackdrop(sea, CabinLook.BACKDROP_TINT);
        circle = ui.shapes().smoothFileOr("icons/circle.png", () -> ui.shapes().circle(128, Color.WHITE));
        speechText = label("", "strong", CabinLook.INK);

        // Back oben links, über allem.
        Table top = newRootTable();
        top.top().left();
        top.add(button(CoreStrings.BACK, UiSkin.SECONDARY, ui.nav()::showMain))
                .minSize(UiConfig.MIN_TOUCH_SIZE * 2, UiConfig.MIN_TOUCH_SIZE);
        top.add().expandX();
        // "Forgot PIN?" sağ üstte; tarih sorulurken "Back to PIN" olur (D-140).
        forgot = button(SecurityStrings.FORGOT_PIN, UiSkin.SECONDARY, () -> guarded(this::toggleRecover));
        top.add(forgot).minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE).top();

        // Lomboz: pirinç halka resmi, içinde başlık, PIN yuvaları ve tuşlar.
        Texture ring = ui.shapes().smoothFileOr("security/porthole.png", () -> ui.shapes().circle(660, CabinLook.NAVY));
        Image porthole = new Image(ring);
        porthole.setScaling(Scaling.fit);

        Table inside = new Table();
        inside.padBottom(UiConfig.GAP);   // resmin gölgesi altta; içerik halkanın ortasında dursun
        Label title = label(SecurityStrings.GATE_TITLE, UiSkin.HEADING, CabinLook.BRASS_LIGHT);
        inside.add(title).row();
        prompt = label("", "default", SUBTITLE);
        prompt.setFontScale(prompt.getStyle().font.getData().scaleX * SUBTITLE_SCALE);
        // Açıklama biraz aşağıda: halka orada daha geniş, uzun yazı çerçeveye değmez.
        inside.add(prompt).padTop(PROMPT_DROP).padBottom(UiConfig.GAP).row();

        Table slots = new Table();
        dots = new Image[pinLength];
        Drawable slot = UiSkin.outlined(skin, CabinLook.NAVY_DARK, CabinLook.BRASS_DARK, 10, 3);
        for (int i = 0; i < pinLength; i++) {
            Table box = new Table();
            box.setBackground(slot);
            dots[i] = new Image(circle);
            dots[i].setColor(CabinLook.BRASS_LIGHT);
            box.add(dots[i]).size(DOT);
            slots.add(box).size(SLOT_WIDTH, SLOT_HEIGHT).pad(0, UiConfig.GAP / 2f, 0, UiConfig.GAP / 2f);
        }
        // Tarih: her rakamın kendi sütunu, altında D, M ya da Y; böylece harfler tam boşlukların altına denk gelir.
        dateBox = new Table();
        dateDigits = new Label[DATE_DIGITS];
        int digit = 0;
        for (char c : DATE_PATTERN.toCharArray()) {
            boolean slash = c == '/';
            Label shown = label(slash ? "/" : "_", UiSkin.HEADING, CabinLook.BRASS_LIGHT);
            shown.setAlignment(Align.center);
            Label hint = label(slash ? "" : String.valueOf(c), "default", SUBTITLE);
            hint.setFontScale(hint.getStyle().font.getData().scaleX * DATE_HINT_SCALE);
            hint.setAlignment(Align.center);
            Table column = new Table();
            column.add(shown).row();
            column.add(hint);
            dateBox.add(column).width(slash ? DATE_SLASH_WIDTH : DATE_DIGIT_WIDTH);
            if (!slash) {
                dateDigits[digit++] = shown;
            }
        }
        pinSlots = slots;
        slotsCell = inside.add(slots).height(SLOT_HEIGHT).padBottom(UiConfig.GAP / 2f);
        inside.row();

        status = label("", "default", STATUS);
        status.setFontScale(status.getStyle().font.getData().scaleX * SUBTITLE_SCALE);
        status.setAlignment(Align.center);
        inside.add(status).height(UiConfig.MIN_TOUCH_SIZE / 2).padBottom(UiConfig.GAP / 2f).row();
        inside.add(buildPad());

        // Sandığın konuşma balonu: lombozun arkasında kalsın diye ondan önce eklenir.
        speech = speechBubble();
        stage.addActor(speech);

        Stack stack = new Stack(porthole, inside);
        Table middle = newRootTable();
        middle.add(stack).size(PORTHOLE);

        stage.addListener(new InputListener() {
            @Override
            public boolean keyTyped(InputEvent event, char character) {
                if (character >= '0' && character <= '9') {
                    guarded(() -> typeDigit(character));
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                switch (keycode) {
                    case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> guarded(ParentGateScreen.this::submit);
                    case Input.Keys.BACKSPACE -> deleteLast();
                    case Input.Keys.ESCAPE -> ui.nav().showMain();
                    default -> {
                        return false;
                    }
                }
                return true;
            }
        });
    }

    /** A white speech bubble with a dark edge and a tail at the lower left that points at the chest. */
    private Group speechBubble() {
        Group bubble = new Group();
        Table box = new Table();
        box.setBackground(UiSkin.outlined(skin, Color.WHITE, CabinLook.INK, 18, 3));
        box.pad(UiConfig.GAP * 0.8f, UiConfig.GAP * 1.5f, UiConfig.GAP * 0.8f, UiConfig.GAP * 1.5f);
        box.add(speechText);
        bubble.addActor(box);
        Texture tailPicture = ui.shapes().smoothFileOr("security/bubble-tail.png",
                () -> ui.shapes().rect((int) TAIL_WIDTH, (int) TAIL_HEIGHT, Color.WHITE));
        Image tail = new Image(tailPicture);
        tail.setSize(TAIL_WIDTH, TAIL_HEIGHT);
        bubble.addActor(tail);   // kuyruk kutunun alt çizgisinin üstüne biner
        bubble.setTouchable(Touchable.disabled);
        return bubble;
    }

    /** Picks a line, sizes the bubble to it and lets it pop out of the chest. */
    private void showSpeech() {
        List<String> lines = SecurityStrings.KEEP_OUT;
        speechText.setText(lines.get(ui.decorationRandom().nextInt(lines.size())));
        Table box = (Table) speech.getChild(0);
        Actor tail = speech.getChild(1);
        box.pack();
        box.setPosition(0f, TAIL_HEIGHT - TAIL_OVERLAP);
        tail.setPosition(TAIL_LEFT, 0f);
        speech.setSize(box.getWidth(), box.getHeight() + TAIL_HEIGHT - TAIL_OVERLAP);
        speech.setOrigin(TAIL_LEFT + TAIL_TIP, 0f);   // ucundan büyür, sandıktan çıkıyormuş gibi
        placeSpeech();
        speech.clearActions();
        if (UiMotion.reduced()) {
            speech.setScale(1f);
            speech.getColor().a = 1f;
            return;
        }
        speech.setScale(POP_FROM);
        speech.getColor().a = 0f;
        speech.addAction(Actions.sequence(Actions.delay(POP_DELAY),
                Actions.parallel(Actions.scaleTo(1f, 1f, POP_SECONDS, Interpolation.swingOut),
                        Actions.fadeIn(POP_SECONDS / 2f))));
    }

    /**
     * Puts the tail's tip on the lid of the chest in the backdrop. The backdrop fills the window
     * and keeps its shape (cut at the edges), so the chest's place is worked out the same way.
     */
    private void placeSpeech() {
        float width = stage.getWidth();
        float height = stage.getHeight();
        float scale = Math.max(width / BACKDROP_WIDTH, height / BACKDROP_HEIGHT);
        float pictureWidth = BACKDROP_WIDTH * scale;
        float pictureHeight = BACKDROP_HEIGHT * scale;
        float chestX = (width - pictureWidth) / 2f + CHEST_X * pictureWidth;
        float chestY = (height - pictureHeight) / 2f + CHEST_Y * pictureHeight;
        float x = chestX - TAIL_LEFT - TAIL_TIP;
        // Pencere darsa balon ekranın sağından taşmasın.
        x = Math.min(x, width - speech.getWidth() - UiConfig.GAP);
        speech.setPosition(x, chestY + UiConfig.GAP / 2f);
    }

    @Override
    protected void onResize(float width, float height) {
        placeSpeech();
    }

    /** 1 2 3 / 4 5 6 / 7 8 9 / C 0 OK as round keys: brass digits, a red C and a green OK. */
    private Table buildPad() {
        Table pad = new Table();
        String[] rows = {"123", "456", "789"};
        for (String row : rows) {
            for (char digit : row.toCharArray()) {
                addKey(pad, String.valueOf(digit), CabinLook.BRASS, CabinLook.BRASS_DARK, CabinLook.INK,
                        () -> typeDigit(digit));
            }
            pad.row();
        }
        addKey(pad, SecurityStrings.CLEAR, CabinLook.RED, CabinLook.RED_DARK, Color.WHITE, this::clearTyped);
        addKey(pad, "0", CabinLook.BRASS, CabinLook.BRASS_DARK, CabinLook.INK, () -> typeDigit('0'));
        addKey(pad, SecurityStrings.OK, CabinLook.GREEN, CabinLook.GREEN_DARK, Color.WHITE, this::submit);
        return pad;
    }

    private void addKey(Table pad, String label, Color face, Color base, Color text, Runnable action) {
        // Rakamlar büyük yazı, C ve OK normal kalın yazı.
        boolean digit = label.length() == 1 && Character.isDigit(label.charAt(0));
        PressButton key = new PressButton(label, skin.getFont(digit ? UiSkin.HEADING : "strong"), text,
                tinted(base), tinted(face), tinted(PressButton.lighter(face)),
                KEY, KEY + PressButton.DEPTH, () -> guarded(action));
        pad.add(key).size(KEY, KEY + PressButton.DEPTH).pad(KEY_GAP_Y, KEY_GAP_X, KEY_GAP_Y, KEY_GAP_X);
    }

    /** A label in a font of the skin and its own colour (setColor would mix with the style's dark text). */
    private Label label(String text, String font, Color color) {
        return new Label(text, new Label.LabelStyle(skin.getFont(font), color));
    }

    private Drawable tinted(Color color) {
        return new TextureRegionDrawable(circle).tint(color);
    }

    @Override
    protected void onShow() {
        clearTyped();
        showSpeech();
        firstEntry = null;
        status.setText("");
        mode = pins.isPinSet() ? Mode.ENTER : Mode.SET_FIRST;
        // A lockout that is still running (also after a restart) is shown right away.
        long now = ui.session().time().nowMillis();
        lockedUntilGameMillis = pins.state().map(PinState::lockedUntilGameMillis).filter(until -> until > now).orElse(0L);
        refreshPrompt();
    }

    /** Leaving while the secret date is asked closes the parent area again: it opens only after the date. */
    @Override
    public void hide() {
        if (mode == Mode.SET_DATE) {
            parent.lock();
        }
        mode = Mode.ENTER;
    }

    @Override
    protected void update(float delta) {
        if (lockedUntilGameMillis <= 0) {
            return;
        }
        long remaining = lockedUntilGameMillis - ui.session().time().nowMillis();
        if (remaining > 0) {
            long seconds = (remaining + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND;
            status.setText(String.format(SecurityStrings.LOCKED, seconds));
        } else {
            lockedUntilGameMillis = 0;
            status.setText("");
        }
    }

    // ------------------------------------------------------------ input

    private boolean dateMode() {
        return mode == Mode.SET_DATE || mode == Mode.RECOVER;
    }

    private void typeDigit(char digit) {
        if (typed.length() < (dateMode() ? DATE_DIGITS : pinLength)) {
            typed.append(digit);
            refreshDots();
        }
    }

    private void deleteLast() {
        if (typed.length() > 0) {
            typed.setLength(typed.length() - 1);
            refreshDots();
        }
    }

    private void clearTyped() {
        typed.setLength(0);
        refreshDots();
    }

    /** OK button or Enter key. */
    private void submit() {
        if (dateMode()) {
            submitDate();
            return;
        }
        if (typed.length() != pinLength) {
            showMessage(String.format(SecurityStrings.WRONG_LENGTH, pinLength), MESSAGE_SECONDS);
            return;
        }
        String pin = typed.toString();
        clearTyped();
        switch (mode) {
            case SET_FIRST -> {
                firstEntry = pin;
                mode = Mode.SET_CONFIRM;
                refreshPrompt();
            }
            case SET_CONFIRM -> {
                String first = firstEntry;
                firstEntry = null;
                if (first.equals(pin)) {
                    pins.setPin(pin);
                    mode = Mode.ENTER;
                    handle(parent.unlock(pin));
                } else {
                    mode = Mode.SET_FIRST;
                    showMessage(SecurityStrings.PINS_DIFFERENT, MESSAGE_SECONDS);
                }
                refreshPrompt();
            }
            case ENTER -> handle(parent.unlock(pin));
            case NEW_FIRST -> {
                firstEntry = pin;
                mode = Mode.NEW_CONFIRM;
                refreshPrompt();
            }
            case NEW_CONFIRM -> {
                String first = firstEntry;
                firstEntry = null;
                if (first.equals(pin)) {
                    pins.replacePinAfterRecovery(pin);
                    showMessage(SecurityStrings.NEW_PIN_SAVED, MESSAGE_SECONDS);
                    mode = Mode.ENTER;
                    handle(parent.unlock(pin));
                } else {
                    mode = Mode.NEW_FIRST;
                    showMessage(SecurityStrings.PINS_DIFFERENT, MESSAGE_SECONDS);
                }
                refreshPrompt();
            }
            default -> {
            }
        }
    }

    /** OK on a date: set the secret date, or check it for a forgotten PIN. */
    private void submitDate() {
        LocalDate date = typedDate();
        if (date == null) {
            showMessage(SecurityStrings.NOT_A_DATE, MESSAGE_SECONDS);
            return;
        }
        clearTyped();
        if (mode == Mode.SET_DATE) {
            parent.setRecovery(date);
            showMessage(SecurityStrings.DATE_SAVED, MESSAGE_SECONDS);
            mode = Mode.ENTER;
            ui.nav().show(afterUnlockScreenId);
            return;
        }
        VerifyResult result = pins.checkRecovery(date);
        switch (result.status()) {
            case OK -> {
                // Doğru tarih: yeni PIN iki kez girilir.
                status.setText("");
                mode = Mode.NEW_FIRST;
                refreshPrompt();
            }
            case LOCKED -> {
                lockedUntilGameMillis = ui.session().time().nowMillis() + result.lockedRemainingMillis();
                update(0f);
            }
            default -> {
                mode = Mode.ENTER;
                refreshPrompt();
            }
        }
    }

    /** The typed DDMMYYYY as a date, or null if it is not a real date. */
    private LocalDate typedDate() {
        if (typed.length() != DATE_DIGITS) {
            return null;
        }
        try {
            int day = Integer.parseInt(typed.substring(0, 2));
            int month = Integer.parseInt(typed.substring(2, 4));
            int year = Integer.parseInt(typed.substring(4, 8));
            return LocalDate.of(year, month, day);
        } catch (DateTimeException | NumberFormatException e) {
            return null;
        }
    }

    /** "Forgot PIN?" asks for the secret date; "Back to PIN" goes back. */
    private void toggleRecover() {
        clearTyped();
        status.setText("");
        lockedUntilGameMillis = 0;
        if (mode == Mode.RECOVER || mode == Mode.NEW_FIRST || mode == Mode.NEW_CONFIRM) {
            mode = Mode.ENTER;
            // PIN kilidi hâlâ sürüyorsa yeniden gösterilir.
            long now = ui.session().time().nowMillis();
            lockedUntilGameMillis = pins.state().map(PinState::lockedUntilGameMillis)
                    .filter(until -> until > now).orElse(0L);
            update(0f);
        } else {
            mode = Mode.RECOVER;
            // Bir yanlış tarihten sonraki kilit, yeniden başlatınca da gösterilir.
            long now = ui.session().time().nowMillis();
            lockedUntilGameMillis = pins.recoveryState().map(RecoveryState::lockedUntilGameMillis)
                    .filter(until -> until > now).orElse(0L);
            update(0f);
        }
        firstEntry = null;
        refreshPrompt();
    }

    /** Shows the outcome of a PIN check, or opens the protected screen. */
    private void handle(VerifyResult result) {
        switch (result.status()) {
            case OK -> {
                status.setText("");
                if (!pins.hasRecovery()) {
                    // Gizli tarih henüz yok (yeni oyun ya da eski kayıt): önce o sorulur (D-140).
                    mode = Mode.SET_DATE;
                    refreshPrompt();
                    return;
                }
                ui.nav().show(afterUnlockScreenId);
            }
            case WRONG -> status.setText(String.format(SecurityStrings.WRONG_PIN, result.attemptsLeft()));
            case LOCKED -> {
                lockedUntilGameMillis = ui.session().time().nowMillis() + result.lockedRemainingMillis();
                update(0f);
            }
            case NOT_SET -> {
                mode = Mode.SET_FIRST;
                refreshPrompt();
            }
        }
    }

    // ------------------------------------------------------------ display

    private void refreshPrompt() {
        prompt.setText(switch (mode) {
            case SET_FIRST -> SecurityStrings.SET_PIN;
            case SET_CONFIRM -> SecurityStrings.REPEAT_PIN;
            case ENTER -> SecurityStrings.ENTER_PIN;
            case SET_DATE -> SecurityStrings.SET_DATE;
            case RECOVER -> SecurityStrings.ENTER_DATE;
            case NEW_FIRST -> SecurityStrings.NEW_PIN;
            case NEW_CONFIRM -> SecurityStrings.REPEAT_PIN;
        });
        // Tarih sorulurken PIN yuvaları yerine "DD.MM.YYYY" yazısı.
        slotsCell.setActor(dateMode() ? dateBox : pinSlots);
        boolean recovering = mode == Mode.RECOVER || mode == Mode.NEW_FIRST || mode == Mode.NEW_CONFIRM;
        forgot.setText(recovering ? SecurityStrings.BACK_TO_PIN : SecurityStrings.FORGOT_PIN);
        forgot.setVisible(recovering || (mode == Mode.ENTER && pins.hasRecovery()));
        refreshDots();
    }

    private void refreshDots() {
        if (dateMode()) {
            // "21/06/20__": yazılan rakamlar sırayla boşlukların yerine oturur.
            for (int i = 0; i < dateDigits.length; i++) {
                dateDigits[i].setText(i < typed.length() ? String.valueOf(typed.charAt(i)) : "_");
            }
        }
        for (int i = 0; i < dots.length; i++) {
            dots[i].setVisible(i < typed.length());   // yazılan her rakam yuvasında bir pirinç nokta yakar
        }
    }
}
