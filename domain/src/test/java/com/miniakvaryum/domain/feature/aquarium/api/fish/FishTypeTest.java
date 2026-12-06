package com.miniakvaryum.domain.feature.aquarium.api.fish;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miniakvaryum.domain.core.util.Vec2;
import org.junit.jupiter.api.Test;

class FishTypeTest {

    @Test
    void theFishOfANewGameGetTheTypesInOrderAndStartAgainAfterTheLast() {
        assertThat(FishType.forNewFish(0)).isEqualTo(FishType.CLOWN);
        assertThat(FishType.forNewFish(1)).isEqualTo(FishType.BLUE);
        assertThat(FishType.forNewFish(2)).isEqualTo(FishType.YELLOW);
        assertThat(FishType.forNewFish(FishType.values().length)).isEqualTo(FishType.CLOWN);
        assertThatThrownBy(() -> FishType.forNewFish(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nextGoesRoundTheList() {
        assertThat(FishType.CLOWN.next()).isEqualTo(FishType.BLUE);
        assertThat(FishType.PINK.next()).isEqualTo(FishType.CLOWN);
    }

    @Test
    void fishDataWithoutATypeIsTheDefaultType() {
        assertThat(new FishData("f", null, 0, 0).fishType()).isEqualTo(FishType.DEFAULT);
        assertThat(new FishData("f", null, 0, 0, null).fishType()).isEqualTo(FishType.CLOWN);
    }

    @Test
    void aFishKeepsItsTypeAndCanGetAnotherOne() {
        FishEntity fish = new FishEntity(new FishData("f", "Nemo", 3, 10, FishType.GREEN), Vec2.ZERO);
        assertThat(fish.fishType()).isEqualTo(FishType.GREEN);

        fish.setFishType(FishType.PURPLE);

        assertThat(fish.toData()).isEqualTo(new FishData("f", "Nemo", 3, 10, FishType.PURPLE));
        assertThatThrownBy(() -> fish.setFishType(null)).isInstanceOf(NullPointerException.class);
    }
}
