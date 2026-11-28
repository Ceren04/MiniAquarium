package com.miniakvaryum.domain.feature.games.api;

import java.time.LocalDate;
import java.time.Period;

/**
 * The three groups of games, by the child's age (decision K-1 of the games plan, changed by
 * D-066). The ages are kept here and are not shown on the screens.
 */
public enum AgeGroup {
    /** 3 to 6 years. */
    LITTLE_EXPLORERS(3, 6),
    /** 7 to 10 years. */
    SMART_FISH(7, 10),
    /** 11 to 17 years. */
    OCEAN_SCIENTISTS(11, 17);

    private final int fromAge;
    private final int toAge;

    AgeGroup(int fromAge, int toAge) {
        this.fromAge = fromAge;
        this.toAge = toAge;
    }

    /** Youngest age of the group. */
    public int fromAge() {
        return fromAge;
    }

    /** Oldest age of the group. */
    public int toAge() {
        return toAge;
    }

    /**
     * The group for a child born on {@code birthday}, on the day {@code today}. Younger children
     * go to the first group, older ones to the last.
     */
    public static AgeGroup of(LocalDate birthday, LocalDate today) {
        int age = Period.between(birthday, today).getYears();
        if (age >= OCEAN_SCIENTISTS.fromAge) {
            return OCEAN_SCIENTISTS;
        }
        return age >= SMART_FISH.fromAge ? SMART_FISH : LITTLE_EXPLORERS;
    }
}
