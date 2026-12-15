package com.miniakvaryum.game.feature.profile;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.game.core.ui.AccessorySpots;
import com.miniakvaryum.game.core.ui.FishArt.Part;
import com.miniakvaryum.game.core.ui.FishArt;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import java.util.function.Supplier;

/**
 * A fish drawn like the fish in the aquarium, for the profile. With {@code swim} it swims slowly
 * from side to side inside its box and turns at the edges; otherwise it stays still (the small
 * fish in the choice strip).
 *
 * <p>The parts, their sizes, offsets and drawing order are the same as in the aquarium's
 * {@code FishActor} and {@code AquariumTextures} (tail, body, pectoral fin, head; sizes in world
 * units, offsets from the body center, fish facing right). UI features may not import each other,
 * so the numbers are repeated here: <b>when the fish's anatomy changes there, change it here too.</b>
 *
 * <p>A worn accessory is drawn on the head at the same spot as in the aquarium ({@link AccessorySpots},
 * D-111); the scarf between the body and the head, everything else over the head.
 */
final class FishPortrait extends Group {

    private static final Color BODY = new Color(1.00f, 0.60f, 0.15f, 1f);
    private static final Color HEAD = new Color(0.90f, 0.45f, 0.10f, 1f);
    private static final Color TAIL = new Color(0.95f, 0.50f, 0.10f, 1f);
    private static final Color PECTORAL_FIN = new Color(0.80f, 0.35f, 0.08f, 1f);

    // Part sizes (AquariumTextures).
    private static final int BODY_WIDTH = 120;
    private static final int BODY_HEIGHT = 80;
    private static final int HEAD_WIDTH = 54;
    private static final int HEAD_HEIGHT = 56;
    private static final int TAIL_WIDTH = 48;
    private static final int TAIL_HEIGHT = 56;
    private static final int PECTORAL_FIN_WIDTH = 38;
    private static final int PECTORAL_FIN_HEIGHT = 24;

    // Offset of each part's center from the body center (FishActor).
    private static final float TAIL_OFFSET_X = -62f;
    private static final float PECTORAL_FIN_OFFSET_X = -1f;
    private static final float PECTORAL_FIN_OFFSET_Y = -9f;
    private static final float HEAD_OFFSET_X = 43f;

    /** From the tail tip to the snout: the width the fish needs, measured from the body center. */
    private static final float BACK_EXTENT = -TAIL_OFFSET_X + TAIL_WIDTH / 2f;
    private static final float FRONT_EXTENT = HEAD_OFFSET_X + HEAD_WIDTH / 2f;
    private float speed = 40f;
    private float bob = 6f;
    private float edge = 10f;
    private static final int ACCESSORY_PLACEHOLDER = 32;

    /** The fish; its own (0, 0) is the body center, so mirroring it never moves it. */
    private final Group fish = new Group();
    private final boolean swim;
    private final float scale;
    private float time;
    private int direction = 1;

    /**
     * @param width  box width
     * @param height box height
     * @param type   the kind of fish to draw (its pictures, see {@link FishArt})
     * @param scale  size of the fish (1 = as in the aquarium)
     * @param swim   true: moves; false: stands in the middle
     */
    FishPortrait(ShapeTextures shapes, FishType type, float width, float height, float scale, boolean swim) {
        this(shapes, type, null, width, height, scale, swim);
    }

    /**
     * @param accessory the accessory the fish wears (an item id such as {@code "acc.hat"}), or null
     */
    FishPortrait(ShapeTextures shapes, FishType type, String accessory, float width, float height, float scale,
            boolean swim) {
        this.swim = swim;
        this.scale = scale;
        setSize(width, height);
        setTouchable(Touchable.disabled);
        // Back to front, as in the aquarium: the body covers the tail's joint, the head covers the fin's.
        add(part(shapes, type, Part.TAIL, () -> shapes.triangle(TAIL_WIDTH, TAIL_HEIGHT, TAIL, ShapeTextures.Tip.RIGHT)),
                TAIL_OFFSET_X, 0f, TAIL_WIDTH, TAIL_HEIGHT);
        add(part(shapes, type, Part.BODY, () -> shapes.ellipse(BODY_WIDTH, BODY_HEIGHT, BODY)),
                0f, 0f, BODY_WIDTH, BODY_HEIGHT);
        add(part(shapes, type, Part.PECTORAL_FIN,
                () -> shapes.triangle(PECTORAL_FIN_WIDTH, PECTORAL_FIN_HEIGHT, PECTORAL_FIN, ShapeTextures.Tip.LEFT)),
                PECTORAL_FIN_OFFSET_X, PECTORAL_FIN_OFFSET_Y, PECTORAL_FIN_WIDTH, PECTORAL_FIN_HEIGHT);
        if (accessory != null && AccessorySpots.underHead(accessory)) {
            addAccessory(shapes, accessory);
        }
        add(part(shapes, type, Part.HEAD, () -> shapes.ellipse(HEAD_WIDTH, HEAD_HEIGHT, HEAD)),
                HEAD_OFFSET_X, 0f, HEAD_WIDTH, HEAD_HEIGHT);
        if (accessory != null && !AccessorySpots.underHead(accessory)) {
            addAccessory(shapes, accessory);
        }
        fish.setScale(scale);
        // The tail is longer than the snout, so the body center sits a little right of the box center.
        fish.setPosition(width / 2f + (BACK_EXTENT - FRONT_EXTENT) * scale / 2f, height / 2f);
        addActor(fish);
    }

