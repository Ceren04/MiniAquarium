package com.miniakvaryum.domain.feature.games.difference;

import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.games.api.Level;
import com.miniakvaryum.domain.feature.games.difference.DifferenceContent.Item;
import com.miniakvaryum.domain.feature.games.difference.DifferenceContent.Place;
import com.miniakvaryum.domain.feature.games.difference.DifferencePuzzle.Difference;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Makes a new "Spot the difference" round each time (plan C1): a random background, items on its
 * free places, then a copy for the right picture with the differences of the level. The same
 * random numbers always give the same round.
 */
public final class DifferenceGenerator {

    /** How far a tap may be next to a changed item and still find it. */
    public static final float TOUCH_MARGIN = 12f;

    private static final Map<Level, Rules> RULES = new EnumMap<>(Map.of(
            Level.EASY, new Rules(5, 12, 0, 1.15f, 84f, List.of(
                    DifferenceKind.MISSING, DifferenceKind.COLOR, DifferenceKind.EXTRA)),
            Level.MEDIUM, new Rules(7, 16, 0, 1f, 72f, List.of(
                    DifferenceKind.MISSING, DifferenceKind.COLOR, DifferenceKind.EXTRA, DifferenceKind.TURNED,
                    DifferenceKind.SWAPPED)),
            Level.HARD, new Rules(10, 20, 3, 0.92f, 62f, List.of(DifferenceKind.values()))));

    /** Two changed items are at least this far apart (middle to middle), so finds do not overlap. */
    private static final float TARGET_DISTANCE = 64f;
    private static final float GROW = 1.45f;
    private static final float SHRINK = 0.62f;
    private static final float MOVE = 30f;

    private final DifferenceContent content;

    /**
     * @param differences how many differences
     * @param items       how many items in the left picture
     * @param smalls      how many of them are small parts
     * @param scale       size of the items (Easy has bigger ones)
     * @param spacing     least distance between two places in use
     */
    private record Rules(int differences, int items, int smalls, float scale, float spacing,
            List<DifferenceKind> kinds) {
    }

    private record Slot(Place place, float x, float y) {
    }

    public DifferenceGenerator(DifferenceContent content) {
        this.content = Objects.requireNonNull(content, "content");
    }

    /** Number of differences of a level: 5, 7 or 10. */
    public static int differencesOf(Level level) {
        return RULES.get(level).differences();
    }

    public DifferencePuzzle make(Level level, RandomSource random) {
        Rules rules = RULES.get(level);
        DifferenceContent.Background background = content.backgrounds().get(
                random.nextInt(content.backgrounds().size()));
        List<Slot> free = shuffled(slots(background), random);

        // 1. The left picture.
        List<SceneItem> left = new ArrayList<>();
        place(left, free, rules.items() - rules.smalls(), false, rules, random);
        place(left, free, rules.smalls(), true, rules, random);
        left.sort((a, b) -> Float.compare(b.bottom(), a.bottom())); // back (higher) first

        // 2. The differences.
        List<SceneItem> right = new ArrayList<>(left);
        List<SceneItem> both = new ArrayList<>(left); // every item in either picture, kept up to date
        List<Difference> differences = new ArrayList<>();
        List<SceneItem> changed = new ArrayList<>();
        List<DifferenceKind> kinds = kinds(rules, random);
        for (DifferenceKind wanted : kinds) {
            if (!apply(wanted, left, right, both, free, changed, differences, rules, random)) {
                apply(DifferenceKind.MISSING, left, right, both, free, changed, differences, rules, random);
            }
        }
        right.sort((a, b) -> Float.compare(b.bottom(), a.bottom()));
        return new DifferencePuzzle(background.name(), left, right, differences);
    }

    // ------------------------------------------------------------ places and items

