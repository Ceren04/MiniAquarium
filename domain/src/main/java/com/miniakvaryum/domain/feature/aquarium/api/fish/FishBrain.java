package com.miniakvaryum.domain.feature.aquarium.api.fish;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.ActionWeights;
import com.miniakvaryum.domain.feature.aquarium.AquariumConfig;
import com.miniakvaryum.domain.feature.aquarium.FishConfig;
import com.miniakvaryum.domain.feature.aquarium.SleepConfig;
import com.miniakvaryum.domain.feature.aquarium.WorldConfig;
import com.miniakvaryum.domain.feature.aquarium.api.bubble.BubbleField;
import com.miniakvaryum.domain.feature.aquarium.api.food.FoodField;
import com.miniakvaryum.domain.feature.aquarium.api.food.Pellet;
import java.util.Objects;
import java.util.Optional;

/**
 * Decides what a fish does: advances its current action and chooses the next one by a weighted
 * random draw. One instance serves all fish; all per-fish data lives in {@link FishState}.
 *
 * <p>This class is in the same package as {@link FishState} and may call its setters.
 *
 * <p>Random numbers are drawn in a fixed order (see the method comments), because tests script
 * them. Do not reorder the draws.
 *
 * <p>At bedtime the caller passes {@code asleep = true} (D-114). The brain does not know the time
 * of day; the world asks the bedtime feature and hands the answer in every frame.
 */
public final class FishBrain {

    /** Chance that an idle fish turns around. Fixed by the specification, not yet in FishConfig. */
    private static final double LOOK_AROUND_CHANCE = 0.3;

    /** Horizontal direction components smaller than this do not change the facing. */
    private static final double MIN_TURN_DX = 0.001;

    private final AquariumConfig config;
    private final FishConfig fishConfig;
    private final RandomSource random;

