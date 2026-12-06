package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.fish.ActionType;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishState;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.mood.api.Mood;
import com.miniakvaryum.game.core.ui.FishHeads;
import java.util.Optional;
import java.util.function.Function;

/**
 * Draws one fish. The actor never decides anything: every frame it copies position and facing
 * from the domain object and draws.
 *
 * <p>The actor is a group whose own position is the <b>center of the body</b>. All parts are
 * placed relative to that center for a fish facing right. Turning the fish is then one line:
 * {@code setScaleX(facing)} mirrors the whole group around its origin, and no offset has to be
 * recalculated.
 *
 * <p>The fish is bigger at a higher level (1.0, 1.2, 1.4) and grows smoothly when it levels up.
 * Its colors show its mood: full when happy, a little paler when normal, pale when unhappy.
 *
 * <p>The fish has four parts, added back to front: tail, body, pectoral fin, head. The tail is drawn
 * behind the body: its joint (the right edge, which is also its pivot) is tucked under the body's rear
 * end, so the body hides the joint while the tail changes shape.
 * <ul>
 *   <li>The tail beats sideways. The game is a side view, so this is shown by shortening the
 *       tail horizontally around its joint with the body (see {@code FishAnimationMath}).</li>
 *   <li>The pectoral fin sits behind the head, below the middle line, and swings around the
 *       point where it joins the body.</li>
 * </ul>
 * Both are driven by one swim phase, and its speed depends on the fish's current action.
 *
 * <p>The whole fish tilts toward the direction it swims (up to 25 degrees, eased, so it never snaps). The tilt is
 * the rotation of this group around the body center, so head, tail and fin move rigidly with the body. Because the
 * group is mirrored by {@code setScaleX(facing)} <i>before</i> it is rotated, the rotation must be multiplied by the
 * facing: counter-clockwise lifts the front of a fish facing right, but lowers the front of a fish facing left.
 *
 * <p>The head turns around the neck (the middle of its left edge) to look at what the fish pays attention
 * to: the pellet it is eating or has noticed ({@code FishState.attentionTarget()}). With nothing to look at,
 * an idle fish sways its head slowly as if looking around, and a swimming fish keeps it straight. The
 * angle is computed in the fish's own frame, so it is correct for a fish facing left as well.
 */
final class FishActor extends Group {

    // Offset of each part's center from the body center (fish facing right), in world units.
    private static final float TAIL_OFFSET_X = -62f;
    private static final float TAIL_OFFSET_Y = 0f;
    // The fin joins the body at (18, -9), right at the head's gill-cover edge. Its pivot is the middle of its
    // right edge, so its center is half a fin width (19) to the left of that point.
    private static final float PECTORAL_FIN_OFFSET_X = -1f;
    private static final float PECTORAL_FIN_OFFSET_Y = -9f;
    // The head canvas spans x = +16 .. +70 (54 wide); its top and bottom edges join the body outline at x = +22.
    private static final float HEAD_OFFSET_X = 43f;
    private static final float HEAD_OFFSET_Y = 0f;

    // Pivot (origin of rotation and scaling) inside the part, measured from the part's lower-left corner.
    private static final float TAIL_PIVOT_X = AquariumTextures.TAIL_WIDTH; // front edge, where the tail joins the body
    private static final float TAIL_PIVOT_Y = AquariumTextures.TAIL_HEIGHT / 2f;
    private static final float PECTORAL_FIN_PIVOT_X = AquariumTextures.PECTORAL_FIN_WIDTH; // edge next to the head
    private static final float PECTORAL_FIN_PIVOT_Y = AquariumTextures.PECTORAL_FIN_HEIGHT / 2f;
    private static final float HEAD_PIVOT_X = 0f; // the neck: the middle of the head's LEFT edge
    private static final float HEAD_PIVOT_Y = AquariumTextures.HEAD_HEIGHT / 2f;

    /** How fast the head follows its target; the remaining angle shrinks by a factor e every 1/rate seconds. */
    private static final float HEAD_TURN_RATE_PER_SECOND = 8f;

    /** How fast the body tilts; slower than the head, so the body feels heavier and the movement fluid. */
    private static final float BODY_PITCH_RATE_PER_SECOND = 5f;

    // Box around all parts (also with swinging tail and fin), centered on the body, in world units,
    // and how many pixels per unit the off-screen picture of a pale fish has (sharp when the
    // window is bigger than the 1280 x 720 world).
    private static final float BOX_WIDTH = 200f;
    private static final float BOX_HEIGHT = 120f;
    private static final float BUFFER_RESOLUTION = 2f;
    private static final Matrix4 IDENTITY = new Matrix4();

