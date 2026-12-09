package com.miniakvaryum.desktop;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

final class DesktopAssetsTest {

    @Test
    void packagedDesktopResourcesContainTheBackgroundMusic() {
        assertThat(DesktopAssetsTest.class.getResourceAsStream("/sounds/music/background.wav"))
                .isNotNull();
    }

    @Test
    void packagedDesktopResourcesContainTheBackgroundPicture() {
        assertThat(DesktopAssetsTest.class.getResourceAsStream("/background.png"))
                .isNotNull();
    }
}
