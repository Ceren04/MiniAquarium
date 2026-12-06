package com.miniakvaryum.game.feature.aquarium;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.File;
import org.junit.jupiter.api.Test;

class FishModelsTest {

    @Test
    void everyTypeHasItsOwnPictureInTheAssetsFolder() {
        assertThat(FishModels.FILES).doesNotHaveDuplicates();
        for (int type = 1; type <= FishModels.count(); type++) {
            File picture = new File("../assets/" + FishModels.path(type));
            assertThat(picture).as("picture of type " + type).isFile();
        }
    }

    @Test
    void typeOneIsTheFirstPictureAndATypeWithoutAPictureShowsTypeOne() {
        assertThat(FishModels.path(1)).isEqualTo("fish/models/01-clown.png");
        assertThat(FishModels.path(2)).isEqualTo("fish/models/02-blue-tang.png");
        assertThat(FishModels.shownType(FishModels.count())).isEqualTo(FishModels.count());
        assertThat(FishModels.shownType(FishModels.count() + 1)).isEqualTo(1);
        assertThat(FishModels.shownType(0)).isEqualTo(1);
    }

    @Test
    void theArrowsGoRoundTheList() {
        int last = FishModels.count();
        assertThat(FishModels.next(1)).isEqualTo(2);
        assertThat(FishModels.next(last)).isEqualTo(1);
        assertThat(FishModels.previous(2)).isEqualTo(1);
        assertThat(FishModels.previous(1)).isEqualTo(last);
        assertThat(FishModels.next(last + 5)).isEqualTo(2);        // unknown type counts as type 1
        assertThat(FishModels.previous(last + 5)).isEqualTo(last);
    }

    @Test
    void aPictureIsFittedIntoTheFishBoxKeepingItsProportions() {
        FishModels.Size wide = FishModels.fit(512, 248);           // limited by the width
        assertThat(wide.width()).isCloseTo(150f, within(0.01f));
        assertThat(wide.height()).isCloseTo(150f * 248 / 512, within(0.01f));

        FishModels.Size tall = FishModels.fit(512, 407);           // limited by the height
        assertThat(tall.height()).isCloseTo(96f, within(0.01f));
        assertThat(tall.width()).isCloseTo(96f * 512 / 407, within(0.01f));

        assertThat(FishModels.fit(0, 10)).isEqualTo(new FishModels.Size(150f, 96f));
    }
}
