package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import com.miniakvaryum.game.core.ui.UiConfig;
import com.miniakvaryum.game.core.ui.UiMotion;
import com.miniakvaryum.game.core.ui.UiSkin;
import com.miniakvaryum.game.core.ui.UiTheme;

/**
 * The big "unlocked" moment after a part set was put together (D-091): the screen goes dark,
 * golden rays turn behind the new fish, the fish pops in, sparkles fly out, and a title says
 * what was unlocked. "Great!" closes it. It covers the whole 1280 x 720 view and catches every
 * touch, so nothing behind it can be pressed. With reduced motion nothing turns or flies.
 */
final class SetFishReveal extends Group {

    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final float CENTER_X = WIDTH / 2f;
    private static final float FISH_Y = 400f;
    private static final float FISH_WIDTH = 460f;
    private static final float FISH_HEIGHT = 270f;
    private static final int RAYS_SIZE = 760;
    private static final int RAY_COUNT = 16;
    private static final int SPARKLES = 18;
    private static final Color DIM = new Color(0.04f, 0.10f, 0.18f, 1f);
    private static final Color RAYS = new Color(1f, 0.88f, 0.45f, 0.9f);
    private static final Color SPARKLE = new Color(1f, 0.96f, 0.75f, 1f);

    private final Texture sparkle;
    private final RandomSource random;

    /**
     * @param type     the kind of the new fish, drawn with its own pictures
     * @param title    e.g. "Rainbow fish unlocked!"
     * @param subtitle where the fish is now
     * @param onClose  called after "Great!"
     */
    SetFishReveal(Skin skin, ShapeTextures shapes, RandomSource random, InventoryPictures pictures, FishType type,
            String title, String subtitle, Runnable onClose) {
        this.random = random;
        setSize(WIDTH, HEIGHT);
        setTouchable(Touchable.enabled);
        boolean motion = !UiMotion.reduced();
        sparkle = shapes.circle(16, SPARKLE);

        // Koyu arka plan: arkadaki ekranı karartır ve dokunuşları yakalar.
        Image dim = new Image(shapes.rect(4, 4, DIM));
        dim.setSize(WIDTH, HEIGHT);
        dim.getColor().a = 0f;
        dim.addAction(Actions.alpha(0.82f, 0.3f));
        addActor(dim);

        // Dönen altın ışınlar.
        Image rays = new Image(shapes.sunburst(RAYS_SIZE, RAYS, RAY_COUNT));
        rays.setSize(RAYS_SIZE, RAYS_SIZE);
        rays.setOrigin(Align.center);
        rays.setPosition(CENTER_X, FISH_Y, Align.center);
        rays.getColor().a = 0f;
        rays.setScale(0.3f);
        rays.addAction(Actions.parallel(Actions.fadeIn(0.5f), Actions.scaleTo(1f, 1f, 0.6f, Interpolation.pow2Out)));
        if (motion) {
            rays.addAction(Actions.forever(Actions.rotateBy(-360f, 24f)));
        }
        addActor(rays);

        // Balığın arkasındaki yumuşak parıltı.
        Image glow = new Image(pictures.glow());
        glow.setSize(420f, 420f);
        glow.setOrigin(Align.center);
        glow.setPosition(CENTER_X, FISH_Y, Align.center);
        glow.getColor().a = 0f;
        glow.addAction(Actions.fadeIn(0.6f));
        if (motion) {
            glow.addAction(Actions.forever(Actions.sequence(Actions.scaleTo(1.08f, 1.08f, 1.2f, Interpolation.sine),
                    Actions.scaleTo(0.94f, 0.94f, 1.2f, Interpolation.sine))));
        }
        addActor(glow);

        // Yeni balık: küçükten büyüyerek "pat" diye gelir, sonra hafifçe süzülür.
        FishPicture fish = new FishPicture(shapes, type, FISH_WIDTH, FISH_HEIGHT);
        fish.setOrigin(Align.center);
        fish.setPosition(CENTER_X, FISH_Y, Align.center);
        fish.setScale(0f);
        fish.addAction(Actions.sequence(Actions.delay(0.25f),
                Actions.scaleTo(1f, 1f, 0.7f, Interpolation.swingOut)));
        if (motion) {
            fish.addAction(Actions.delay(0.95f, Actions.forever(Actions.sequence(
                    Actions.moveBy(0f, 10f, 1.1f, Interpolation.sine),
                    Actions.moveBy(0f, -10f, 1.1f, Interpolation.sine)))));
        }
        addActor(fish);

        if (motion) {
            // Her 1,4 saniyede bir balığın etrafından kıvılcımlar saçılır.
            addAction(Actions.delay(0.4f, Actions.forever(Actions.sequence(
                    Actions.run(this::burst), Actions.delay(1.4f)))));
        }

        Label heading = new Label(title, skin, UiSkin.TITLE_LIGHT);
        heading.setAlignment(Align.center);
        heading.setSize(WIDTH, 60f);
        heading.setPosition(0f, 150f);
        heading.getColor().a = 0f;
        heading.addAction(Actions.delay(0.6f, Actions.fadeIn(0.4f)));
        addActor(heading);

        Label line = new Label(subtitle, skin, UiSkin.LIGHT);
        line.setAlignment(Align.center);
        line.setSize(WIDTH, 36f);
        line.setPosition(0f, 110f);
        line.getColor().a = 0f;
        line.addAction(Actions.delay(0.8f, Actions.fadeIn(0.4f)));
        addActor(line);

        TextButton ok = new TextButton(InventoryStrings.GREAT, skin, UiSkin.REWARD);
        ok.setSize(UiConfig.MIN_TOUCH_SIZE * 4, UiConfig.MIN_TOUCH_SIZE * 1.2f);
        ok.setPosition(CENTER_X, 50f, Align.center);
        ok.getColor().a = 0f;
        ok.addAction(Actions.delay(1f, Actions.fadeIn(0.3f)));
        ok.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                clearActions();
                addAction(Actions.sequence(Actions.fadeOut(0.2f), Actions.removeActor(), Actions.run(onClose)));
            }
        });
        addActor(ok);
    }

    /** A random number from {@code from} to {@code to}; only for the look (UI random source). */
    private float between(float from, float to) {
        return from + (float) random.nextDouble() * (to - from);
    }

    /** One round of sparkles flying out from the fish in every direction. */
    private void burst() {
        for (int i = 0; i < SPARKLES; i++) {
            float angle = between(0f, MathUtils.PI2);
            float distance = between(170f, 330f);
            float size = between(6f, 16f);
            Image dot = new Image(sparkle);
            dot.setSize(size, size);
            dot.setOrigin(Align.center);
            dot.setPosition(CENTER_X, FISH_Y, Align.center);
            dot.setTouchable(Touchable.disabled);
            float time = between(0.8f, 1.3f);
            dot.addAction(Actions.sequence(
                    Actions.parallel(
                            Actions.moveBy(MathUtils.cos(angle) * distance, MathUtils.sin(angle) * distance, time,
                                    Interpolation.pow2Out),
                            Actions.fadeOut(time, Interpolation.pow2In),
                            Actions.scaleTo(0.3f, 0.3f, time)),
                    Actions.removeActor()));
            // Kıvılcımlar balığın önünde, yazıların arkasında uçar.
            addActorAt(4, dot);
        }
    }
}