    private static FrameBuffer sharedFadeBuffer;

    private final Matrix4 scratchProjection = new Matrix4();
    private final Matrix4 scratchTransform = new Matrix4();
    private final Matrix4 bufferProjection = new Matrix4();
    private final Color scratchColor = new Color();

    private final FishEntity fish;
    /** Where other features find this fish's head (accessories, D-108). */
    private final FishHeads heads;
    private final Affine2 headToWorld = new Affine2();
    private final Affine2 headToFish = new Affine2();
    private final AquariumWorld world;
    private final Function<String, Mood> moods;
    private final AquariumTextures textures;
    private final Image tail;
    private final Image body;
    private final Image pectoralFin;
    private final Image head;
    /** The type whose pictures are shown; the parts are swapped when the fish's type changes. */
    private FishType shownType;

    /** Position in the swim cycle in radians, between 0 and 2 PI. */
    private float swimPhase;

    /** Position in the idle "looking around" sway in radians; starts differently for every fish. */
    private float lookPhase;

    /** The head's current angle in degrees relative to the body (smoothed), positive = front of the head up. */
    private float headAngleDeg;

    /** The whole fish's current tilt in degrees (smoothed), positive = front of the fish up. */
    private float bodyPitchDeg;

    /** Drawn size; follows the level slowly (see {@link FishAnimationMath#growToward}). */
    private float size;
    /** Color strength; follows the mood slowly (see {@link FishAnimationMath#fadeToward}). */
    private float colorAlpha;

    /**
     * @param moods mood of a fish by id; the aquarium passes "always happy" when the mood
     *              feature is not installed
     */
    FishActor(FishEntity fish, AquariumWorld world, Function<String, Mood> moods, AquariumTextures textures,
            FishHeads heads) {
        this.fish = fish;
        this.heads = heads;
        this.world = world;
        this.moods = moods;
        // A fish starts at the size of its level and the colors of its mood; only changes while
        // watching are animated.
        this.size = FishAnimationMath.levelScale(world.levelOf(fish));
        this.colorAlpha = FishAnimationMath.moodAlpha(moods.apply(fish.id()));

        this.textures = textures;
        this.shownType = fish.fishType();
        AquariumTextures.FishParts parts = textures.fishParts(shownType);
        tail = new Image(parts.tail());
        body = new Image(parts.body());
        pectoralFin = new Image(parts.pectoralFin());
        head = new Image(parts.head());
        lookPhase = FishAnimationMath.phaseFromId(fish.id());

        // The size is fixed in world units, whatever the pixel size of the image file is.
        tail.setSize(AquariumTextures.TAIL_WIDTH, AquariumTextures.TAIL_HEIGHT);
        body.setSize(AquariumTextures.BODY_WIDTH, AquariumTextures.BODY_HEIGHT);
        pectoralFin.setSize(AquariumTextures.PECTORAL_FIN_WIDTH, AquariumTextures.PECTORAL_FIN_HEIGHT);
        head.setSize(AquariumTextures.HEAD_WIDTH, AquariumTextures.HEAD_HEIGHT);

        // Order of addActor is the drawing order, back to front. The tail goes BEFORE the body, so the body
        // covers the tail's joint.
        addCentered(tail, TAIL_OFFSET_X, TAIL_OFFSET_Y);
        addCentered(body, 0, 0);
        addCentered(pectoralFin, PECTORAL_FIN_OFFSET_X, PECTORAL_FIN_OFFSET_Y);
        // Between the body and the head: things other features put around the neck (D-108), e.g. a scarf.
        addActor(new UnderHeadSlot());
        addCentered(head, HEAD_OFFSET_X, HEAD_OFFSET_Y);

        tail.setOrigin(TAIL_PIVOT_X, TAIL_PIVOT_Y);
        pectoralFin.setOrigin(PECTORAL_FIN_PIVOT_X, PECTORAL_FIN_PIVOT_Y);
        head.setOrigin(HEAD_PIVOT_X, HEAD_PIVOT_Y);

        syncWithDomain();
    }

