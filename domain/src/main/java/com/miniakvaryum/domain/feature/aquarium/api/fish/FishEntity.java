package com.miniakvaryum.domain.feature.aquarium.api.fish;

import com.miniakvaryum.domain.core.util.Vec2;
import java.util.Objects;

/**
 * One fish: its saved facts (id, name, feed count, age) plus its runtime {@link FishState}.
 *
 * <p>The facts change only through {@link #recordFeeding()}, {@link #addAquariumMillis(long)},
 * {@link #setFishType(FishType)} and {@link #rename(String)}.
 */
public final class FishEntity {

    private final String id;
    private String name;
    private int feedCount;
    private long aquariumMillis;
    private FishType fishType;
    private final FishState state;

    /**
     * @param data          the saved facts
     * @param startPosition where the fish appears; positions are not saved, so the caller picks one
     */
    public FishEntity(FishData data, Vec2 startPosition) {
        Objects.requireNonNull(data, "data");
        this.id = Objects.requireNonNull(data.id(), "id");
        this.name = data.name();
        this.feedCount = data.feedCount();
        this.aquariumMillis = data.aquariumMillis();
        this.fishType = data.fishType();
        this.state = new FishState(startPosition);
    }

    public String id() {
        return id;
    }

    /** Name given by the child, or null. */
    public String name() {
        return name;
    }

    /** How many pellets this fish has eaten. */
    public int feedCount() {
        return feedCount;
    }

    /** How long this fish has lived in the aquarium, in game milliseconds. */
    public long aquariumMillis() {
        return aquariumMillis;
    }

    /** The kind of fish (D-100). */
    public FishType fishType() {
        return fishType;
    }

    /** Makes this fish another kind of fish; nothing else about it changes. */
    public void setFishType(FishType fishType) {
        this.fishType = Objects.requireNonNull(fishType, "fishType");
    }

    /**
     * Gives the fish a name (D-140), cleaned by {@link FishNames#clean}; an empty name removes it.
     *
     * @return true if the name changed
     */
    public boolean rename(String typed) {
        String cleaned = FishNames.clean(typed);
        if (Objects.equals(cleaned, name)) {
            return false;
        }
        name = cleaned;
        return true;
    }

    /** Runtime state: position, action, facing. */
    public FishState state() {
        return state;
    }

    /** Returns the facts to save. */
    public FishData toData() {
        return new FishData(id, name, feedCount, aquariumMillis, fishType);
    }

    /** The fish finished eating a pellet: count it and let go of the claim. */
    public void recordFeeding() {
        feedCount++;
        state.setClaimedPelletId(null);
    }

    /**
     * The fish got older.
     *
     * @param millis time to add, not negative
     */
    public void addAquariumMillis(long millis) {
        if (millis < 0) {
            throw new IllegalArgumentException("millis must be >= 0 but was " + millis);
        }
        aquariumMillis += millis;
    }
}
