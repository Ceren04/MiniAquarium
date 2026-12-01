package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodField;
import com.miniakvaryum.domain.feature.aquarium.api.food.Pellet;

/**
 * Draws all pellets that are in the water. Pellets appear and disappear all the time, so
 * instead of one actor per pellet this single actor draws whatever the domain lists right now.
 *
 * <p>Every pellet wears one of several pictures (see {@link PelletVariants}). The pictures have different shapes, so
 * each is drawn at its own size, centered on the pellet's position, which keeps the eating logic (distance to the
 * pellet center) unchanged.
 *
 * <p>While it sinks, a pellet sways, wobbles and tumbles (see {@link PelletMotion}). That is drawing only: the
 * domain position stays the straight sinking line.
 */
final class PelletLayer extends Actor {

    /** The pellet files are exported at 2x, so two image pixels make one world unit. */
    private static final float PIXELS_PER_UNIT = 2f;

    private final FoodField field;
    private final Texture[] variants;

    PelletLayer(FoodField field, Texture[] variants) {
        this.field = field;
        this.variants = variants.clone();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        batch.setColor(1, 1, 1, parentAlpha);
        for (Pellet pellet : field.pellets()) {
            Texture texture = variants[PelletVariants.indexFor(pellet.id(), variants.length)];
            float width = texture.getWidth() / PIXELS_PER_UNIT;
            float height = texture.getHeight() / PIXELS_PER_UNIT;
            Vec2 position = pellet.position();
            float x = (float) position.x() + PelletMotion.offsetX(pellet.id(), pellet.ageS(), pellet.claimAgeS());
            float y = (float) position.y() + PelletMotion.offsetY(pellet.id(), pellet.ageS(), pellet.claimAgeS());
            float rotation = PelletMotion.rotationDeg(pellet.id(), pellet.ageS(), pellet.claimAgeS());
            // Rotates around the picture's center, which is the pellet's position.
            batch.draw(texture, x - width / 2f, y - height / 2f, width / 2f, height / 2f, width, height,
                    1f, 1f, rotation, 0, 0, texture.getWidth(), texture.getHeight(), false, false);
        }
    }
}
