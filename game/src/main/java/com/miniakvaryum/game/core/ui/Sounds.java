package com.miniakvaryum.game.core.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Plays short sounds from {@code assets/sounds}. A sound is named by its path without the
 * extension, for example {@code "ui/correct"} or {@code "animals/cow"}; OGG, MP3 and WAV files are
 * found. A missing file (or a computer without sound) is not an error: {@link #play} then does
 * nothing and returns false, so a game can show a picture instead.
 *
 * <p>Sounds are loaded the first time they are played and kept until {@link #dispose()}.
 */
public final class Sounds implements Disposable {

    private static final Logger LOG = Logger.getLogger(Sounds.class.getName());
    private static final String[] EXTENSIONS = {".ogg", ".mp3", ".wav"};

    private final String folder;
    private final Map<String, Optional<Sound>> loaded = new HashMap<>();

    /** Sounds from {@code assets/sounds}. */
    public Sounds() {
        this("sounds");
    }

    /** Sounds from another folder below the assets folder. */
    public Sounds(String folder) {
        this.folder = folder;
    }

    /** True if a file for this sound exists and the computer can play sound. */
    public boolean has(String name) {
        return sound(name).isPresent();
    }

    /** Loads named sounds before the first game action, avoiding a delay on the first play. */
    public void preload(String... names) {
        for (String name : names) {
            sound(name);
        }
    }

    /**
     * Plays a sound once.
     *
     * @return false if there is no such sound or no sound output
     */
    public boolean play(String name) {
        return sound(name).map(s -> s.play() != -1).orElse(false);
    }

    /** Stops every running copy of the sound, for example before playing an animal again. */
    public void stop(String name) {
        sound(name).ifPresent(Sound::stop);
    }

    private Optional<Sound> sound(String name) {
        return loaded.computeIfAbsent(name, this::load);
    }

    private Optional<Sound> load(String name) {
        if (Gdx.audio == null || Gdx.files == null) {
            return Optional.empty();
        }
        for (String extension : EXTENSIONS) {
            FileHandle file = Gdx.files.internal(folder + "/" + name + extension);
            if (file.exists()) {
                try {
                    return Optional.of(Gdx.audio.newSound(file));
                } catch (RuntimeException e) {
                    LOG.log(Level.WARNING, "Cannot play " + file.path(), e);
                    return Optional.empty();
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void dispose() {
        loaded.values().forEach(s -> s.ifPresent(Sound::dispose));
        loaded.clear();
    }
}
