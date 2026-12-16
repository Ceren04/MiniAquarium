package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.game.core.ui.GiftPicture;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;

/**
 * The opening of a surprise box (D-145, D-147). The box is already paid and its thing already
 * added when this shows; the opening is the fun part. The present of the trophy road stands big in
 * the middle of the darkened screen: "Tap the box 3 times!". The first two taps shake it, each a
 * bit harder, and the lid jumps up a little; the third tap opens it like on the trophy road: the
 * lid flies off, light rays shine out, the box sinks away and the thing that came out shows as its
 * card with "You got Mackerel!" and "Nice!".
 */
final class SurpriseBoxOpening extends Group {

    static final int TAPS = 3;
    private static final float GIFT_WIDTH = 260f;
    private static final float SHAKE_DEGREES = 6f;
    private static final float SHAKE_STEP = 0.06f;
    /** How high the lid jumps on a tap, per tap already done. */
    private static final float LID_HOP = 10f;
    private static final float LID_SECONDS = 0.6f;
    private static final float RAYS = 560f;
    private static final int RAYS_TEXTURE = 512;
    private static final int RAY_COUNT = 16;
    private static final Color RAYS_COLOR = new Color(1f, 0.9f, 0.5f, 0.9f);
    private static final float CARD_WIDTH = 300f;
    private static final Color DIM = new Color(0.04f, 0.10f, 0.18f, 0.7f);

    private final Skin skin;
    private final GiftPicture gift;
    private final Image rays;
    private final Label hint;
    private final Actor reveal;
    private final String gotText;
    private final Runnable onTap;
    private final Runnable onDone;
    private int tapsLeft = TAPS;

    /**
     * @param gift    a new closed present (box and lid) for this opening
     * @param reveal  the card of the thing that came out
     * @param gotText for example "You got Mackerel!"
     * @param onTap   runs on every tap (a sound)
     * @param onDone  runs after "Nice!" (the shop is built again)
     */
    static void show(Stage stage, Skin skin, ShapeTextures shapes, GiftPicture gift, Actor reveal, String gotText,
            Runnable onTap, Runnable onDone) {
        stage.addActor(new SurpriseBoxOpening(stage, skin, shapes, gift, reveal, gotText, onTap, onDone));
    }

