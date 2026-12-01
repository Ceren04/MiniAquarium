package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.fish.ActionType;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishState;
import java.util.Optional;

/**
 * Draws one fish. The actor never decides anything: every frame it copies position and facing
 * from the domain object and draws.
 *
 * <p>The actor is a group whose own position is the <b>center of the body</b>. All parts are
 * placed relative to that center for a fish facing right. Turning the fish is then one line:
 * {@code setScaleX(facing)} mirrors the whole group around its origin, and no offset has to be
 * recalculated.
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

    private final FishEntity fish;
    private final Image tail;
    private final Image pectoralFin;
    private final Image head;

    /** Position in the swim cycle in radians, between 0 and 2 PI. */
    private float swimPhase;

    /** Position in the idle "looking around" sway in radians; starts differently for every fish. */
    private float lookPhase;

    /** The head's current angle in degrees relative to the body (smoothed), positive = front of the head up. */
    private float headAngleDeg;

    /** The whole fish's current tilt in degrees (smoothed), positive = front of the fish up. */
    private float bodyPitchDeg;

    FishActor(FishEntity fish, AquariumTextures textures) {
        this.fish = fish;

        tail = new Image(textures.tail);
        Image body = new Image(textures.body);
        pectoralFin = new Image(textures.pectoralFin);
        head = new Image(textures.head);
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
        syncWithDomain();
        animate(delta);
    }

    private void syncWithDomain() {
        Vec2 position = fish.state().position();
        setPosition((float) position.x(), (float) position.y());
        // +1 or -1: mirrors the group around its origin (the body center).
        setScaleX(fish.state().facing());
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
