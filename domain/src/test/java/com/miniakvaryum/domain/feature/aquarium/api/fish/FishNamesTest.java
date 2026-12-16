package com.miniakvaryum.domain.feature.aquarium.api.fish;

import static org.assertj.core.api.Assertions.assertThat;

import com.miniakvaryum.domain.core.util.Vec2;
import org.junit.jupiter.api.Test;

/** The rules for fish names (D-140). */
class FishNamesTest {

    @Test
    void aNormalNameStaysAsItIs() {
        assertThat(FishNames.clean("Nemo")).isEqualTo("Nemo");
        assertThat(FishNames.clean("Mr Bubbles")).isEqualTo("Mr Bubbles");
        assertThat(FishNames.clean("Sun-fish 2")).isEqualTo("Sun-fish 2");
        assertThat(FishNames.clean("Dory's")).isEqualTo("Dory's");
    }

    @Test
    void spacesAtTheEndsGoAndSeveralSpacesBecomeOne() {
        assertThat(FishNames.clean("   Nemo  ")).isEqualTo("Nemo");
        assertThat(FishNames.clean("Big \t  Blue")).isEqualTo("Big Blue");
    }

    @Test
    void otherCharactersAreLeftOut() {
        assertThat(FishNames.clean("N<e>m!o?")).isEqualTo("Nemo");
        assertThat(FishNames.clean("Fish\n2")).isEqualTo("Fish 2");
    }

    @Test
    void aLongNameIsCutWithoutASpaceAtTheEnd() {
        assertThat(FishNames.clean("Captain Bubblebeard")).isEqualTo("Captain Bubb");
        assertThat(FishNames.clean("Captain Bubb")).hasSize(FishNames.MAX_LENGTH);
        assertThat(FishNames.clean("Little Fish Bob")).isEqualTo("Little Fish");
    }

    @Test
    void nothingLeftMeansNoName() {
        assertThat(FishNames.clean(null)).isNull();
        assertThat(FishNames.clean("")).isNull();
        assertThat(FishNames.clean("   ")).isNull();
        assertThat(FishNames.clean("?!*")).isNull();
    }

    @Test
    void lettersOfOtherLanguagesAreAllowed() {
        assertThat(FishNames.allowed('ş')).isTrue();
        assertThat(FishNames.clean("Çiçek")).isEqualTo("Çiçek");
        assertThat(FishNames.allowed('!')).isFalse();
    }

    @Test
    void renamingAFishCleansTheNameAndSaysIfItChanged() {
        FishEntity fish = new FishEntity(new FishData("f", null, 0, 0), Vec2.ZERO);

        assertThat(fish.rename("  Nemo ")).isTrue();
        assertThat(fish.name()).isEqualTo("Nemo");
        assertThat(fish.rename("Nemo")).isFalse();
        assertThat(fish.toData().name()).isEqualTo("Nemo");
        assertThat(fish.rename(" ")).isTrue();
        assertThat(fish.name()).isNull();
    }
}
