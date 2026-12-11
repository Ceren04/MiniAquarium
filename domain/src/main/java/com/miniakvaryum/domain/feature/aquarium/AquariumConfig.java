package com.miniakvaryum.domain.feature.aquarium;

import java.util.Objects;

/**
 * All tunable numbers of the aquarium feature, grouped by topic.
 *
 * @param world size of the aquarium
 * @param fish  fish behavior and growth
 * @param food    pellet behavior
 * @param bubbles bubbles from a tap into the water
 * @param sleep   how the fish behave at bedtime (D-114)
 */
public record AquariumConfig(WorldConfig world, FishConfig fish, FoodConfig food, BubbleConfig bubbles,
        SleepConfig sleep) {

    public AquariumConfig {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(fish, "fish");
        Objects.requireNonNull(food, "food");
        Objects.requireNonNull(bubbles, "bubbles");
        Objects.requireNonNull(sleep, "sleep");
    }

    /** World, fish, food and bubbles as given, sleep with its default numbers. */
    public AquariumConfig(WorldConfig world, FishConfig fish, FoodConfig food, BubbleConfig bubbles) {
        this(world, fish, food, bubbles, SleepConfig.defaults());
    }

    /** World, fish and food as given, bubbles with their default numbers. */
    public AquariumConfig(WorldConfig world, FishConfig fish, FoodConfig food) {
        this(world, fish, food, BubbleConfig.defaults());
    }

    /** The values from the specification. */
    public static AquariumConfig defaults() {
        return new AquariumConfig(WorldConfig.defaults(), FishConfig.defaults(), FoodConfig.defaults());
    }
}
