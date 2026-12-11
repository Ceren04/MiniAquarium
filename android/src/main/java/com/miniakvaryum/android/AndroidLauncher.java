package com.miniakvaryum.android;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.miniakvaryum.domain.core.save.JsonFileSaveStore;
import com.miniakvaryum.game.MiniAkvaryumGame;

public final class AndroidLauncher extends AndroidApplication {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        System.setProperty(JsonFileSaveStore.HOME_PROPERTY,
                getFilesDir().getAbsolutePath() + "/mini-akvaryum");

        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;
        config.useGyroscope = false;
        config.useAccelerometer = false;
        config.useCompass = false;

        initialize(new MiniAkvaryumGame(new AndroidClock(), new AndroidBootIdProvider(),
                com.miniakvaryum.game.core.PhotoSource.NONE), config);
    }
}
