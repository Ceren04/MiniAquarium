package com.miniakvaryum.domain.feature.aquarium.api.bubble;

import com.miniakvaryum.domain.core.util.Vec2;

/**
 * One bubble in the water. Runtime only, never saved. The renderer reads it every frame;
 * only {@link BubbleField} moves it.
 */
public final class Bubble {

    private Vec2 position;
    private double ageS;

    Bubble(Vec2 position) {
        this.position = position;
    }

    /** Where the bubble is now. */
    public Vec2 position() {
        return position;
    }

    /** Seconds since the bubble was made. */
    public double ageS() {
        return ageS;
    }

    void rise(double distance, double dtSeconds) {
        position = new Vec2(position.x(), position.y() + distance);
        ageS += dtSeconds;
    }
}
