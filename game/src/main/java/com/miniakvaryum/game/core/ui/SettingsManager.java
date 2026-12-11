package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stores presentation preferences outside the game save and controls the optional background music.
 */
public final class SettingsManager implements Disposable {

    private static final Logger LOG = Logger.getLogger(SettingsManager.class.getName());
    private static final String PREFERENCES = "mini-akvaryum-settings";
    private static final String MUSIC_KEY = "musicEnabled";
    private static final String REDUCED_MOTION_KEY = "reducedMotion";
    private static final String MUSIC_FILE = "sounds/music/background.wav";

    private final Preferences preferences;
    private Music music;
    private boolean musicSuppressed;

    public SettingsManager() {
        preferences = Gdx.app == null ? null : Gdx.app.getPreferences(PREFERENCES);
        if (preferences != null) {
            UiMotion.setReduced(reducedMotion());
        } else {
            UiMotion.setReduced(false);
        }
        applyMusic();
    }

    public boolean musicEnabled() {
        return preferences == null || preferences.getBoolean(MUSIC_KEY, true);
    }

    public void setMusicEnabled(boolean enabled) {
        if (preferences != null) {
            preferences.putBoolean(MUSIC_KEY, enabled);
            preferences.flush();
        }
        applyMusic();
    }

    public void setMusicSuppressed(boolean suppressed) {
        if (this.musicSuppressed == suppressed) {
            return;
        }
        this.musicSuppressed = suppressed;
        applyMusic();
    }

    public boolean reducedMotion() {
        return preferences != null && preferences.getBoolean(REDUCED_MOTION_KEY, UiMotion.reduced());
    }

    public void setReducedMotion(boolean enabled) {
        if (preferences != null) {
            preferences.putBoolean(REDUCED_MOTION_KEY, enabled);
            preferences.flush();
        }
        UiMotion.setReduced(enabled);
    }

    private void applyMusic() {
        if (Gdx.audio == null || Gdx.files == null) {
            return;
        }
        if (!musicEnabled() || musicSuppressed) {
            if (music != null && music.isPlaying()) {
                music.pause();
            }
            return;
        }
        try {
            if (music == null) {
                FileHandle file = Gdx.files.internal(MUSIC_FILE);
                if (!file.exists()) {
                    return;
                }
                music = Gdx.audio.newMusic(file);
                music.setLooping(true);
                music.setVolume(0.28f);
            }
            if (!music.isPlaying()) {
                music.play();
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Cannot play background music", e);
        }
    }

    @Override
    public void dispose() {
        if (music != null) {
            music.dispose();
            music = null;
        }
    }
}