    /** Adds a part so that its center sits at the given offset from the body center. */
    private void addCentered(Image part, float offsetX, float offsetY) {
        part.setPosition(offsetX - part.getWidth() / 2, offsetY - part.getHeight() / 2);
        addActor(part);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        size = FishAnimationMath.growToward(size, FishAnimationMath.levelScale(world.levelOf(fish)), delta);
        colorAlpha = FishAnimationMath.fadeToward(colorAlpha,
                FishAnimationMath.moodAlpha(moods.apply(fish.id())), delta);
        showType();
        syncWithDomain();
        animate(delta);
        publishHead();
    }

    /**
     * Tells {@link FishHeads} where the head is now: the group's transform (position, tilt, size and
     * mirroring around the body center) followed by the head's own (its place and its turn around the
     * neck). The result maps head coordinates into the coordinates of this fish's parent, the world layer.
     */
    private void publishHead() {
        headToWorld.setToTrnRotScl(getX(), getY(), getRotation(), getScaleX(), getScaleY())
                .mul(headToFish());
        heads.update(fish.id(), headToWorld);
    }

    /** Head coordinates into this fish's own coordinates: the head's place and its turn around the neck. */
    private Affine2 headToFish() {
        return headToFish.setToTranslation(head.getX() + head.getOriginX(), head.getY() + head.getOriginY())
                .rotate(head.getRotation())
                .translate(-head.getOriginX(), -head.getOriginY());
    }

    /**
     * The place in the drawing order between the body and the head. It draws nothing itself; it lets
     * {@link FishHeads#underHead()} draw there, in this fish's coordinates, so those things also fade
     * with the fish's mood.
     */
    private final class UnderHeadSlot extends Actor {

        @Override
        public void draw(Batch batch, float parentAlpha) {
            heads.underHead().draw(batch, fish.id(), headToFish(), parentAlpha);
        }
    }

    /** Swaps the pictures when the fish became another type (D-102); size and joints stay. */
    private void showType() {
        if (fish.fishType() == shownType) {
            return;
        }
        shownType = fish.fishType();
        AquariumTextures.FishParts parts = textures.fishParts(shownType);
        tail.setDrawable(new TextureRegionDrawable(parts.tail()));
        body.setDrawable(new TextureRegionDrawable(parts.body()));
        pectoralFin.setDrawable(new TextureRegionDrawable(parts.pectoralFin()));
        head.setDrawable(new TextureRegionDrawable(parts.head()));
    }

    private void syncWithDomain() {
        Vec2 position = fish.state().position();
        setPosition((float) position.x(), (float) position.y());
        // Facing (+1 or -1) mirrors the group around its origin (the body center); size grows it
        // around the same point, so position and pivots stay right.
        setScale(fish.state().facing() * size, size);
    }

    /**
     * Draws the parts. A fully colored fish draws them directly. A paler fish is first drawn
     * opaque into an off-screen picture and that picture is then drawn faded, so the fish fades
     * as one piece: fading each part on its own would let the head and fin show through the body.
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
        tail.setScaleX(FishAnimationMath.tailScaleX(swimPhase));
        pectoralFin.setRotation(FishAnimationMath.pectoralFinAngleDeg(swimPhase));
        animateBodyPitch(delta);
        animateHead(delta);
    }

    private void animateBodyPitch(float delta) {
        FishState state = fish.state();
        float desired = FishAnimationMath.bodyPitchToward(state.facing(), state.velocity().x(), state.velocity().y());
        bodyPitchDeg = FishAnimationMath.approach(bodyPitchDeg, desired, BODY_PITCH_RATE_PER_SECOND, delta);
        // The group is mirrored before it is rotated, so a fish facing left needs the opposite sign.
        setRotation(bodyPitchDeg * state.facing());
    }

    private void animateHead(float delta) {
        lookPhase = FishAnimationMath.advancePhase(lookPhase, FishAnimationMath.IDLE_SWAY_HZ, delta);
        headAngleDeg = FishAnimationMath.approach(headAngleDeg, desiredHeadAngleDeg(), HEAD_TURN_RATE_PER_SECOND, delta);
        head.setRotation(headAngleDeg);
    }

    /** What angle the head should have right now: toward the target, a sway while idle, or straight. */
    private float desiredHeadAngleDeg() {
        FishState state = fish.state();
        Optional<Vec2> target = state.attentionTarget();
        if (target.isPresent()) {
            Vec2 from = state.position();
            return FishAnimationMath.headTurnToward(state.facing(), bodyPitchDeg, from.x(), from.y(),
                    target.get().x(), target.get().y());
        }
        if (state.action() == ActionType.IDLE) {
            return FishAnimationMath.idleHeadSwayDeg(lookPhase);
        }
        return 0f;
    }
}
