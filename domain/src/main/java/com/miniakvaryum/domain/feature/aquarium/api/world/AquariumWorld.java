package com.miniakvaryum.domain.feature.aquarium.api.world;

import com.miniakvaryum.domain.feature.aquarium.AquariumConfig;
import com.miniakvaryum.domain.feature.aquarium.api.bubble.BubbleField;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishBrain;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishData;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEvent;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import com.miniakvaryum.domain.feature.aquarium.api.fish.LevelRules;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodField;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * The simulated aquarium: all fish and all pellets, advanced together once per frame.
 * The renderer reads {@link #fish()} and {@link #food()} every frame.
 *
 * <p>A fish can <b>rest</b> (D-090): it is taken out into the inventory, stops swimming, is not
 * drawn and uses no energy, but it still belongs to the child and is saved. {@link #fish()} are
 * the swimming fish; {@link #allFish()} also contains the resting ones, always in the same order.
 *
 * <p>At bedtime the fish sleep (D-114): every frame the world asks its bedtime source once and
 * tells the {@link FishBrain}. The world does not read the clock itself.
 *
 * <p>Tests: {@code AquariumWorldTest}.
 */
public final class AquariumWorld {

    /** Longest time step the simulation accepts; longer frames are cut down to this. */
    public static final double MAX_STEP_SECONDS = 1.0 / 15.0;

    private final AquariumConfig config;
    /** All fish, swimming or resting, in a fixed order (the order they came into the game). */
    private final List<FishEntity> all;
    /** The swimming fish, in the same order as {@link #all}. */
    private final List<FishEntity> fish;
    private final Set<String> resting = new HashSet<>();
    private final FoodField food;
    private final FoodService foodService;
    private final FishBrain brain;
    /** Bubbles from taps into the water; runtime only. */
    private final BubbleField bubbles;
    /** Answers "is it bedtime now?"; asked once per frame (D-114). */
    private final BooleanSupplier bedtime;

    /** Counts frames; only used to rotate which fish is visited first. */
    private long tickCounter;

    /** A world whose fish never sleep (for tests that are not about bedtime). */
    public AquariumWorld(AquariumConfig config, List<FishEntity> fish, FoodField food,
            FoodService foodService, FishBrain brain) {
        this(config, fish, food, foodService, brain, () -> false);
    }

    /** @param bedtime answers "is it bedtime now?", for example {@code BedtimeService::isBedtime} */
    public AquariumWorld(AquariumConfig config, List<FishEntity> fish, FoodField food,
            FoodService foodService, FishBrain brain, BooleanSupplier bedtime) {
        this.config = Objects.requireNonNull(config, "config");
        this.all = new ArrayList<>(List.copyOf(fish));
        this.fish = new ArrayList<>(this.all);
        this.food = Objects.requireNonNull(food, "food");
        this.foodService = Objects.requireNonNull(foodService, "foodService");
        this.brain = Objects.requireNonNull(brain, "brain");
        this.bubbles = new BubbleField(config.bubbles(), config.world());
        this.bedtime = Objects.requireNonNull(bedtime, "bedtime");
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

    /**
     * Returns the swimming fish. The list cannot be modified, but it is live: it always shows the
     * fish swimming right now. Use {@link #addFish}, {@link #restFish} and {@link #wakeFish}.
     */
    public List<FishEntity> fish() {
        return Collections.unmodifiableList(fish);
    }

    /** Returns every fish of the child, swimming or resting, in a fixed order. Live, like {@link #fish()}. */
    public List<FishEntity> allFish() {
        return Collections.unmodifiableList(all);
    }

    /** Returns the resting fish, in the fixed order. */
    public List<FishEntity> restingFish() {
        return all.stream().filter(f -> resting.contains(f.id())).toList();
    }

    /** True if the fish with this id rests in the inventory. */
    public boolean isResting(String fishId) {
        return resting.contains(fishId);
    }

    /**
     * Puts a new fish into the aquarium, for example one bought in the shop (D-086). It is visited
     * from the next frame on and saved with the others.
     */
    public void addFish(FishEntity newFish) {
        Objects.requireNonNull(newFish, "newFish");
        all.add(newFish);
        fish.add(newFish);
    }

    /**
     * Takes a swimming fish out of the water to rest (D-090). It keeps everything it has (name,
     * feedings, time); a pellet it was eating is freed again by the claim timeout.
     *
     * @throws IllegalArgumentException if no fish with this id is swimming
     */
    public void restFish(String fishId) {
        FishEntity one = swimming(fishId);
        fish.remove(one);
        resting.add(fishId);
    }

    /**
     * Puts a resting fish back into the water, where it was when it went to rest.
     *
     * @throws IllegalArgumentException if no fish with this id is resting
     */
    public void wakeFish(String fishId) {
        if (!resting.remove(fishId)) {
            throw new IllegalArgumentException("No resting fish with id " + fishId);
        }
        fish.clear();
        all.stream().filter(f -> !resting.contains(f.id())).forEach(fish::add);
    }

    private FishEntity swimming(String fishId) {
        return fish.stream().filter(f -> f.id().equals(fishId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No swimming fish with id " + fishId));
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
        boolean asleep = bedtime.getAsBoolean();   // once per frame: all fish agree
        int start = (int) (tickCounter % count);
        for (int i = 0; i < count; i++) {
            advance(fish.get((start + i) % count), asleep, dt);
        }
    }

    private void advance(FishEntity one, boolean asleep, double dt) {
        String claimedPelletId = one.state().claimedPelletId();
        FishEvent event = brain.update(one, food, bubbles, asleep, dt);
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
     * Changes the kind of one fish (D-100), for example when the child gets a new fish type later.
     * The change is saved with the next save; call {@code requestSave} for an immediate one.
     *
     * @return true if the fish exists and its type changed
     */
    public boolean changeFishType(String fishId, FishType type) {
        Objects.requireNonNull(type, "type");
        for (FishEntity one : all) {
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

    /**
     * Gives a fish, swimming or resting, a name the child typed (D-140). The name is cleaned by
     * {@code FishNames.clean}; an empty one removes the name. The change is saved with the next save;
     * call {@code requestSave} for an immediate one.
     *
     * @return true if the fish exists and its name changed
     */
    public boolean renameFish(String fishId, String typed) {
        for (FishEntity one : all) {
            if (one.id().equals(fishId)) {
                return one.rename(typed);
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