package com.miniakvaryum.domain.core.time;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;

/**
 * The {@link LocalClock} of the game: the device wall clock in the device time zone, which the
 * developer tools can shift to try bedtime without changing the real device clock.
 *
 * <p>The game creates one instance at start-up and keeps it, so a shift survives the restarts
 * of the developer time travel. A shift is never saved.
 */
public final class AdjustableLocalClock implements LocalClock {

    private final Clock wall;
    private final ZoneId zone;
    private long offsetMillis;
    /** How far the developer time travel has jumped (D-129); added to the device clock. */
    private long travelMillis;

    /**
     * @param wall the device clocks
     * @param zone time zone of the device
     */
    public AdjustableLocalClock(Clock wall, ZoneId zone) {
        this.wall = Objects.requireNonNull(wall, "wall");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    /** The device clock in the device's own time zone. */
    public static AdjustableLocalClock ofSystemZone(Clock wall) {
        return new AdjustableLocalClock(wall, ZoneId.systemDefault());
    }

    @Override
    public LocalDateTime now() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(wall.wallMillis() + travelMillis + offsetMillis), zone);
    }

    /**
     * <b>Developer tools only.</b> From now on the clock shows the given time of day today and
     * runs on normally from there.
     */
    public void setTimeOfDayForDevelopment(LocalTime time) {
        LocalDateTime real = travelled();
        offsetMillis = Duration.between(real, real.toLocalDate().atTime(time)).toMillis();
    }

    /**
     * <b>Developer tools only.</b> From now on the clock shows the given time of day tomorrow (a
     * night has passed) and runs on normally from there.
     */
    public void setTomorrowForDevelopment(LocalTime time) {
        LocalDateTime real = travelled();
        offsetMillis = Duration.between(real, real.toLocalDate().plusDays(1).atTime(time)).toMillis();
    }

    /**
     * <b>Developer tools only.</b> How far the time travel has jumped ahead (D-129): the clock
     * runs that much ahead of the device, so "+24 h" also brings the next day. 0 after "Undo time".
     */
    public void setTravelForDevelopment(long millis) {
        travelMillis = Math.max(0, millis);
    }

    /** The device time plus the time travel, without the time-of-day shift. */
    private LocalDateTime travelled() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(wall.wallMillis() + travelMillis), zone);
    }

    /** <b>Developer tools only.</b> Back to the real device time (the time travel stays). */
    public void resetForDevelopment() {
        offsetMillis = 0;
    }

    /** Returns true while the developer tools have shifted the clock. */
    public boolean isShifted() {
        return offsetMillis != 0;
    }
}
