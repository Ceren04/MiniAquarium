package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Affine2;
import java.util.HashMap;
import java.util.Map;

/**
 * Where the head of every swimming fish is right now, so other features can attach things to it
 * (D-108), for example the accessories of the inventory. The aquarium writes it every frame; the
 * readers draw in the world's coordinates.
 *
 * <p>A head's transform maps the head's own coordinates (0, 0 = the lower-left corner of the head
 * picture of a fish facing right, 54 x 56 world units) into world coordinates. It already contains
 * the fish's position, size, mirroring, body tilt and head turn, so a thing drawn with it moves,
 * turns and flips with the head. The core does not know domain features, so a fish is given by its id.
 *
 * <p>Things drawn this way lie over the whole fish. A thing that belongs <i>between</i> the body and the
 * head (a scarf around the neck) is drawn by the fish itself, at that place in its drawing order, through
 * the one {@link UnderHead} drawer set here.
 */
public final class FishHeads {

    /** Draws things of one fish under its head and over its body. */
    @FunctionalInterface
    public interface UnderHead {

        /**
         * Called by the fish while it draws, after the body and the pectoral fin and before the head.
         *
         * @param headToFish maps head coordinates into the fish's own coordinates; the batch already
         *                   draws in the fish's coordinates
         */
        void draw(Batch batch, String fishId, Affine2 headToFish, float parentAlpha);
    }

    private static final UnderHead NOTHING = (batch, fishId, headToFish, parentAlpha) -> { };

    private final Map<String, Affine2> heads = new HashMap<>();
    private UnderHead underHead = NOTHING;

    /** Stores the head of a fish for this frame (a copy is kept). */
    public void update(String fishId, Affine2 headToWorld) {
        heads.computeIfAbsent(fishId, id -> new Affine2()).set(headToWorld);
    }

    /** Forgets a fish that no longer swims. */
    public void remove(String fishId) {
        heads.remove(fishId);
    }

    /** Sets what is drawn under the heads of the fish (one drawer for the whole aquarium). */
    public void setUnderHead(UnderHead drawer) {
        underHead = drawer == null ? NOTHING : drawer;
    }

    /** What is drawn under the heads of the fish; never null. */
    public UnderHead underHead() {
        return underHead;
    }

    /** The head of a swimming fish, or null if the aquarium does not draw it (resting, or not yet drawn). */
    public Affine2 headOf(String fishId) {
        return heads.get(fishId);
    }
}