    private static List<Slot> slots(DifferenceContent.Background background) {
        List<Slot> slots = new ArrayList<>();
        for (DifferenceContent.Area area : background.areas()) {
            int row = 0;
            for (float y = area.y0(); y <= area.y1() + 0.01f; y += area.stepY(), row++) {
                float shift = row % 2 == 1 ? area.stepX() / 2f : 0f;
                for (float x = area.x0() + shift; x <= area.x1() + 0.01f; x += area.stepX()) {
                    slots.add(new Slot(area.place(), x, y));
                }
            }
        }
        return slots;
    }

    /** Puts {@code count} items on free places that are far enough from the items there. */
    private void place(List<SceneItem> picture, List<Slot> free, int count, boolean small, Rules rules,
            RandomSource random) {
        float spacing = small ? rules.spacing() * 0.6f : rules.spacing();
        List<Item> pool = new ArrayList<>();
        while (count > 0 && spacing > 20f) {
            boolean placed = false;
            for (int i = 0; i < free.size() && count > 0; i++) {
                Slot slot = free.get(i);
                if (!farFrom(picture, slot.x(), slot.y(), spacing)) {
                    continue;
                }
                Item item = nextItem(pool, slot.place(), small, picture, random);
                if (item == null) {
                    continue;
                }
                float height = item.height() * rules.scale();
                picture.add(new SceneItem(item, inside(slot.x(), height * item.aspect()), below(slot.y(), height, item), height,
                        item.turns() && random.nextInt(2) == 0, 0));
                free.remove(i--);
                count--;
                placed = true;
            }
            if (!placed) {
                spacing *= 0.85f; // too crowded: allow a little closer
            }
        }
    }

    /** The next item for a place: every item once before any comes twice. */
    private Item nextItem(List<Item> pool, Place place, boolean small, List<SceneItem> picture,
            RandomSource random) {
        List<Item> fitting = content.items().stream()
                .filter(i -> i.place() == place && i.small() == small).toList();
        if (fitting.isEmpty()) {
            return null;
        }
        List<Item> unused = fitting.stream()
                .filter(i -> picture.stream().noneMatch(s -> s.item().equals(i))).toList();
        List<Item> from = unused.isEmpty() ? fitting : unused;
        return from.get(random.nextInt(from.size()));
    }

    /** Keeps an item of this width inside the picture. */
    private static float inside(float x, float width) {
        return Math.max(width / 2f + 2f, Math.min(DifferenceContent.WIDTH - width / 2f - 2f, x));
    }

    /** Keeps a water item below the top of the picture. */
    private static float below(float y, float height, Item item) {
        float top = item.place() == Place.WATER ? y + height / 2f : y + height;
        return top > DifferenceContent.HEIGHT - 2f ? y - (top - DifferenceContent.HEIGHT + 2f) : y;
    }

