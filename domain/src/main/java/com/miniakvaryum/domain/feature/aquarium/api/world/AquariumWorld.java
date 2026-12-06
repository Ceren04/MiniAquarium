package com.miniakvaryum.domain.feature.aquarium.api.world;

import com.miniakvaryum.domain.feature.aquarium.AquariumConfig;
import com.miniakvaryum.domain.feature.aquarium.api.bubble.BubbleField;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishBrain;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEvent;
import com.miniakvaryum.domain.feature.aquarium.api.fish.LevelRules;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodField;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodService;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The simulated aquarium: all fish and all pellets, advanced together once per frame.
 * The renderer reads {@link #fish()} and {@link #food()} every frame.
 *
 * <p>Tests: {@code AquariumWorldTest}.
 */
public final class AquariumWorld {

    /** Longest time step the simulation accepts; longer frames are cut down to this. */
    public static final double MAX_STEP_SECONDS = 1.0 / 15.0;

    private final AquariumConfig config;
    private final List<FishEntity> fish;
    private final FoodField food;
    private final FoodService foodService;
    private final FishBrain brain;
    /** Bubbles from taps into the water; runtime only. */
    private final BubbleField bubbles;

    /** Counts frames; only used to rotate which fish is visited first. */
    private long tickCounter;

    public AquariumWorld(AquariumConfig config, List<FishEntity> fish, FoodField food,
            FoodService foodService, FishBrain brain) {
        this.config = Objects.requireNonNull(config, "config");
        this.fish = List.copyOf(fish);
        this.food = Objects.requireNonNull(food, "food");
        this.foodService = Objects.requireNonNull(foodService, "foodService");
        this.brain = Objects.requireNonNull(brain, "brain");
        this.bubbles = new BubbleField(config.bubbles(), config.world());
    }

    /** Returns the configuration this world was built with (the renderer needs the world size). */
    public AquariumConfig config() {
        return config;
    }

    /** Returns the level (1, 2 or 3) of a fish, worked out from its counters ({@link LevelRules}). */
    public int levelOf(FishData fish) {
        return LevelRules.levelOf(fish.feedCount(), fish.aquariumMillis(), config.fish());
    }

    /** Returns the level (1, 2 or 3) of a fish in this aquarium. */
    public int levelOf(FishEntity fish) {
        return LevelRules.levelOf(fish.feedCount(), fish.aquariumMillis(), config.fish());
    }

    /** Returns all fish. The list cannot be modified. */
    public List<FishEntity> fish() {
        return fish;
    }

    /** Returns the pellets in the water. */
    public FoodField food() {
        return food;
    }

    /**
     * Advances the aquarium by one frame: pellets first, then every fish exactly once.
     *
     * <p>Frames longer than {@link #MAX_STEP_SECONDS} are cut down. The fish are visited
     * starting at a different index every frame, so that no fish always gets the first chance at
     * a new pellet.
     */
    public void update(double dtSeconds) {
        double dt = Math.min(dtSeconds, MAX_STEP_SECONDS);
        tickCounter++;
        food.update(dt);
        bubbles.update(dt);

        int count = fish.size();
        if (count == 0) {
            return;
        }
        int start = (int) (tickCounter % count);
        for (int i = 0; i < count; i++) {
            advance(fish.get((start + i) % count), dt);
        }
    }

    private void advance(FishEntity one, double dt) {
        String claimedPelletId = one.state().claimedPelletId();
        FishEvent event = brain.update(one, food, bubbles, dt);
        if (event == FishEvent.FINISHED_EATING) {
            foodService.completeEating(one, claimedPelletId);
        }
        one.addAquariumMillis(Math.round(dt * 1000));
    }

    /**
     * The child drops a pellet at the given x.
     *
     * @return the id of the new pellet, or empty if no food is available
     */
    public Optional<String> dropPellet(double x) {
        return foodService.drop(x);
    }

    /**
     * Gives one fish another type, that is another fish model (D-093), for example from the skin
     * arrows of the fish card. The change is saved with the next save; call {@code requestSave} for
     * an immediate one.
     *
     * @param type the new type, at least {@link FishData#FIRST_FISH_TYPE}
     * @return true if the fish exists and its type changed
     */
    public boolean changeFishType(String fishId, int type) {
        if (type < FishData.FIRST_FISH_TYPE) {
            throw new IllegalArgumentException("type must be >= 1 but was " + type);
        }
        for (FishEntity one : fish) {
            if (one.id().equals(fishId)) {
                if (one.fishType() == type) {
                    return false;
                }
                one.setFishType(type);
                return true;
            }
        }
        return false;
    }

    /** Returns the bubbles in the water (the renderer reads them every frame). */
    public BubbleField bubbles() {
        return bubbles;
    }

    /**
     * The child taps into the water at (x, y): a few bubbles appear and nearby fish swim to them.
     *
     * @return false if the point is not in the water
     */
    public boolean blowBubbles(double x, double y) {
        return bubbles.blow(x, y);
    }
}