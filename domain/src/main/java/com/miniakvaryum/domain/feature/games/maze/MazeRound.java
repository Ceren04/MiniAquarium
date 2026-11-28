package com.miniakvaryum.domain.feature.games.maze;

import java.util.List;
import java.util.Objects;

/**
 * The rules of one "Find the way" game (plan B3): five maps; picking the fish whose path leads to
 * the treasure solves the map, any other fish is one mistake and the child picks again.
 */
public final class MazeRound {

    private final List<MazeMap> maps;
    private int map;
    private int mistakes;

    /** What picking a fish did. */
    public enum Pick { TREASURE, LAST_TREASURE, DEAD_END, IGNORED }

    public MazeRound(List<MazeMap> maps) {
        this.maps = List.copyOf(Objects.requireNonNull(maps, "maps"));
    }

    public MazeMap map() {
        return maps.get(map);
    }

    /** The map being played, from 0. */
    public int mapIndex() {
        return map;
    }

    public int total() {
        return maps.size();
    }

    public Pick pick(int fish) {
        if (done()) {
            return Pick.IGNORED;
        }
        if (fish != map().treasureFish()) {
            mistakes++;
            return Pick.DEAD_END;
        }
        map++;
        return done() ? Pick.LAST_TREASURE : Pick.TREASURE;
    }

    public boolean done() {
        return map >= maps.size();
    }

    public int mistakes() {
        return mistakes;
    }
}