    private static boolean farFrom(List<SceneItem> items, float x, float y, float distance) {
        for (SceneItem item : items) {
            float dx = item.x() - x;
            float dy = item.y() - y;
            if (dx * dx + dy * dy < distance * distance) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------ differences

    /** The kinds of the round: every kind of the level once, then again, in random order. */
    private static List<DifferenceKind> kinds(Rules rules, RandomSource random) {
        List<DifferenceKind> kinds = new ArrayList<>();
        while (kinds.size() < rules.differences()) {
            for (DifferenceKind kind : shuffled(rules.kinds(), random)) {
                if (kinds.size() < rules.differences()) {
                    kinds.add(kind);
                }
            }
        }
        return kinds;
    }

    private boolean apply(DifferenceKind kind, List<SceneItem> left, List<SceneItem> right, List<SceneItem> both,
            List<Slot> free, List<SceneItem> changed, List<Difference> differences, Rules rules, RandomSource random) {
        if (kind == DifferenceKind.EXTRA) {
            return addExtra(right, both, free, changed, differences, rules, random);
        }
        List<SceneItem> targets = new ArrayList<>();
        for (SceneItem item : left) {
            if (fits(kind, item) && !changed.contains(item) && farFrom(changed, item.x(), item.y(), TARGET_DISTANCE)) {
                targets.add(item);
            }
        }
        if (targets.isEmpty()) {
            return false;
        }
        SceneItem before = targets.get(random.nextInt(targets.size()));
        if (kind == DifferenceKind.SWAPPED && newItems(before.item().place(), false, both).isEmpty()) {
            return false;
        }
        SceneItem after = switch (kind) {
            case MISSING, SMALL -> null;
            case COLOR -> before.withHue(1 + random.nextInt(2));
            case TURNED -> before.turnedAround();
            case SWAPPED -> swap(before, both, random);
            case SIZE -> before.withHeight(before.height() * (random.nextInt(2) == 0 ? GROW : SHRINK));
            case MOVED -> moved(before, random);
            case EXTRA -> throw new IllegalStateException();
        };
        int index = right.indexOf(before);
        if (after == null) {
            right.remove(index);
        } else {
            right.set(index, after);
        }
        if (after != null) {
            both.add(after);
        }
        changed.add(before);
        SceneItem.Area area = after == null ? before.area() : before.area().union(after.area());
        differences.add(new Difference(kind, area.grow(TOUCH_MARGIN)));
        return true;
    }

    private static boolean fits(DifferenceKind kind, SceneItem item) {
        Item it = item.item();
        return switch (kind) {
            case SMALL -> it.small();
            case COLOR -> it.colorable() && !it.small();
            case TURNED -> it.turns() && !it.small();
            default -> !it.small();
        };
    }

    /**
     * Items of this place that are in neither picture. An added or swapped-in item is always one
     * of these: a fish that is also somewhere else would look like a moved fish and count as two
     * differences (D-082).
     */
    private List<Item> newItems(Place place, boolean small, List<SceneItem> both) {
        return content.items().stream()
                .filter(i -> i.place() == place && i.small() == small)
                .filter(i -> both.stream().noneMatch(s -> s.item().equals(i)))
                .toList();
    }

    private SceneItem swap(SceneItem before, List<SceneItem> both, RandomSource random) {
        List<Item> others = newItems(before.item().place(), false, both);
        Item item = others.get(random.nextInt(others.size()));
        float height = item.height() * before.height() / before.item().height();
        return new SceneItem(item, before.x(), before.y(), height, item.turns() && before.turned(), 0);
    }

    private static SceneItem moved(SceneItem before, RandomSource random) {
        float dx = random.nextInt(2) == 0 ? -MOVE : MOVE;
        if (before.x() + dx - before.width() / 2f < 0 || before.x() + dx + before.width() / 2f > DifferenceContent.WIDTH) {
            dx = -dx;
        }
        float dy = before.item().place() == Place.WATER ? (random.nextInt(2) == 0 ? -MOVE / 2f : MOVE / 2f) : 0f;
        return before.movedBy(dx, dy);
    }

    private boolean addExtra(List<SceneItem> right, List<SceneItem> both, List<Slot> free, List<SceneItem> changed,
            List<Difference> differences, Rules rules, RandomSource random) {
        for (int i = 0; i < free.size(); i++) {
            Slot slot = free.get(i);
            if (!farFrom(right, slot.x(), slot.y(), rules.spacing()) || !farFrom(changed, slot.x(), slot.y(),
                    TARGET_DISTANCE)) {
                continue;
            }
            List<Item> fresh = newItems(slot.place(), false, both);
            if (fresh.isEmpty()) {
                continue;
            }
            Item item = fresh.get(random.nextInt(fresh.size()));
            float height = item.height() * rules.scale();
            SceneItem extra = new SceneItem(item, inside(slot.x(), height * item.aspect()), below(slot.y(), height, item), height,
                    item.turns() && random.nextInt(2) == 0, 0);
            free.remove(i);
            right.add(extra);
            both.add(extra);
            changed.add(extra);
            differences.add(new Difference(DifferenceKind.EXTRA, extra.area().grow(TOUCH_MARGIN)));
            return true;
        }
        return false;
    }

    private static <T> List<T> shuffled(List<T> list, RandomSource random) {
        List<T> copy = new ArrayList<>(list);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            T swap = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, swap);
        }
        return copy;
    }
}
