package com.miniakvaryum.domain.feature.games.maze;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The rules of one "Fish rescue" game (D-139): the net catches a waiting fish by touching it; the
 * net can hold all of them; at the bowl every fish in the net goes into the bowl. When all fish
 * are in the bowl the game is won. Pushing the net into a wall is a mistake, counted by the
 * screen, because only the screen knows where the finger is.
 */
public final class RescueRound {

    /** Where a fish is. */
    public enum Place { WAITING, IN_NET, IN_BOWL }

    private final RescueMap map;
    private final List<Place> places;

    public RescueRound(RescueMap map) {
        this.map = Objects.requireNonNull(map, "map");
        this.places = new ArrayList<>(Collections.nCopies(map.fish().size(), Place.WAITING));
    }

    public RescueMap map() {
        return map;
    }

    public Place place(int fish) {
        return places.get(fish);
    }

    /** The net touched a fish: true if it was waiting and is now in the net. */
    public boolean catchFish(int fish) {
        if (places.get(fish) != Place.WAITING) {
            return false;
        }
        places.set(fish, Place.IN_NET);
        return true;
    }

    /** The net reached the bowl: the fish that were in the net and are now in the bowl. */
    public List<Integer> deliver() {
        List<Integer> delivered = new ArrayList<>();
        for (int f = 0; f < places.size(); f++) {
            if (places.get(f) == Place.IN_NET) {
                places.set(f, Place.IN_BOWL);
                delivered.add(f);
            }
        }
        return delivered;
    }

    public int rescued() {
        return (int) places.stream().filter(p -> p == Place.IN_BOWL).count();
    }

    public int total() {
        return places.size();
    }

    public boolean done() {
        return rescued() == total();
    }
}