    /** Slower and closer to the edges, for a fish in a small bowl. */
    FishPortrait gently(float newSpeed, float newBob, float newEdge) {
        speed = newSpeed;
        bob = newBob;
        edge = newEdge;
        return this;
    }

    /**
     * Starts the fish somewhere else than in the middle, so fish next to each other do not swim
     * in step (D-134): {@code seed} picks the place, the direction, the bobbing and a slightly
     * different speed; the same seed always gives the same start.
     */
    FishPortrait outOfStep(int seed) {
        int mixed = seed * 0x9E3779B9;
        float share = ((mixed >>> 8) & 0xFF) / 255f;
        float reach = Math.max(FRONT_EXTENT, BACK_EXTENT) * scale + edge;
        float room = Math.max(0f, getWidth() - 2f * reach);
        fish.setX(reach + room * share);
        direction = (mixed & 1) == 0 ? 1 : -1;
        fish.setScaleX(direction * scale);
        time = ((mixed >>> 16) & 0xFF) / 255f * MathUtils.PI2;
        speed *= 0.75f + 0.5f * (((mixed >>> 24) & 0xFF) / 255f);
        return this;
    }

    /** The middle of the fish's body, in this portrait's coordinates. */
    float fishX() {
        return fish.getX();
    }

    float fishY() {
        return fish.getY();
    }

    /** Whether a point (in this portrait's coordinates) lies on the fish, with a little room around it. */
    boolean hits(float x, float y) {
        float reach = Math.max(FRONT_EXTENT, BACK_EXTENT) * scale + edge;
        float half = (BODY_HEIGHT / 2f) * scale + edge * 2f;
        return Math.abs(x - fish.getX()) <= reach && Math.abs(y - fish.getY()) <= half;
    }

    /** One part of the type, the default type's where it has none, the placeholder without any file. */
    private static Texture part(ShapeTextures shapes, FishType type, Part part, Supplier<Texture> placeholder) {
        return FishArt.load(shapes, type.name(), FishType.DEFAULT.name(), part, placeholder);
    }

    /**
     * The accessory's square with its bottom middle at its spot in head coordinates; the head's
     * lower-left corner is at (HEAD_OFFSET_X - HEAD_WIDTH / 2, -HEAD_HEIGHT / 2) from the body center.
     */
    private void addAccessory(ShapeTextures shapes, String accessory) {
        AccessorySpots.Spot spot = AccessorySpots.spotOf(accessory);
        Texture picture = shapes.smoothFileOr(AccessorySpots.picturePath(accessory),
                () -> shapes.circle(ACCESSORY_PLACEHOLDER, Color.LIGHT_GRAY));
        Image image = new Image(picture);
        float headLeft = HEAD_OFFSET_X - HEAD_WIDTH / 2f;
        float headBottom = -HEAD_HEIGHT / 2f;
        image.setBounds(headLeft + spot.x() - spot.width() / 2f, headBottom + spot.bottom(), spot.width(), spot.width());
        fish.addActor(image);
    }

    /** Adds a part so that its center sits at the given offset from the body center. */
    private void add(Texture texture, float offsetX, float offsetY, float w, float h) {
        Image image = new Image(texture);
        image.setBounds(offsetX - w / 2f, offsetY - h / 2f, w, h);
        fish.addActor(image);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (!swim) {
            return;
        }
        time += delta;
        float x = fish.getX() + direction * speed * delta;
        // Turn when the longer half of the fish (the tail side) would touch the edge, so neither
        // the snout nor the tail ever leaves the box, also right after the turn.
        float reach = Math.max(FRONT_EXTENT, BACK_EXTENT) * scale;
        if (x + reach > getWidth() - edge) {
            direction = -1;
        } else if (x - reach < edge) {
            direction = 1;
        }
        fish.setX(x);
        fish.setY(getHeight() / 2f + MathUtils.sin(time * 2f) * bob);
        fish.setScaleX(direction * scale);
    }
}
