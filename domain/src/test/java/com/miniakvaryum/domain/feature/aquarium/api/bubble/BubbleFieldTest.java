package com.miniakvaryum.domain.feature.aquarium.api.bubble;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.miniakvaryum.domain.core.util.Vec2;
import com.miniakvaryum.domain.feature.aquarium.BubbleConfig;
import com.miniakvaryum.domain.feature.aquarium.WorldConfig;
import org.junit.jupiter.api.Test;

/** Bubbles with the default numbers: 3 per tap, 30 apart, 45 per second up, 6 s, at most 12. */
class BubbleFieldTest {

    private static final double TOLERANCE = 1e-9;

    private final WorldConfig world = WorldConfig.defaults();   // water from y 80 to 640
    private final BubbleField field = new BubbleField(BubbleConfig.defaults(), world);

    @Test
    void aTapMakesThreeBubblesSideBySide() {
        assertThat(field.blow(400, 300)).isTrue();
        assertThat(field.bubbles()).extracting(Bubble::position)
                .containsExactly(new Vec2(370, 300), new Vec2(400, 300), new Vec2(430, 300));
    }

    @Test
    void aTapOutsideTheWaterMakesNothing() {
        assertThat(field.blow(400, 70)).isFalse();     // in the sand
        assertThat(field.blow(400, 650)).isFalse();    // above the water
        assertThat(field.blow(-1, 300)).isFalse();
        assertThat(field.bubbles()).isEmpty();
    }

    @Test
    void bubblesRiseAndPopAfterTheirLifetime() {
        field.blow(400, 100);
        field.update(1.0);
        assertThat(field.bubbles().get(0).position().y()).isCloseTo(145, within(TOLERANCE));
        assertThat(field.bubbles().get(0).ageS()).isCloseTo(1.0, within(TOLERANCE));
        field.update(4.9);
        assertThat(field.bubbles()).hasSize(3);
        field.update(0.1);                             // 6 s (still under the surface: y 370)
        assertThat(field.bubbles()).isEmpty();
    }

    @Test
    void bubblesPopAtTheSurface() {
        field.blow(400, 600);
        field.update(0.8);                             // 636: still under the surface
        assertThat(field.bubbles()).hasSize(3);
        field.update(0.1);                             // 640.5: popped
        assertThat(field.bubbles()).isEmpty();
    }

    @Test
    void theOldestBubblesPopWhenThereAreTooMany() {
        for (int i = 0; i < 5; i++) {
            field.blow(100 + i * 100, 300);
        }
        assertThat(field.bubbles()).hasSize(12);
        assertThat(field.bubbles().get(0).position().x()).isCloseTo(170, within(TOLERANCE));  // tap 2
    }

    @Test
    void nearestFindsTheClosestBubbleWithinRange() {
        field.blow(400, 300);
        assertThat(field.nearest(new Vec2(500, 300), 100)).contains(new Vec2(430, 300));
        assertThat(field.nearest(new Vec2(600, 300), 100)).isEmpty();
    }

    @Test
    void configChecksItsNumbers() {
        assertThatThrownBy(() -> new BubbleConfig(0, 18, 70, 4, 12, 450)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BubbleConfig(3, 18, 70, 4, 2, 450)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BubbleConfig(3, -1, 70, 4, 12, 450)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BubbleConfig(3, 18, 0, 4, 12, 450)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BubbleConfig(3, 18, 70, 0, 12, 450)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BubbleConfig(3, 18, 70, 4, 12, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
