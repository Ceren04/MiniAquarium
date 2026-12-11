package com.miniakvaryum.domain;

import com.miniakvaryum.domain.core.module.DomainFeature;
import com.miniakvaryum.domain.core.time.LocalClock;
import com.miniakvaryum.domain.feature.aquarium.AquariumConfig;
import com.miniakvaryum.domain.feature.aquarium.AquariumFeature;
import com.miniakvaryum.domain.feature.aquarium.api.fish.LevelRules;
import com.miniakvaryum.domain.feature.bedtime.BedtimeConfig;
import com.miniakvaryum.domain.feature.bedtime.BedtimeFeature;
import com.miniakvaryum.domain.feature.dirt.DirtConfig;
import com.miniakvaryum.domain.feature.dirt.DirtFeature;
import com.miniakvaryum.domain.feature.economy.EconomyConfig;
import com.miniakvaryum.domain.feature.economy.EconomyFeature;
import com.miniakvaryum.domain.feature.energy.EnergyConfig;
import com.miniakvaryum.domain.feature.energy.EnergyFeature;
import com.miniakvaryum.domain.feature.energy.FishLevels;
import com.miniakvaryum.domain.feature.mood.MoodConfig;
import com.miniakvaryum.domain.feature.mood.MoodFeature;
import com.miniakvaryum.domain.feature.profile.ProfileFeature;
import com.miniakvaryum.domain.feature.security.SecurityConfig;
import com.miniakvaryum.domain.feature.security.SecurityFeature;
import com.miniakvaryum.domain.feature.stats.StatsFeature;
import com.miniakvaryum.domain.feature.games.GamesConfig;
import com.miniakvaryum.domain.feature.games.GamesFeature;
import com.miniakvaryum.domain.feature.inventory.InventoryConfig;
import com.miniakvaryum.domain.feature.inventory.InventoryFeature;
import com.miniakvaryum.domain.feature.trophies.TrophiesFeature;
import com.miniakvaryum.domain.feature.trophies.TrophyConfig;
import com.miniakvaryum.domain.feature.tasks.TasksConfig;
import com.miniakvaryum.domain.feature.tasks.TasksFeature;
import java.util.List;

/**
 * THE list of game-rule features. Adding a feature to the game means adding one line here;
 * removing it means deleting that line.
 *
 * <p>Order matters: features are installed from top to bottom, and a feature can only use
 * services of features above it. Keep foundations (economy, security) at the top.
 */
public final class DomainFeatures {

    private DomainFeatures() {
    }

    /**
     * Creates a fresh instance of every feature, in installation order.
     *
     * @param localClock local time of the device, for rules that depend on the hour (bedtime)
     */
    public static List<DomainFeature> all(LocalClock localClock) {
        AquariumConfig aquarium = AquariumConfig.defaults();
        FishLevels levels = fish -> LevelRules.levelOf(fish.feedCount(), fish.aquariumMillis(), aquarium.fish());
        return List.of(
                new EconomyFeature(EconomyConfig.defaults()),
                new SecurityFeature(SecurityConfig.defaults()),
                new TasksFeature(TasksConfig.defaults()),       // needs economy, security
                new BedtimeFeature(BedtimeConfig.defaults(), localClock),
                new AquariumFeature(aquarium),                   // needs economy, bedtime (fish sleep, D-114)
                new EnergyFeature(EnergyConfig.defaults(), levels), // needs the aquarium; real fish levels (D-093)
                new DirtFeature(DirtConfig.defaults()),
                new MoodFeature(MoodConfig.defaults()),          // needs aquarium, dirt
                new ProfileFeature(),                            // needs aquarium
                new StatsFeature(),                              // needs economy, tasks, aquarium
                new TrophiesFeature(TrophyConfig.defaults()),    // needs economy, tasks
                new InventoryFeature(InventoryConfig.defaults()), // shop and inventory; needs economy, aquarium, trophies
                new GamesFeature(GamesConfig.defaults())         // needs economy, energy, bedtime
        );
    }
}
