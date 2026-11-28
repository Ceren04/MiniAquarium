package com.miniakvaryum.domain.feature.games.difference;

/**
 * One item placed in a picture.
 *
 * @param x       middle, in scene units
 * @param y       middle for water items, bottom for floor items
 * @param height  in scene units; the width is {@code height * item.aspect()}
 * @param turned  looks to the left (pictures look to the right)
 * @param hue     0 normal colors; 1 or 2 shifted by a third or two thirds of the color circle
 */
public record SceneItem(DifferenceContent.Item item, float x, float y, float height, boolean turned, int hue) {

    public float width() {
        return height * item.aspect();
    }

    /** Bottom edge in scene units. */
    public float bottom() {
        return item.place() == DifferenceContent.Place.FLOOR ? y : y - height / 2f;
    }

    public Area area() {
        return new Area(x - width() / 2f, bottom(), x + width() / 2f, bottom() + height);
    }

    SceneItem withHue(int newHue) {
        return new SceneItem(item, x, y, height, turned, newHue);
    }

    SceneItem turnedAround() {
        return new SceneItem(item, x, y, height, !turned, hue);
    }

    SceneItem withHeight(float newHeight) {
        return new SceneItem(item, x, y, newHeight, turned, hue);
    }

    SceneItem movedBy(float dx, float dy) {
        return new SceneItem(item, x + dx, y + dy, height, turned, hue);
    }

    /** A rectangle in scene units. */
    public record Area(float x0, float y0, float x1, float y1) {

        public Area grow(float by) {
            return new Area(x0 - by, y0 - by, x1 + by, y1 + by);
        }

        public Area union(Area other) {
            return new Area(Math.min(x0, other.x0), Math.min(y0, other.y0), Math.max(x1, other.x1),
                    Math.max(y1, other.y1));
        }

        public boolean contains(float x, float y) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1;
        }

        public float centerX() {
            return (x0 + x1) / 2f;
        }

        public float centerY() {
            return (y0 + y1) / 2f;
        }
    }
}
