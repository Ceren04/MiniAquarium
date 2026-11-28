package com.miniakvaryum.domain.feature.games.api;

import java.time.LocalDate;
import java.time.Period;

/** The three groups of games, by the child's age (decision K-1 of the games plan). */
public enum AgeGroup {
    /** Preschool, 3 to 5 years. */
    LITTLE_EXPLORERS,
    /** Primary school, 6 to 9 years. */
    SMART_FISH,
    /** Middle school, 10 years and older. */
    OCEAN_SCIENTISTS;

    private static final int SMART_FISH_FROM = 6;
    private static final int OCEAN_SCIENTISTS_FROM = 10;

    /** The group for a child born on {@code birthday}, on the day {@code today}. */
    public static AgeGroup of(LocalDate birthday, LocalDate today) {
        int age = Period.between(birthday, today).getYears();
        if (age >= OCEAN_SCIENTISTS_FROM) {
            return OCEAN_SCIENTISTS;
        }
        return age >= SMART_FISH_FROM ? SMART_FISH : LITTLE_EXPLORERS;
    }
}
