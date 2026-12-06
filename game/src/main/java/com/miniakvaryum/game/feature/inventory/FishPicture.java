package com.miniakvaryum.game.feature.inventory;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.game.core.ui.FishArt;
import com.miniakvaryum.game.core.ui.FishArt.Part;
import com.miniakvaryum.game.core.ui.ShapeTextures;
import java.util.function.Supplier;

/**
 * A whole fish (tail, body, pectoral fin, head) standing still in a box, for the fish cards of
 * the inventory. It looks like the fish in the aquarium: the pictures of its type ({@link FishArt}).
 *
 * <p>The parts, sizes, offsets and drawing order are the same as in the aquarium's {@code FishActor}
 * and {@code AquariumTextures} and in the profile's {@code FishPortrait}. UI features may not import
 * each other, so the numbers are repeated here: <b>when the fish's anatomy changes there, change it
 * here too.</b>
 */
final class FishPicture extends Group {

    private static final Color BODY = new Color(1.00f, 0.60f, 0.15f, 1f);
    private static final Color HEAD = new Color(0.90f, 0.45f, 0.10f, 1f);
    private static final Color TAIL = new Color(0.95f, 0.50f, 0.10f, 1f);
    private static final Color PECTORAL_FIN = new Color(0.80f, 0.35f, 0.08f, 1f);

    // Parça boyutları (AquariumTextures ile aynı, dünya birimi).
    private static final int BODY_WIDTH = 120;
    private static final int BODY_HEIGHT = 80;
    private static final int HEAD_WIDTH = 54;
    private static final int HEAD_HEIGHT = 56;
    private static final int TAIL_WIDTH = 48;
    private static final int TAIL_HEIGHT = 56;
    private static final int PECTORAL_FIN_WIDTH = 38;
    private static final int PECTORAL_FIN_HEIGHT = 24;

    // Her parçanın merkezinin gövde merkezine uzaklığı (FishActor ile aynı, balık sağa bakıyor).
    private static final float TAIL_OFFSET_X = -62f;
    private static final float PECTORAL_FIN_OFFSET_X = -1f;
    private static final float PECTORAL_FIN_OFFSET_Y = -9f;
    private static final float HEAD_OFFSET_X = 43f;

    // Kuyruk ucundan buruna kadar balığın kapladığı alan, gövde merkezinden ölçülür.
    private static final float BACK_EXTENT = -TAIL_OFFSET_X + TAIL_WIDTH / 2f;
    private static final float FRONT_EXTENT = HEAD_OFFSET_X + HEAD_WIDTH / 2f;
    private static final float FULL_WIDTH = BACK_EXTENT + FRONT_EXTENT;

    /**
     * @param type   the kind of fish to draw
     * @param width  box width; the fish is made as big as fits, never bigger than in the aquarium
     * @param height box height
     */
    FishPicture(ShapeTextures shapes, FishType type, float width, float height) {
        setSize(width, height);
        setTouchable(Touchable.disabled);
        Group fish = new Group();
        // Arkadan öne: gövde kuyruğun eklemini, kafa yüzgecin eklemini örter.
        add(fish, part(shapes, type, Part.TAIL,
                () -> shapes.triangle(TAIL_WIDTH, TAIL_HEIGHT, TAIL, ShapeTextures.Tip.RIGHT)),
                TAIL_OFFSET_X, 0f, TAIL_WIDTH, TAIL_HEIGHT);
        add(fish, part(shapes, type, Part.BODY, () -> shapes.ellipse(BODY_WIDTH, BODY_HEIGHT, BODY)),
                0f, 0f, BODY_WIDTH, BODY_HEIGHT);
        add(fish, part(shapes, type, Part.PECTORAL_FIN,
                () -> shapes.triangle(PECTORAL_FIN_WIDTH, PECTORAL_FIN_HEIGHT, PECTORAL_FIN, ShapeTextures.Tip.LEFT)),
                PECTORAL_FIN_OFFSET_X, PECTORAL_FIN_OFFSET_Y, PECTORAL_FIN_WIDTH, PECTORAL_FIN_HEIGHT);
        add(fish, part(shapes, type, Part.HEAD, () -> shapes.ellipse(HEAD_WIDTH, HEAD_HEIGHT, HEAD)),
                HEAD_OFFSET_X, 0f, HEAD_WIDTH, HEAD_HEIGHT);
        // Kutuya sığacak kadar küçült; akvaryumdakinden büyük olmasın.
        float scale = Math.min(1f, Math.min(width / FULL_WIDTH, height / BODY_HEIGHT));
        fish.setScale(scale);
        // Kuyruk burundan uzun, bu yüzden gövde merkezi kutu merkezinin biraz sağında durur.
        fish.setPosition(width / 2f + (BACK_EXTENT - FRONT_EXTENT) * scale / 2f, height / 2f);
        addActor(fish);
    }

    /** One part of the type, the default type's where it has none, the placeholder without any file. */
    private static Texture part(ShapeTextures shapes, FishType type, Part part, Supplier<Texture> placeholder) {
        return FishArt.loadSmooth(shapes, type.name(), FishType.DEFAULT.name(), part, placeholder);
    }

    /** Adds a part so that its center sits at the given offset from the body center. */
    private static void add(Group fish, Texture texture, float offsetX, float offsetY, float w, float h) {
        Image image = new Image(texture);
        image.setBounds(offsetX - w / 2f, offsetY - h / 2f, w, h);
        fish.addActor(image);
    }
}
