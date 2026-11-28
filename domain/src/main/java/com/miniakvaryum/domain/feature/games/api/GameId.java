package com.miniakvaryum.domain.feature.games.api;

import java.util.Arrays;
import java.util.List;

/** The nine learning games, three per age group. The name is the id in the save; never rename. */
public enum GameId {
    SPOT_THE_DIFFERENCE(AgeGroup.OCEAN_SCIENTISTS),
    PIXEL_ART(AgeGroup.OCEAN_SCIENTISTS),
    MATH_CROSSWORD(AgeGroup.OCEAN_SCIENTISTS),
    COUNT_THE_FISH(AgeGroup.SMART_FISH),
    SEA_SUMS(AgeGroup.SMART_FISH),
    FIND_THE_WAY(AgeGroup.SMART_FISH),
    WHO_SAYS_THAT(AgeGroup.LITTLE_EXPLORERS),
    HUNGRY_SEA_MONSTERS(AgeGroup.LITTLE_EXPLORERS),
    FISH_HOME(AgeGroup.LITTLE_EXPLORERS);

    private final AgeGroup group;

    GameId(AgeGroup group) {
        this.group = group;
    }

    public AgeGroup group() {
        return group;
    }

    /** The games of a group, in the order of the plan. */
    public static List<GameId> of(AgeGroup group) {
        return Arrays.stream(values()).filter(g -> g.group == group).toList();
    }
}
