package com.miniakvaryum.domain.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.feature.aquarium.api.fish.ActionType;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishContext;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishType;
import java.util.List;
import org.junit.jupiter.api.Test;

class AquariumConfigTest {

    private static int[] column(ActionWeights weights, FishContext context) {
        return new int[] {
                weights.weight(context, ActionType.SLOW_MOVE),
                weights.weight(context, ActionType.DASH),
                weights.weight(context, ActionType.IDLE),
                weights.weight(context, ActionType.EAT)};
    }

    @Test
    void defaultWeightsMatchTheSpecificationTable() {
        ActionWeights weights = ActionWeights.defaults();

        assertThat(column(weights, FishContext.NORMAL)).containsExactly(2, 1, 2, 0);
        assertThat(column(weights, FishContext.FOOD_DETECTED)).containsExactly(3, 2, 1, 0);
        assertThat(column(weights, FishContext.FOOD_IN_EATING_RANGE)).containsExactly(0, 0, 1, 4);
        assertThat(column(weights, FishContext.ASLEEP)).containsExactly(1, 0, 4, 0);
    }

    @Test
    void totalsAreTheColumnSums() {
        ActionWeights weights = ActionWeights.defaults();

        assertThat(weights.total(FishContext.NORMAL)).isEqualTo(5);
        assertThat(weights.total(FishContext.FOOD_DETECTED)).isEqualTo(6);
        assertThat(weights.total(FishContext.FOOD_IN_EATING_RANGE)).isEqualTo(5);
        assertThat(weights.total(FishContext.ASLEEP)).isEqualTo(5);
    }

    @Test
    void sleepDefaultsAreSlowerAndLongerThanAwake() {
        AquariumConfig config = AquariumConfig.defaults();

        assertThat(config.sleep()).isEqualTo(SleepConfig.defaults());
        assertThat(config.sleep().speedFactor()).isEqualTo(0.3);
        assertThat(config.sleep().idleMinS()).isGreaterThan(config.fish().idleMaxS());
    }

    @Test
    void sleepConfigRejectsImpossibleNumbers() {
        assertThatThrownBy(() -> new SleepConfig(0, 4, 5, 12)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SleepConfig(1.5, 4, 5, 12)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SleepConfig(0.3, 0, 5, 12)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SleepConfig(0.3, 4, 12, 5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void actionOrderIsTheDrawOrderOfTheSpecification() {
        assertThat(ActionType.values()).containsExactly(
                ActionType.SLOW_MOVE, ActionType.DASH, ActionType.IDLE, ActionType.EAT);
    }

    @Test
    void swimAreaFollowsFromWorldSizeAndMargin() {
        WorldConfig world = WorldConfig.defaults();

        assertThat(world.minFishX()).isEqualTo(70);
        assertThat(world.maxFishX()).isEqualTo(1210);
        assertThat(world.minFishY()).isEqualTo(115);
        assertThat(world.maxFishY()).isEqualTo(605);
    }

    @Test
    void aNewGameNeedsAtLeastOneFish() {
        FishConfig defaults = FishConfig.defaults();

        assertThatThrownBy(() -> new FishConfig(List.of(), defaults.detectRange(), defaults.eatRange(),
                defaults.slowSpeed(), defaults.dashSpeed(), defaults.slowDurationS(), defaults.dashDurationS(),
                defaults.idleMinS(), defaults.idleMaxS(), defaults.eatDurationS(), defaults.level2Feeds(),
                defaults.level2Hours(), defaults.level3Feeds(), defaults.level3Hours(), defaults.weights()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void defaultsHoldTheSpecificationValues() {
        AquariumConfig config = AquariumConfig.defaults();

        assertThat(config.fish().initialFishCount()).isEqualTo(1);
        assertThat(config.fish().initialFishTypes()).containsExactly(FishType.SALMON);
        assertThat(config.fish().detectRange()).isEqualTo(300);
        assertThat(config.fish().eatRange()).isEqualTo(70);
        assertThat(config.fish().level2Feeds()).isEqualTo(20);
        assertThat(config.fish().level3Hours()).isEqualTo(300);
        assertThat(config.food().pelletStartY()).isEqualTo(620);
        assertThat(config.food().pelletLifetimeS()).isEqualTo(60);
        assertThat(config.food().claimTimeoutS()).isEqualTo(3.5);
    }
}