    public FishBrain(AquariumConfig config, RandomSource random) {
        this.config = Objects.requireNonNull(config, "config");
        this.fishConfig = config.fish();
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Advances one fish by one frame.
     *
     * <p>A fish with a running action keeps executing it. A fish without one chooses and starts
     * a new action; that frame returns {@link FishEvent#NONE} and does not move the fish.
     *
     * @param fish      the fish to advance
     * @param food      pellets in the water
     * @param dtSeconds frame time in seconds
     * @return {@link FishEvent#FINISHED_EATING} in the frame in which an EAT action ends
     */
    public FishEvent update(FishEntity fish, FoodField food, double dtSeconds) {
        return update(fish, food, null, dtSeconds);
    }

    /**
     * Like {@link #update(FishEntity, FoodField, double)}, with bubbles in the water: when a fish
     * chooses a new action, has no pellet within detection range, but a bubble is within
     * {@code attractRange}, it behaves as if food were detected and swims toward the nearest bubble
     * (D-096). Food always wins over bubbles. Without bubbles nothing changes, also not the
     * random draws.
     *
     * @param bubbles bubbles in the water, or null
     */
    public FishEvent update(FishEntity fish, FoodField food, BubbleField bubbles, double dtSeconds) {
        return update(fish, food, bubbles, false, dtSeconds);
    }

    /**
     * Like {@link #update(FishEntity, FoodField, BubbleField, double)}, and when {@code asleep} the
     * fish sleeps (D-114): when it chooses a new action it ignores food and bubbles, chooses from the
     * {@link FishContext#ASLEEP} column (mostly IDLE, never DASH or EAT), drifts slowly and rests
     * long ({@link SleepConfig}), and it looks at nothing. An action that is still running when
     * bedtime starts is finished normally, so a fish that is eating finishes its pellet.
     *
     * @param asleep true at bedtime
     */
    public FishEvent update(FishEntity fish, FoodField food, BubbleField bubbles, boolean asleep,
            double dtSeconds) {
        FishState state = fish.state();
        FishEvent event = FishEvent.NONE;
        if (state.remainingS() > 0) {
            event = advanceRunningAction(state, dtSeconds);
        } else if (asleep) {
            startSleepingAction(state);
        } else {
            startNewAction(fish, food, bubbles);
        }
        updateAttention(fish, food, asleep);
        return event;
    }

    // ---------------------------------------------------------------- attention

    /**
     * Decides what the fish is looking at. No random draw, so the scripted tests are not affected.
     * While eating, it looks at the pellet it claimed; otherwise, when awake, at the nearest free
     * pellet within detection range; otherwise at nothing.
     */
    private void updateAttention(FishEntity fish, FoodField food, boolean asleep) {
        FishState state = fish.state();
        state.setAttentionTarget(attentionTargetOf(state, food, asleep).orElse(null));
    }

    private Optional<Vec2> attentionTargetOf(FishState state, FoodField food, boolean asleep) {
        String claimedId = state.claimedPelletId();
        if (claimedId != null) {
            return food.pellets().stream()
                    .filter(pellet -> pellet.id().equals(claimedId))
                    .map(Pellet::position)
                    .findFirst();
        }
        if (asleep) {
            return Optional.empty();
        }
        Vec2 from = state.position();
        return food.nearestFree(from)
                .map(Pellet::position)
                .filter(position -> position.distanceTo(from) <= fishConfig.detectRange());
    }

    // ---------------------------------------------------------------- running an action

    private FishEvent advanceRunningAction(FishState state, double dtSeconds) {
        state.setPosition(clampToSwimArea(state.position().plus(state.velocity().scale(dtSeconds))));
        state.setRemainingS(state.remainingS() - dtSeconds);

        boolean ended = state.remainingS() <= 0;
        if (ended && state.action() == ActionType.EAT) {
            return FishEvent.FINISHED_EATING;
        }
        return FishEvent.NONE;
    }

    private Vec2 clampToSwimArea(Vec2 p) {
        WorldConfig world = config.world();
        return new Vec2(
                Math.max(world.minFishX(), Math.min(world.maxFishX(), p.x())),
                Math.max(world.minFishY(), Math.min(world.maxFishY(), p.y())));
    }

    // ---------------------------------------------------------------- choosing an action

    private void startNewAction(FishEntity fish, FoodField food, BubbleField bubbles) {
        FishState state = fish.state();
        Optional<Pellet> target = food.nearestFree(state.position());
        FishContext context = contextOf(state.position(), target);
        Optional<Vec2> aim = context == FishContext.NORMAL ? Optional.empty() : target.map(Pellet::position);
        if (context == FishContext.NORMAL && bubbles != null) {
            Optional<Vec2> bubble = bubbles.nearest(state.position(), config.bubbles().attractRange());
            if (bubble.isPresent()) {
                // A bubble attracts like detected food (no EAT in that column).
                context = FishContext.FOOD_DETECTED;
                aim = bubble;
            }
        }
        ActionType action = drawAction(context);

        switch (action) {
            case SLOW_MOVE -> startMove(state, action, fishConfig.slowSpeed(), fishConfig.slowDurationS(), aim);
            case DASH -> startMove(state, action, fishConfig.dashSpeed(), fishConfig.dashDurationS(), aim);
            case IDLE -> startIdle(state);
            case EAT -> startEat(fish, food, target);
        }
    }

    /**
     * Chooses the next action of a sleeping fish. Draws in this order: the action (nextInt), then
     * the drift angle or the rest duration (nextDouble). No look-around draw: a sleeping fish does
     * not turn around while it rests.
     */
    private void startSleepingAction(FishState state) {
        SleepConfig sleep = config.sleep();
        ActionType action = drawAction(FishContext.ASLEEP);
        switch (action) {
            case SLOW_MOVE -> startMove(state, action, fishConfig.slowSpeed() * sleep.speedFactor(),
                    sleep.moveDurationS(), Optional.empty());
            case IDLE -> startIdleFor(state, drawDuration(sleep.idleMinS(), sleep.idleMaxS()));
            case DASH, EAT -> throw new IllegalStateException(
                    action + " must have weight 0 in the ASLEEP column of ActionWeights");
        }
    }

    private FishContext contextOf(Vec2 position, Optional<Pellet> target) {
        if (target.isEmpty()) {
            return FishContext.NORMAL;
        }
        double distance = target.get().position().distanceTo(position);
        if (distance <= fishConfig.eatRange()) {
            return FishContext.FOOD_IN_EATING_RANGE;
        }
        if (distance <= fishConfig.detectRange()) {
            return FishContext.FOOD_DETECTED;
        }
        return FishContext.NORMAL;
    }

    /** One random draw (nextInt); walks the actions in declaration order, subtracting weights. */
    private ActionType drawAction(FishContext context) {
        ActionWeights weights = fishConfig.weights();
        int remaining = random.nextInt(weights.total(context));
        for (ActionType action : ActionType.values()) {
            int weight = weights.weight(context, action);
            if (remaining < weight) {
                return action;
            }
            remaining -= weight;
        }
        throw new IllegalStateException("weights do not add up for context " + context);
    }

    // ---------------------------------------------------------------- starting an action

    /** @param aim where to swim (a detected pellet or a bubble), or empty for a random direction */
    private void startMove(FishState state, ActionType action, double speed, double durationS, Optional<Vec2> aim) {
        Vec2 direction = aim.isEmpty()
                ? randomDirection()
                : directionToward(state.position(), aim.get());
        direction = mirrorIfLeavingArea(state.position(), direction, speed * durationS);

        state.setAction(action);
        state.setVelocity(direction.scale(speed));
        state.setRemainingS(durationS);
        faceDirectionOf(state, direction.x());
    }

    /** One random draw (nextDouble): a random angle. */
    private Vec2 randomDirection() {
        double angle = random.nextDouble() * 2 * Math.PI;
        return new Vec2(Math.cos(angle), Math.sin(angle));
    }

    private static Vec2 directionToward(Vec2 from, Vec2 to) {
        return to.minus(from).normalized();
    }

    /** If the end point would be outside the swim area, mirror the offending component. */
    private Vec2 mirrorIfLeavingArea(Vec2 position, Vec2 direction, double distance) {
        WorldConfig world = config.world();
        Vec2 end = position.plus(direction.scale(distance));
        double dx = (end.x() < world.minFishX() || end.x() > world.maxFishX()) ? -direction.x() : direction.x();
        double dy = (end.y() < world.minFishY() || end.y() > world.maxFishY()) ? -direction.y() : direction.y();
        return new Vec2(dx, dy);
    }

    /** Two random draws, in this order: duration (nextDouble), then look-around chance (nextDouble). */
    private void startIdle(FishState state) {
        startIdleFor(state, drawDuration(fishConfig.idleMinS(), fishConfig.idleMaxS()));
        if (random.nextDouble() < LOOK_AROUND_CHANCE) {
            state.setFacing(-state.facing());
        }
    }

    private static void startIdleFor(FishState state, double durationS) {
        state.setAction(ActionType.IDLE);
        state.setVelocity(Vec2.ZERO);
        state.setRemainingS(durationS);
    }

    /** One random draw (nextDouble): a duration between min and max. */
    private double drawDuration(double minS, double maxS) {
        return minS + random.nextDouble() * (maxS - minS);
    }

    /** No random draw. If another fish was faster, the fish idles instead. */
    private void startEat(FishEntity fish, FoodField food, Optional<Pellet> target) {
        FishState state = fish.state();
        boolean claimed = target.isPresent() && food.tryClaim(target.get().id(), fish.id());
        if (!claimed) {
            startIdle(state);
            return;
        }
        Pellet pellet = target.get();
        state.setClaimedPelletId(pellet.id());
        state.setAction(ActionType.EAT);
        state.setVelocity(Vec2.ZERO);
        state.setRemainingS(fishConfig.eatDurationS());
        faceDirectionOf(state, pellet.position().x() - state.position().x());
    }

    private static void faceDirectionOf(FishState state, double dx) {
        if (Math.abs(dx) > MIN_TURN_DX) {
            state.setFacing(dx > 0 ? 1 : -1);
        }
    }
}
