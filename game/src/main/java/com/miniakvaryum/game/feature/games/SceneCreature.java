package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * One moving animal (or submarine) of a background scene. How it moves is its {@link Move}; all
 * movement is computed from its own clock, without randomness. Positions are parts of the scene
 * width, so the scene can be as wide as the window.
 */
final class SceneCreature extends Actor {

    /** Kinds of movement. */
    enum Move {
        /** Swims from side to side, turns at the edges, wiggles its tail. */
        SWIM,
        /** Swims in big waves up and down, like a dolphin. */
        ARC,
        /** Glides slowly and flaps (manta ray). */
        GLIDE,
        /** Swims slowly and puffs up now and then (pufferfish). */
        PUFF,
        /** Floats up and down slowly while pumping (jellyfish). */
        PULSE,
        /** Hovers on the spot, going up and down a little (seahorse, octopus). */
        HOVER,
        /** Walks sideways on the sand (crab). */
        WALK,
        /** Lies on the sand and wiggles (starfish). */
        WIGGLE
    }

    private final Texture texture;
    private final Move move;
    private final float laneY;
    private final float startX;
    private final float speed;
    /** For WALK and HOVER: how far it goes from its start, as a part of the scene width. */
    private final float range;
    private final boolean turns;
    private Texture glow;
    private final Color glowColor = new Color();
    private float glowX;
    private float glowY;
    private float glowSize;
    private Texture beam;
    private float time;
    private float x = Float.NaN;
    private int direction = 1;

    /**
     * @param height height on screen; the width follows the picture
     * @param laneY  height of its path above the bottom of the scene
     * @param startX start, as a part of the scene width (0 left, 1 right)
     * @param speed  pixels per second
     * @param turns  false for animals seen from the front, which are never mirrored
     */
    SceneCreature(Texture texture, Move move, float height, float laneY, float startX, float speed, float range,
            boolean turns) {
        this.texture = texture;
        this.move = move;
        this.laneY = laneY;
        this.startX = startX;
        this.speed = speed;
        this.range = range;
        this.turns = turns;
        setSize(height * texture.getWidth() / texture.getHeight(), height);
        setTouchable(Touchable.disabled);
        time = startX * 17f;
        direction = ((int) (startX * 10)) % 2 == 0 ? 1 : -1;
    }

    /**
     * A soft light at a point of the picture (as parts of its width and height, for the picture
     * looking to the right), for example the lantern of the anglerfish.
     */
    SceneCreature glow(Texture texture, Color color, float atX, float atY, float size) {
        this.glow = texture;
        this.glowColor.set(color);
        this.glowX = atX;
        this.glowY = atY;
        this.glowSize = size;
        return this;
    }

    /** A cone of light in front of it, for the submarine. */
    SceneCreature beam(Texture texture) {
        this.beam = texture;
        return this;
    }

    private boolean still;

    /** For this frame: stay where you are (the animal sleeps). */
    void holdStill() {
        still = true;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (still && !Float.isNaN(x)) {
            still = false;
            return;
        }
        still = false;
        time += delta;
        float sceneWidth = getParent() == null ? 1280f : getParent().getWidth();
        if (Float.isNaN(x)) {
            x = startX * sceneWidth;
        }
        float w = getWidth();
        switch (move) {
            case SWIM, ARC, GLIDE, PUFF -> {
                x += direction * speed * delta;
                if (x > sceneWidth + w * 0.3f) {
                    direction = -1;
                } else if (x < -w * 1.3f) {
                    direction = 1;
                }
            }
            case WALK, HOVER -> {
                x += direction * speed * delta;
                float home = startX * sceneWidth;
                if (x > home + range * sceneWidth) {
                    direction = -1;
                } else if (x < home - range * sceneWidth) {
                    direction = 1;
                }
            }
            case PULSE -> x = startX * sceneWidth + MathUtils.sin(time * 0.23f) * 30f;
            case WIGGLE -> x = startX * sceneWidth;
        }
        float y = switch (move) {
            case SWIM, PUFF -> laneY + MathUtils.sin(time * 1.6f) * 6f;
            case ARC -> laneY + MathUtils.sin(time * 1.2f) * 45f;
            case GLIDE -> laneY + MathUtils.sin(time * 0.7f) * 14f;
            case PULSE -> laneY + MathUtils.sin(time * 0.4f) * 60f;
            case HOVER -> laneY + MathUtils.sin(time * 1.3f) * 12f;
            case WALK -> laneY + Math.abs(MathUtils.sin(time * 9f)) * 3f;
            case WIGGLE -> laneY;
        };
        setPosition(x, y);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float w = getWidth();
        float h = getHeight();
        boolean flip = turns && direction < 0;
        float scaleX = 1f;
        float scaleY = 1f;
        float rotation = 0f;
        switch (move) {
            case SWIM -> rotation = MathUtils.sin(time * 6f) * 3f;
            case ARC -> rotation = MathUtils.cos(time * 1.2f) * 18f * (flip ? -1 : 1);
            case GLIDE -> scaleY = 1f + MathUtils.sin(time * 2.4f) * 0.1f;
            case PUFF -> {
                float puff = Math.max(0f, MathUtils.sin(time * 0.9f));
                scaleX = 1f + puff * puff * 0.22f;
                scaleY = scaleX;
            }
            case PULSE -> {
                float pump = MathUtils.sin(time * 2.6f);
                scaleX = 1f + pump * 0.07f;
                scaleY = 1f - pump * 0.07f;
            }
            case HOVER -> rotation = MathUtils.sin(time * 1.1f) * 5f;
            case WALK -> rotation = MathUtils.sin(time * 9f) * 2f;
            case WIGGLE -> {
                rotation = MathUtils.sin(time * 0.8f) * 7f;
                scaleX = 1f + MathUtils.sin(time * 1.3f) * 0.03f;
                scaleY = scaleX;
            }
        }
        if (beam != null) {
            float length = h * 3.2f;
            float alpha = 0.28f + MathUtils.sin(time * 1.7f) * 0.06f;
            batch.setColor(1f, 0.95f, 0.7f, alpha * parentAlpha);
            float frontX = flip ? getX() + w * 0.05f : getX() + w * 0.95f;
            float beamY = getY() + h * 0.45f - h * 0.8f;
            if (flip) {
                batch.draw(beam, frontX - length, beamY, length, h * 1.6f, 0, 0, beam.getWidth(), beam.getHeight(),
                        true, false);
            } else {
                batch.draw(beam, frontX, beamY, length, h * 1.6f, 0, 0, beam.getWidth(), beam.getHeight(), false,
                        false);
            }
        }
        if (glow != null) {
            float size = glowSize * (1f + MathUtils.sin(time * 2.2f) * 0.12f);
            float gx = getX() + (flip ? 1f - glowX : glowX) * w;
            float gy = getY() + glowY * h;
            batch.setColor(glowColor.r, glowColor.g, glowColor.b, glowColor.a * parentAlpha);
            batch.draw(glow, gx - size / 2f, gy - size / 2f, size, size);
        }
        batch.setColor(1f, 1f, 1f, parentAlpha);
        batch.draw(texture, getX(), getY(), w / 2f, h / 2f, w, h, scaleX, scaleY, rotation, 0, 0,
                texture.getWidth(), texture.getHeight(), flip, false);
        batch.setColor(Color.WHITE);
    }
}
