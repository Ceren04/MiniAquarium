package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishState;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.mood.api.Mood;
import java.util.function.Function;

/**
 * Draws one fish. The actor never decides anything: every frame it copies position and facing
 * from the domain object and draws.
 *
 * <p>The fish is one finished picture, its fish model, chosen by the fish's {@code fishType} (D-093,
 * {@link FishModels}); a fish that gets another type shows the new picture at once. The actor is a
 * group whose own position is the <b>center of the picture</b>, so turning the fish is one line:
 * {@code setScaleX(facing)} mirrors it around that point.
 *
 * <p>The fish is bigger at a higher level (1.0, 1.2, 1.4) and grows smoothly when it levels up.
 * Its colors show its mood: full when happy, a little paler when normal, pale when unhappy.
 *
 * <p>Swimming: the picture wobbles a little around its center (a small turn and a gentle squash and
 * stretch), faster when the fish dashes and slowly when it idles, and the whole fish tilts toward the
 * direction it swims (up to 25 degrees, eased). Because the group is mirrored by {@code setScaleX(facing)}
 * <i>before</i> it is rotated, the tilt is multiplied by the facing.
 */
final class FishActor extends Group {

    /** How fast the body tilts; the remaining angle shrinks by a factor e every 1/rate seconds. */
    private static final float BODY_PITCH_RATE_PER_SECOND = 5f;

    // Box around the picture (also while it wobbles), centered on it, in world units, and how many
    // pixels per unit the off-screen picture of a pale fish has (sharp when the window is bigger
    // than the 1280 x 720 world).
    private static final float BOX_WIDTH = 200f;
    private static final float BOX_HEIGHT = 140f;
    private static final float BUFFER_RESOLUTION = 2f;
    private static final Matrix4 IDENTITY = new Matrix4();

    private static FrameBuffer sharedFadeBuffer;

    private final Matrix4 scratchProjection = new Matrix4();
    private final Matrix4 scratchTransform = new Matrix4();
    private final Matrix4 bufferProjection = new Matrix4();
    private final Color scratchColor = new Color();

    private final FishEntity fish;
    private final AquariumWorld world;
    private final Function<String, Mood> moods;
    private final AquariumTextures textures;
    private final Image model;
    /** The type whose picture is shown now. */
    private int shownType;

    /** Position in the swim cycle in radians, between 0 and 2 PI; starts differently for every fish. */
    private float swimPhase;

    /** The whole fish's current tilt in degrees (smoothed), positive = front of the fish up. */
    private float bodyPitchDeg;

    /** Drawn size factor of the level (1.0, 1.2, 1.4), changes smoothly. */
    private float size;

    /** How much of its color the fish shows (mood), changes smoothly. */
    private float colorAlpha;

    /**
     * @param moods mood of a fish by id; the aquarium passes "always happy" when the mood
     *              feature is not installed
     */
    FishActor(FishEntity fish, AquariumWorld world, Function<String, Mood> moods, AquariumTextures textures) {
        this.fish = fish;
        this.world = world;
        this.moods = moods;
        this.textures = textures;
        // A fish starts at the size of its level and the colors of its mood; only changes while
        // watching are animated.
        this.size = FishAnimationMath.levelScale(world.levelOf(fish));
        this.colorAlpha = FishAnimationMath.moodAlpha(moods.apply(fish.id()));
        this.swimPhase = FishAnimationMath.phaseFromId(fish.id());

        model = new Image();
        addActor(model);
        showModel(fish.fishType());
        syncWithDomain();
    }

    /** Shows the picture of a type, fitted into the fish box and centered on the actor's position. */
    private void showModel(int type) {
        shownType = type;
        Texture picture = textures.model(type);
        model.setDrawable(new TextureRegionDrawable(picture));
        FishModels.Size fitted = FishModels.fit(picture.getWidth(), picture.getHeight());
        model.setSize(fitted.width(), fitted.height());
        model.setPosition(-fitted.width() / 2, -fitted.height() / 2);
        model.setOrigin(fitted.width() / 2, fitted.height() / 2);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (fish.fishType() != shownType) {
            showModel(fish.fishType());
        }
        size = FishAnimationMath.growToward(size, FishAnimationMath.levelScale(world.levelOf(fish)), delta);
        colorAlpha = FishAnimationMath.fadeToward(colorAlpha,
                FishAnimationMath.moodAlpha(moods.apply(fish.id())), delta);
        syncWithDomain();
        animate(delta);
    }

