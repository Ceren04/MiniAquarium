package com.miniakvaryum.domain.feature.aquarium.api.bubble;

import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.BubbleConfig;
import com.miniakvaryum.domain.feature.aquarium.WorldConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The bubbles in the water (backlog E2.F3). A tap into the water makes a few bubbles; they rise
 * and pop at the surface or after their lifetime. Fish nearby swim toward them
 * ({@code FishBrain}). Runtime only: bubbles are never saved. No random numbers are used.
 *
 * <p>Tests: {@code BubbleFieldTest}.
 */
public final class BubbleField {

    private final BubbleConfig config;
    private final WorldConfig world;
    private final List<Bubble> bubbles = new ArrayList<>();

    public BubbleField(BubbleConfig config, WorldConfig world) {
        this.config = Objects.requireNonNull(config, "config");
        this.world = Objects.requireNonNull(world, "world");
    }

    /** The bubbles in the water, oldest first. The list cannot be modified. */
    public List<Bubble> bubbles() {
        return Collections.unmodifiableList(bubbles);
    }

    /**
     * Makes the bubbles of one tap at (x, y): {@code bubblesPerTap} bubbles side by side,
     * {@code spacing} apart and centered on x. When there are too many, the oldest pop.
     *
     * @return false (and nothing happens) if the point is not in the water
     */
    public boolean blow(double x, double y) {
        if (x < 0 || x > world.worldWidth() || y < world.waterFloor() || y > world.waterTop()) {
            return false;
        }
        double first = x - config.spacing() * (config.bubblesPerTap() - 1) / 2.0;
        for (int i = 0; i < config.bubblesPerTap(); i++) {
            bubbles.add(new Bubble(new Vec2(first + i * config.spacing(), y)));
        }
        while (bubbles.size() > config.maxBubbles()) {
            bubbles.remove(0);
        }
        return true;
    }

    /** Lets the bubbles rise; a bubble that reached the surface or its lifetime pops. */
    public void update(double dtSeconds) {
        for (Bubble bubble : bubbles) {
            bubble.rise(config.riseSpeed() * dtSeconds, dtSeconds);
        }
        bubbles.removeIf(b -> b.ageS() >= config.lifetimeS() || b.position().y() >= world.waterTop());
    }

    /** The bubble closest to {@code from} within {@code range}, if any. */
    public Optional<Vec2> nearest(Vec2 from, double range) {
        return bubbles.stream()
                .map(Bubble::position)
                .filter(p -> p.distanceTo(from) <= range)
                .min(Comparator.comparingDouble(p -> p.distanceTo(from)));
    }
}
