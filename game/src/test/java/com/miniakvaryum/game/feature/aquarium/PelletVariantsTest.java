package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PelletVariantsTest {

    @Test
    void sameIdAlwaysGivesTheSameVariant() {
        assertThat(PelletVariants.indexFor("pellet-1", 12)).isEqualTo(PelletVariants.indexFor("pellet-1", 12));
    }

    @Test
    void indexIsAlwaysInRange() {
        for (int i = 0; i < 2000; i++) {
            assertThat(PelletVariants.indexFor(UUID.randomUUID().toString(), 12)).isBetween(0, 11);
        }
    }

    @Test
    void manyIdsUseEveryVariant() {
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            seen.add(PelletVariants.indexFor("pellet-" + i, 12));
        }
        assertThat(seen).hasSize(12);
    }

    @Test
    void emptyVariantListIsRejected() {
        assertThatThrownBy(() -> PelletVariants.indexFor("p", 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