    private void syncWithDomain() {
        Vec2 position = fish.state().position();
        setPosition((float) position.x(), (float) position.y());
        // Facing (+1 or -1) mirrors the group around its origin (the picture's center); size grows it
        // around the same point.
        setScale(fish.state().facing() * size, size);
    }

    /**
     * Draws the fish. A fully colored fish draws its picture directly. A paler fish is first drawn
     * opaque into an off-screen picture and that picture is then drawn faded, so the fish fades as one
     * piece, with its wobble and tilt.
     *
     * <p>When this is called, the batch already uses this fish's own coordinates (position,
     * size and mirroring), so the picture is simply drawn over the fish's box.
     */
    @Override
    protected void drawChildren(Batch batch, float parentAlpha) {
        if (colorAlpha >= 1f || getStage() == null) {
            super.drawChildren(batch, parentAlpha);
            return;
        }
        FrameBuffer buffer = fadeBuffer();
        Matrix4 projection = scratchProjection.set(batch.getProjectionMatrix());
        Matrix4 transform = scratchTransform.set(batch.getTransformMatrix());
        Color color = scratchColor.set(batch.getColor());

        // 1. The fish, fully opaque, into the off-screen picture (its box is centered on the body).
        batch.flush();
        buffer.begin();
        Gdx.gl.glClearColor(0, 0, 0, 0);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(bufferProjection.setToOrtho2D(-BOX_WIDTH / 2, -BOX_HEIGHT / 2, BOX_WIDTH, BOX_HEIGHT));
        batch.setTransformMatrix(IDENTITY);
        // Keep the alpha of soft edges right inside the picture (premultiplied result).
        batch.setBlendFunctionSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, GL20.GL_ONE,
                GL20.GL_ONE_MINUS_SRC_ALPHA);
        super.drawChildren(batch, 1f);
        batch.flush();
        buffer.end();
        getStage().getViewport().apply();

        // 2. The picture over the fish's box, faded as one piece (premultiplied alpha).
        batch.setProjectionMatrix(projection);
        batch.setTransformMatrix(transform);
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        float alpha = parentAlpha * colorAlpha;
        batch.setColor(alpha, alpha, alpha, alpha);
        Texture picture = buffer.getColorBufferTexture();
        batch.draw(picture, -BOX_WIDTH / 2, -BOX_HEIGHT / 2, BOX_WIDTH, BOX_HEIGHT,
                0, 0, picture.getWidth(), picture.getHeight(), false, true);
        batch.flush();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(color);
    }

    /**
     * One off-screen picture shared by all fish: each fish fills it and draws it out right away,
     * so they never need it at the same time. It lives as long as the window (a few hundred KB).
     */
    private static FrameBuffer fadeBuffer() {
        if (sharedFadeBuffer == null) {
            sharedFadeBuffer = new FrameBuffer(Pixmap.Format.RGBA8888,
                    (int) (BOX_WIDTH * BUFFER_RESOLUTION), (int) (BOX_HEIGHT * BUFFER_RESOLUTION), false);
            sharedFadeBuffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear,
                    Texture.TextureFilter.Linear);
        }
        return sharedFadeBuffer;
    }

    private void animate(float delta) {
        float frequencyHz = FishAnimationMath.swimFrequencyHz(fish.state().action());
        swimPhase = FishAnimationMath.advancePhase(swimPhase, frequencyHz, delta);
        model.setRotation(FishAnimationMath.modelWobbleDeg(swimPhase));
        float stretch = FishAnimationMath.modelStretch(swimPhase);
        model.setScale(stretch, 2f - stretch);

        FishState state = fish.state();
        float desired = FishAnimationMath.bodyPitchToward(state.facing(), state.velocity().x(), state.velocity().y());
        bodyPitchDeg = FishAnimationMath.approach(bodyPitchDeg, desired, BODY_PITCH_RATE_PER_SECOND, delta);
        // The group is mirrored before it is rotated, so a fish facing left needs the opposite sign.
        setRotation(bodyPitchDeg * state.facing());
    }
}