    private SurpriseBoxOpening(Stage stage, Skin skin, ShapeTextures shapes, GiftPicture gift, Actor reveal,
            String gotText, Runnable onTap, Runnable onDone) {
        this.skin = skin;
        this.gift = gift;
        this.reveal = reveal;
        this.gotText = gotText;
        this.onTap = onTap;
        this.onDone = onDone;
        setSize(stage.getWidth(), stage.getHeight());
        setTouchable(Touchable.enabled);   // arkadaki dükkâna dokunulamaz

        Image dim = new Image(shapes.rect(4, 4, DIM));
        dim.setSize(getWidth(), getHeight());
        addActor(dim);

        float giftHeight = gift.heightFor(GIFT_WIDTH);
        float giftX = (getWidth() - GIFT_WIDTH) / 2f;
        float giftY = (getHeight() - giftHeight) / 2f;

        // Işınlar kapak uçunca kutunun içinden parlar; o zamana kadar görünmez.
        rays = new Image(shapes.sunburst(RAYS_TEXTURE, RAYS_COLOR, RAY_COUNT));
        rays.setSize(RAYS, RAYS);
        rays.setPosition(getWidth() / 2f, giftY + giftHeight * 0.6f, Align.center);
        rays.setOrigin(Align.center);
        rays.setTouchable(Touchable.disabled);
        rays.getColor().a = 0f;
        rays.setScale(0.4f);
        addActor(rays);

        gift.setBounds(giftX, giftY, GIFT_WIDTH, giftHeight);
        gift.layout();
        gift.setTransform(true);
        gift.setOrigin(GIFT_WIDTH / 2f, 0f);   // tabanından sallanır, kupa yolundaki gibi
        addActor(gift);

        hint = new Label(InventoryStrings.TAP_THE_BOX, skin, UiSkin.TITLE_LIGHT);
        hint.setAlignment(Align.center);
        hint.setWidth(getWidth());
        hint.setPosition(0f, giftY + giftHeight + UiConfig.GAP * 2);
        addActor(hint);

        // Ekranın her yerine dokunmak sayılır (küçük çocuklar kutuyu tam tutturamayabilir).
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                tap();
            }
        });

        if (!UiMotion.reduced()) {
            gift.setScale(0.3f);
            gift.addAction(Actions.scaleTo(1f, 1f, 0.3f, Interpolation.swingOut));
        }
    }

    private void tap() {
        if (tapsLeft <= 0) {
            return;
        }
        tapsLeft--;
        onTap.run();
        if (tapsLeft > 0) {
            hint.setText(tapsLeft == 1 ? InventoryStrings.ONE_MORE_TAP : String.format(InventoryStrings.MORE_TAPS, tapsLeft));
            shake();
            return;
        }
        open();
    }

    /** Every tap shakes the present a little more, and the lid jumps up as if something pushes it. */
    private void shake() {
        if (UiMotion.reduced()) {
            return;
        }
        int done = TAPS - tapsLeft;
        float angle = SHAKE_DEGREES * done;
        gift.clearActions();
        gift.setRotation(0f);
        gift.setScale(1f);
        gift.addAction(Actions.sequence(
                Actions.parallel(Actions.rotateTo(-angle, SHAKE_STEP), Actions.scaleTo(1.06f, 0.94f, SHAKE_STEP)),
                Actions.rotateTo(angle, SHAKE_STEP * 2),
                Actions.rotateTo(-angle / 2f, SHAKE_STEP * 1.5f),
                Actions.parallel(Actions.rotateTo(0f, SHAKE_STEP), Actions.scaleTo(1f, 1f, SHAKE_STEP))));
        Image lid = gift.lid();
        lid.clearActions();
        gift.layout();   // kapak yerine döner, sonra zıplar
        lid.addAction(Actions.sequence(
                Actions.moveBy(0f, LID_HOP * done, SHAKE_STEP * 1.5f, Interpolation.pow2Out),
                Actions.moveBy(0f, -LID_HOP * done, SHAKE_STEP * 2f, Interpolation.bounceOut)));
        // Kutunun içinden biraz ışık sızar, her tıkta biraz daha.
        rays.clearActions();
        rays.addAction(Actions.parallel(Actions.alpha(0.12f * done, SHAKE_STEP * 3),
                Actions.scaleTo(0.4f + 0.08f * done, 0.4f + 0.08f * done, SHAKE_STEP * 3)));
    }

    /** The third tap opens the present like on the trophy road: lid off, light, then the thing. */
    private void open() {
        hint.setText("");
        gift.clearActions();
        gift.setRotation(0f);
        gift.setScale(1f);
        gift.lid().clearActions();
        gift.layout();
        if (UiMotion.reduced()) {
            gift.remove();
            rays.remove();
            showReveal();
            return;
        }
        gift.lid().addAction(Actions.parallel(
                Actions.moveBy(70f, 320f, LID_SECONDS, Interpolation.pow2Out),
                Actions.rotateBy(-40f, LID_SECONDS),
                Actions.fadeOut(LID_SECONDS)));
        rays.clearActions();
        rays.addAction(Actions.parallel(Actions.alpha(1f, 0.3f),
                Actions.scaleTo(1.15f, 1.15f, 0.5f, Interpolation.swingOut),
                Actions.forever(Actions.rotateBy(-25f, 1f))));
        gift.addAction(Actions.sequence(Actions.delay(0.35f),
                Actions.parallel(Actions.moveBy(0f, -60f, 0.4f), Actions.fadeOut(0.4f)),
                Actions.removeActor()));
        addAction(Actions.sequence(Actions.delay(0.45f), Actions.run(this::showReveal)));
    }

    private void showReveal() {
        Table content = new Table();
        content.add(new Label(gotText, skin, UiSkin.TITLE_LIGHT)).padBottom(UiConfig.GAP * 1.5f).row();
        content.add(reveal).width(CARD_WIDTH).padBottom(UiConfig.GAP * 1.5f).row();
        TextButton nice = new TextButton(InventoryStrings.NICE, skin, UiSkin.REWARD);
        nice.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                remove();
                onDone.run();
            }
        });
        content.add(nice).minSize(UiConfig.MIN_TOUCH_SIZE * 3, UiConfig.MIN_TOUCH_SIZE);
        content.pack();
        content.setPosition(getWidth() / 2f, getHeight() / 2f, Align.center);
        content.setTransform(true);
        content.setOrigin(Align.center);
        addActor(content);
        if (!UiMotion.reduced()) {
            // Ödül kutunun durduğu yerden yükselerek büyür.
            content.setScale(0.3f);
            content.getColor().a = 0f;
            content.moveBy(0f, -80f);
            content.addAction(Actions.parallel(Actions.scaleTo(1f, 1f, 0.5f, Interpolation.swingOut),
                    Actions.moveBy(0f, 80f, 0.5f, Interpolation.pow2Out), Actions.fadeIn(0.25f)));
        }
    }
}
