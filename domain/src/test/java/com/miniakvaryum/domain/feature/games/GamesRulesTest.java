package com.miniakvaryum.domain.feature.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.feature.games.api.AgeGroup;
import com.miniakvaryum.domain.feature.games.api.GameId;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.api.StarRule;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Age groups, game lists, coins and star tables of the games plan. */
class GamesRulesTest {

    @Test
    void ageGroupsFollowThePlan() {
        LocalDate today = LocalDate.of(2026, 11, 28);
        assertThat(AgeGroup.of(LocalDate.of(2024, 1, 1), today)).isEqualTo(AgeGroup.LITTLE_EXPLORERS);
        assertThat(AgeGroup.of(LocalDate.of(2019, 11, 29), today)).isEqualTo(AgeGroup.LITTLE_EXPLORERS);
        assertThat(AgeGroup.of(LocalDate.of(2019, 11, 28), today)).isEqualTo(AgeGroup.SMART_FISH);
        assertThat(AgeGroup.of(LocalDate.of(2015, 11, 29), today)).isEqualTo(AgeGroup.SMART_FISH);
        assertThat(AgeGroup.of(LocalDate.of(2015, 11, 28), today)).isEqualTo(AgeGroup.OCEAN_SCIENTISTS);
        assertThat(AgeGroup.of(LocalDate.of(2009, 1, 1), today)).isEqualTo(AgeGroup.OCEAN_SCIENTISTS);
        assertThat(AgeGroup.LITTLE_EXPLORERS.fromAge()).isEqualTo(3);
        assertThat(AgeGroup.LITTLE_EXPLORERS.toAge()).isEqualTo(6);
        assertThat(AgeGroup.SMART_FISH.fromAge()).isEqualTo(7);
        assertThat(AgeGroup.SMART_FISH.toAge()).isEqualTo(10);
        assertThat(AgeGroup.OCEAN_SCIENTISTS.fromAge()).isEqualTo(11);
        assertThat(AgeGroup.OCEAN_SCIENTISTS.toAge()).isEqualTo(17);
    }

    @Test
    void threeGamesPerGroupAndCoinsPerLevel() {
        for (AgeGroup group : AgeGroup.values()) {
            assertThat(GameId.of(group)).hasSize(3).allMatch(g -> g.group() == group);
        }
        assertThat(GameId.of(AgeGroup.OCEAN_SCIENTISTS)).first().isEqualTo(GameId.SPOT_THE_DIFFERENCE);
        assertThat(Level.EASY.coins()).isEqualTo(1);
        assertThat(Level.MEDIUM.coins()).isEqualTo(2);
        assertThat(Level.HARD.coins()).isEqualTo(3);
    }

    @Test
    void starRulesNeverGiveZeroStars() {
        StarRule rule = new StarRule(1, 4);
        assertThat(rule.stars(0)).isEqualTo(3);
        assertThat(rule.stars(1)).isEqualTo(3);
        assertThat(rule.stars(2)).isEqualTo(2);
        assertThat(rule.stars(4)).isEqualTo(2);
        assertThat(rule.stars(99)).isEqualTo(1);
        assertThatThrownBy(() -> rule.stars(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StarRule(3, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StarRule(-1, 2)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void everyGameAndLevelHasTheTableOfThePlan() {
        GamesConfig config = GamesConfig.defaults();
        for (GameId game : GameId.values()) {
            for (Level level : Level.values()) {
                assertThat(config.of(game, level)).isNotNull();
            }
        }
        assertThat(config.of(GameId.HUNGRY_SEA_MONSTERS, Level.HARD)).isEqualTo(new StarRule(4, 9));
        assertThat(config.of(GameId.PIXEL_ART, Level.EASY)).isEqualTo(new StarRule(3, 10));
    }
}
