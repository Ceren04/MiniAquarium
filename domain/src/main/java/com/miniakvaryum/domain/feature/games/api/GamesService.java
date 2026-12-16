package com.miniakvaryum.domain.feature.games.api;

import com.miniakvaryum.domain.core.events.EventBus;
import com.miniakvaryum.domain.core.util.RandomSource;
import com.miniakvaryum.domain.feature.bedtime.api.BedtimeService;
import com.miniakvaryum.domain.feature.economy.api.Currency;
import com.miniakvaryum.domain.feature.economy.api.TxResult;
import com.miniakvaryum.domain.feature.economy.api.Wallet;
import com.miniakvaryum.domain.feature.energy.api.EnergyService;
import com.miniakvaryum.domain.feature.energy.api.SpendResult;
import com.miniakvaryum.domain.feature.games.animals.AnimalGenerator;
import com.miniakvaryum.domain.feature.games.count.CountGenerator;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordGenerator;
import com.miniakvaryum.domain.feature.games.crossword.CrosswordLayouts;
import com.miniakvaryum.domain.feature.games.difference.DifferenceContent;
import com.miniakvaryum.domain.feature.games.difference.DifferenceGenerator;
import com.miniakvaryum.domain.feature.games.fishhome.FishHomeGenerator;
import com.miniakvaryum.domain.feature.games.maze.MazeGenerator;
import com.miniakvaryum.domain.feature.games.monsters.MonsterGenerator;
import com.miniakvaryum.domain.feature.games.pixelart.PixelContent;
import com.miniakvaryum.domain.feature.games.pixelart.PixelPicker;
import com.miniakvaryum.domain.feature.games.sums.SumsGenerator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * The learning games: starting (energy, bedtime), finishing (stars, coins, records) and the
 * small things the games screens remember (tutorial seen, last age group).
 *
 * <p>Rules of the games plan: a game costs the energy of one game and does not start between
 * 21:00 and 07:00; it cannot be lost and gives 1 to 3 stars by mistakes; it pays 2, 4 or 6 coins
 * by level, once; quitting gives nothing back. The puzzles themselves are made by each game's
 * generator with {@link #random()}.
 */
public final class GamesService {

    private final StarRules rules;
    private final EnergyService energy;
    private final BedtimeService bedtime;
    private final Wallet wallet;
    private final LongSupplier nowMillis;
    private final EventBus events;
    private final RandomSource random;
    private final Runnable onChange;
    private final MonsterGenerator monsters = new MonsterGenerator();
    private final FishHomeGenerator fishHomes = new FishHomeGenerator();
    private final AnimalGenerator animals = new AnimalGenerator();
    private final MazeGenerator mazes = new MazeGenerator();
    private final SumsGenerator sums = new SumsGenerator();
    private final CountGenerator counting = new CountGenerator();
    private final CrosswordGenerator crosswords = new CrosswordGenerator(CrosswordLayouts.defaults());
    private final PixelPicker pixelArt = new PixelPicker(PixelContent.defaults());
    private final DifferenceGenerator differences = new DifferenceGenerator(DifferenceContent.defaults());
    private final Map<GameId, Map<Level, GameRecord>> records = new EnumMap<>(GameId.class);
    private final Set<GameId> tutorialsSeen = new HashSet<>();
    private long nextRun;
    private AgeGroup lastGroup;
    private GameRun active;

    /** What the save holds; see {@link #saved()}. */
    public record Saved(Map<GameId, Map<Level, GameRecord>> records, Set<GameId> tutorialsSeen, long nextRun,
            AgeGroup lastGroup) {

        public static Saved empty() {
            return new Saved(Map.of(), Set.of(), 1, null);
        }
    }

    public GamesService(StarRules rules, EnergyService energy, BedtimeService bedtime, Wallet wallet,
            LongSupplier nowMillis, EventBus events, RandomSource random, Saved saved, Runnable onChange) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.energy = Objects.requireNonNull(energy, "energy");
        this.bedtime = Objects.requireNonNull(bedtime, "bedtime");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.nowMillis = Objects.requireNonNull(nowMillis, "nowMillis");
        this.events = Objects.requireNonNull(events, "events");
        this.random = Objects.requireNonNull(random, "random");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        saved.records().forEach((game, levels) -> records.put(game, new EnumMap<>(levels)));
        tutorialsSeen.addAll(saved.tutorialsSeen());
        this.nextRun = Math.max(1, saved.nextRun());
        this.lastGroup = saved.lastGroup();
    }

    /** Energy one game costs. */
    public int energyCost() {
        return energy.gameCost();
    }

    /** True between 21:00 and 07:00, when no game starts. */
    public boolean isBedtime() {
        return bedtime.isBedtime();
    }

    /** Makes the rounds of "Spot the difference". */
    public DifferenceGenerator differences() {
        return differences;
    }

    /** Picks the pictures of "Pixel art". */
    public PixelPicker pixelArt() {
        return pixelArt;
    }

    /** Makes the puzzles of "Math crossword". */
    public CrosswordGenerator crosswords() {
        return crosswords;
    }

    /** Makes the games of "Count the fish". */
    public CountGenerator counting() {
        return counting;
    }

    /** Makes the questions of "Sea sums". */
    public SumsGenerator sums() {
        return sums;
    }

    /** Makes the mazes of "Fish rescue" (the game was "Find the way" before D-139). */
    public MazeGenerator mazes() {
        return mazes;
    }

    /** Makes the sounds of "Who says that?". */
    public AnimalGenerator animals() {
        return animals;
    }

    /** Makes the games of "Hungry sea monsters". */
    public MonsterGenerator monsters() {
        return monsters;
    }

    /** Makes the games of "Fish home". */
    public FishHomeGenerator fishHomes() {
        return fishHomes;
    }

    /** The random source for the puzzles of the games. */
    public RandomSource random() {
        return random;
    }

    /**
     * Starts a game and pays its energy. Nothing is paid when it is bedtime or the energy is not
     * enough. A game that was started and neither finished nor quit is simply replaced.
     */
    public StartResult start(GameId game, Level level) {
        Objects.requireNonNull(game, "game");
        Objects.requireNonNull(level, "level");
        if (bedtime.isBedtime()) {
            return new StartResult(StartResult.Status.BEDTIME, Optional.empty(), 0);
        }
        int cost = energy.gameCost();
        GameRun run = new GameRun(nextRun, game, level);
        if (energy.spend(cost, "game:" + game + ":" + level + ":" + run.number()) == SpendResult.NOT_ENOUGH) {
            return new StartResult(StartResult.Status.NOT_ENOUGH_ENERGY, Optional.empty(), energy.minutesUntil(cost));
        }
        nextRun++;
        active = run;
        onChange.run();
        return new StartResult(StartResult.Status.OK, Optional.of(run), 0);
    }

    /**
     * Finishes the running game: stars by mistakes, coins by level (once, refId
     * {@code game:<number>}), records.
     *
     * @param elapsedMillis how long the game took; only kept as a record
     * @throws IllegalStateException if {@code run} is not the running game
     */
    public FinishResult finish(GameRun run, int mistakes, long elapsedMillis) {
        if (active == null || !active.equals(run)) {
            throw new IllegalStateException("not the running game: " + run);
        }
        active = null;
        int stars = rules.of(run.game(), run.level()).stars(mistakes);
        int coins = run.level().coins();
        TxResult tx = wallet.credit(Currency.COIN, coins, "game", refId(run), nowMillis.getAsLong());
        if (tx != TxResult.OK && tx != TxResult.ALREADY_APPLIED) {
            throw new IllegalStateException("game " + run.number() + ": " + tx);
        }
        GameRecord old = record(run.game(), run.level());
        boolean newBest = old.finished() > 0
                && (stars > old.bestStars() || stars == old.bestStars() && mistakes < old.leastMistakes());
        GameRecord updated = new GameRecord(
                Math.max(stars, old.bestStars()),
                old.finished() == 0 ? mistakes : Math.min(mistakes, old.leastMistakes()),
                old.bestMillis() == 0 ? elapsedMillis : Math.min(elapsedMillis, old.bestMillis()),
                old.finished() + 1);
        records.computeIfAbsent(run.game(), g -> new EnumMap<>(Level.class)).put(run.level(), updated);
        events.publish(new GameFinished(run, stars, mistakes));
        onChange.run();
        return new FinishResult(stars, coins, newBest, updated);
    }

    /** The child quits: the energy stays spent, no coins (plan rule). */
    public void quit(GameRun run) {
        if (run != null && run.equals(active)) {
            active = null;
        }
    }

    /** The best results of a game on a level (all zero when never finished). */
    public GameRecord record(GameId game, Level level) {
        return records.getOrDefault(game, Map.of()).getOrDefault(level, GameRecord.NONE);
    }

    /** Sum of the best stars of every game and level: the "Games" tile of the profile (at most 81). */
    public int totalStars() {
        return records.values().stream().flatMap(m -> m.values().stream()).mapToInt(GameRecord::bestStars).sum();
    }

    /** True once the "How to play" hand was shown for this game. */
    public boolean tutorialSeen(GameId game) {
        return tutorialsSeen.contains(game);
    }

    public void markTutorialSeen(GameId game) {
        if (tutorialsSeen.add(game)) {
            onChange.run();
        }
    }

    /**
     * Remembers the child's group and tells once when it moved up (a birthday): the games screen
     * then says "New games for you!". The first call only remembers.
     */
    public boolean movedUpTo(AgeGroup current) {
        AgeGroup before = lastGroup;
        if (current == before) {
            return false;
        }
        lastGroup = current;
        onChange.run();
        return before != null && current.ordinal() > before.ordinal();
    }

    /** For the save. */
    public Saved saved() {
        return new Saved(records, Set.copyOf(tutorialsSeen), nextRun, lastGroup);
    }

    private static String refId(GameRun run) {
        return "game:" + run.number();
    }
}
