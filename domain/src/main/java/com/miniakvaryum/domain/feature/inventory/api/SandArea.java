package com.miniakvaryum.domain.feature.inventory.api;

/**
 * Where decorations may stand: the sand at the bottom of the aquarium, in world units.
 * A decoration let go outside is moved to the nearest point inside.
 */
public record SandArea(double minX, double maxX, double minY, double maxY) {

    public SandArea {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException("empty sand area: " + minX + ".." + maxX + ", " + minY + ".." + maxY);
        }
    }

    /** The nearest x inside the sand. */
    public double clampX(double x) {
        return Math.max(minX, Math.min(maxX, x));
    }

    /** The nearest y inside the sand. */
    public double clampY(double y) {
        return Math.max(minY, Math.min(maxY, y));
    }
}
