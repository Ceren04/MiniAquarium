package com.miniakvaryum.domain.feature.inventory.api;

/**
 * One thing that can come out of a surprise box, and its chance (D-145).
 *
 * @param itemId  catalog id
 * @param percent chance in percent (all chances of one box together make 100)
 */
public record SurpriseChance(String itemId, double percent) {
}
