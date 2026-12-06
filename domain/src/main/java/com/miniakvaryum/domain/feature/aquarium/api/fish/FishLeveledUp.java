package com.miniakvaryum.domain.feature.aquarium.api.fish;

/**
 * Event: a fish reached a higher level. Published once per new level by the aquarium after the
 * frame in which it happened, also for a level reached while the app was closed (then after the
 * first frame).
 *
 * @param fishId the fish
 * @param level  its new level, 2 or 3
 */
public record FishLeveledUp(String fishId, int level) {
}
