package com.miniakvaryum.game.core.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FishArtTest {

    @Test
    void everyTypeHasItsOwnFolderNamedInLowerCase() {
        assertThat(FishArt.path("CLOWN", FishArt.Part.BODY)).isEqualTo("fish/clown/body.png");
        assertThat(FishArt.path("KOI", FishArt.Part.PECTORAL_FIN)).isEqualTo("fish/koi/pectoral_fin.png");
    }

    @Test
    void everyPartHasItsOwnFile() {
        assertThat(FishArt.path("salmon", FishArt.Part.HEAD)).isEqualTo("fish/salmon/head.png");
        assertThat(FishArt.path("salmon", FishArt.Part.TAIL)).isEqualTo("fish/salmon/tail.png");
    }
}
