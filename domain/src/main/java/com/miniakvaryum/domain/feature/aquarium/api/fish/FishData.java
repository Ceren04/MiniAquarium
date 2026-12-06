package com.miniakvaryum.domain.feature.aquarium.api.fish;

/**
 * The part of a fish that is saved. Position and current action are runtime state and are
 * never saved; level is derived from these values and is not saved either.
 *
 * @param id             unique id
 * @param name           name given by the child, or null if the fish has no name
 * @param feedCount      how many pellets this fish has eaten
 * @param aquariumMillis how long this fish has lived in the aquarium (game time, offline time included)
 * @param fishType       which fish model the game draws, counted from 1 (D-093); it changes only the look.
 *                       A value below 1 (for example a missing field) means {@link #FIRST_FISH_TYPE}
 */
public record FishData(String id, String name, int feedCount, long aquariumMillis, int fishType) {

    /** The first fish type; the game decides how many there are (one per fish picture). */
    public static final int FIRST_FISH_TYPE = 1;

    public FishData {
        if (fishType < FIRST_FISH_TYPE) {
            fishType = FIRST_FISH_TYPE;
        }
    }

    /** A fish of the first type. */
    public FishData(String id, String name, int feedCount, long aquariumMillis) {
        this(id, name, feedCount, aquariumMillis, FIRST_FISH_TYPE);
    }
}
