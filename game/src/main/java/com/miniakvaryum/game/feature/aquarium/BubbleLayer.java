package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the bubbles and keeps them alive: every frame it lets the fish blow bubbles and moves all bubbles up.
 * The rules are in {@link BubbleField} and {@link FishBubbleEmitter}; this class only connects them to libGDX.
 */
final class BubbleLayer extends Actor {

    /** The bubble files are exported at 2x, so two image pixels make one world unit. */
    private static final float PIXELS_PER_UNIT = 2f;

    /** Longest time step, so a hiccup cannot make the bubbles jump. */
    private static final float MAX_STEP_SECONDS = 1f / 15f;

    private final BubbleField field;
    private final FishBubbleEmitter emitter;
    private final List<FishEntity> fish;
    private final Texture[] variants;

    BubbleLayer(BubbleField field, FishBubbleEmitter emitter, List<FishEntity> fish, Texture[] variants) {
        this.field = field;
        this.emitter = emitter;
        this.fish = fish;
        this.variants = variants.clone();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        float step = Math.min(delta, MAX_STEP_SECONDS);
        emitter.update(step, sources(), field);
        field.update(step);
    }

    private List<FishBubbleEmitter.Source> sources() {
        List<FishBubbleEmitter.Source> sources = new ArrayList<>(fish.size());
        for (FishEntity entity : fish) {
            sources.add(new FishBubbleEmitter.Source(entity.id(), entity.state().position().x(),
                    entity.state().position().y(), entity.state().facing()));
        }
        return sources;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        for (BubbleField.Bubble bubble : field.bubbles()) {
            Texture texture = variants[bubble.variant()];
            float width = (float) (texture.getWidth() / PIXELS_PER_UNIT * bubble.scale());
            float height = (float) (texture.getHeight() / PIXELS_PER_UNIT * bubble.scale());
            batch.setColor(1, 1, 1, parentAlpha * (float) bubble.alpha());
            batch.draw(texture, (float) bubble.x() - width / 2f, (float) bubble.y() - height / 2f, width, height);
        }
        batch.setColor(1, 1, 1, 1);
    }
}
