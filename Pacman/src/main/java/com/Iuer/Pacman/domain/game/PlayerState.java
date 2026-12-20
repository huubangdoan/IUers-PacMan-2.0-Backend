package com.Iuer.Pacman.domain.game;

import com.Iuer.Pacman.domain.game.map.GameMap;
import com.Iuer.Pacman.domain.game.map.GameMode;
import com.Iuer.Pacman.domain.game.map.Cell;
import com.Iuer.Pacman.domain.game.map.Tiles;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import java.util.concurrent.ConcurrentHashMap;

// Trạng thái một người chơi trong một ván (tách từ lớp PlayerSession nằm trong GameWebSocketHandler). 
public final class PlayerState {
    private static final long RANDOM_EVENT_INTERVAL_NANOS = 30_000_000_000L;
    private static final List<String> RANDOM_EVENT_TYPES = List.of(
            "BONUS_POINTS", "SPEED_DOUBLE", "DOTS_TO_FRUIT", "FLASH"
    );
    private final UUID runId = UUID.randomUUID();
    private final String username;
    private final GameMode mode;
    private final GameMap map;
    private final Set<String> collected = ConcurrentHashMap.newKeySet();
    private int row;
    private int col;
    private int sequence;
    private int score;
    private boolean finished;
    private int lives = 3;
    private long wallHackUntilNanos;
    private long invulnerableUntilNanos;
    private final Instant startedAt;
    private final long startNanos;
    private final MoveRateLimiter moveLimiter;
    private final int totalDots;
    private final List<Fruit> fruits = new ArrayList<>();
    private final Map<String, Long> fruitEffects = new HashMap<>();
    private final RandomGenerator random;
    private int fruitSequence;
    private int randomEventSequence;
    private long nextRandomEventAtNanos;
    private RandomEvent activeRandomEvent;
    private final Set<String> randomEventFruitIds = new HashSet<>();
    private static final List<FruitDefinition> FRUIT_DEFINITIONS = List.of(
            new FruitDefinition("apple", 200, 5_000_000_000L),
            new FruitDefinition("chilli", 50, 5_000_000_000L),
            new FruitDefinition("watermelon", 0, 5_000_000_000L),
            new FruitDefinition("durian", 100, 0),
            new FruitDefinition("kiwi", 150, 5_000_000_000L),
            new FruitDefinition("dragonfruit", 200, 5_000_000_000L)
    );

    public PlayerState(String username, GameMode mode, GameMap map) {
        this(username, mode, map, Instant.now(), System.nanoTime(), new java.security.SecureRandom());
    }

    // Có tham số thời gian để test được bằng đồng hồ giả
    public PlayerState(String username, GameMode mode, GameMap map,
                       Instant startedAt, long startNanos) {
        this(username, mode, map, startedAt, startNanos, new java.security.SecureRandom());
    }

    public PlayerState(String username, GameMode mode, GameMap map,
                Instant startedAt, long startNanos, RandomGenerator random) {
        this.username = username;
        this.mode = mode;
        this.map = map;
        this.row = map.playerRow();
        this.col = map.playerCol();
        this.startedAt = startedAt;
        this.startNanos = startNanos;
        this.moveLimiter = new MoveRateLimiter(SpeedRules.allowedMovesPerSecond(map), SpeedRules.BURST, startNanos);
        this.totalDots = map.dotCount();
        this.random = random;
        this.nextRandomEventAtNanos = startNanos + RANDOM_EVENT_INTERVAL_NANOS;
        spawnRandomFruit();
    }

    public String username() { return username; }
    public UUID runId() { return runId; }
    public GameMode mode() { return mode; }
    public GameMap map() { return map; }
    public Set<String> collected() { return collected; }
    public int row() { return row; }
    public int col() { return col; }
    public int sequence() { return sequence; }
    public int score() { return score; }
    public int lives() { return lives; }
    public boolean isFinished() { return finished; }
    public Instant startedAt() { return startedAt; }
    public MoveRateLimiter moveLimiter() { return moveLimiter; }
    public int totalDots() { return totalDots; }
    public List<Fruit> fruits() { return List.copyOf(fruits); }

    public ActiveRandomEvent activeRandomEvent(long nowNanos) {
        if (activeRandomEvent == null || nowNanos >= activeRandomEvent.expiresAtNanos()) return null;
        long remaining = activeRandomEvent.expiresAtNanos() - nowNanos;
        return new ActiveRandomEvent(
                activeRandomEvent.id(),
                activeRandomEvent.type(),
                activeRandomEvent.fruitType(),
                Instant.now().plusNanos(remaining).toString()
        );
    }

    public String nextRandomEventAt(long nowNanos) {
        long remaining = Math.max(0, nextRandomEventAtNanos - nowNanos);
        return Instant.now().plusNanos(remaining).toString();
    }

    public boolean hasRandomSpeedBoost(long nowNanos) {
        return activeRandomEvent != null
                && "SPEED_DOUBLE".equals(activeRandomEvent.type())
                && nowNanos < activeRandomEvent.expiresAtNanos();
    }

    // Đã ăn hết dot => thắng (frontend không tự quyết định thắng/thua)
    public boolean isCleared() { return collected.size() >= totalDots; }

    // Thời lượng ván theo đồng hồ SERVER, tối thiểu 1 giây
    public int durationSeconds(long nowNanos) {
        return (int) Math.max(1, Math.round((nowNanos - startNanos) / 1_000_000_000.0));
    }

    public void markFinished() { this.finished = true; }

    public boolean hasWallHack(long nowNanos) {
        return nowNanos < wallHackUntilNanos;
    }

    public long wallHackRemainingMs(long nowNanos) {
        return remainingMs(wallHackUntilNanos, nowNanos);
    }

    public long invulnerabilityRemainingMs(long nowNanos) {
        return remainingMs(invulnerableUntilNanos, nowNanos);
    }

    public void activateWallHack(long expiresAtNanos) {
        wallHackUntilNanos = Math.max(wallHackUntilNanos, expiresAtNanos);
    }

    public void teleportTo(int newRow, int newCol) {
        row = newRow;
        col = newCol;
    }

    public boolean loseLife(long nowNanos) {
        if (lives <= 0 || nowNanos < invulnerableUntilNanos) return false;

        lives--;
        if (lives > 0) {
            teleportTo(map.playerRow(), map.playerCol());
            invulnerableUntilNanos = nowNanos + 2_500_000_000L;
        }
        return true;
    }

    // Số thứ tự chỉ tăng, không bao giờ giảm (kể cả khi bước đi bị từ chối).
    public void advanceSequenceTo(int newSequence) {
        if (newSequence > sequence) sequence = newSequence;
    }

    // Đặt vị trí mới; cộng điểm nếu là ô chưa ăn. Trả về true nếu vừa ăn thêm một dot
    public boolean moveTo(int newRow, int newCol) {
        this.row = newRow;
        this.col = newCol;
        // Chỉ ô đường (0) có dot; ô tường (khi WallHack) và ô chaos 7/8/9 không có dot
        boolean newDot = map.hasDot(newRow, newCol) && collected.add(newRow + ":" + newCol);
        if (newDot) score += mode.pointsPerDot();
        return newDot;
    }

    public FruitPickup collectFruitAt(int row, int col, long nowNanos) {
        for (int index = 0; index < fruits.size(); index++) {
            Fruit fruit = fruits.get(index);
            if (fruit.row() != row || fruit.col() != col) continue;

            fruits.remove(index);
            score += fruit.points();
            if (fruit.durationNanos() > 0) {
                fruitEffects.put(fruit.fruitType(), nowNanos + fruit.durationNanos());
            }
            return new FruitPickup(fruit.fruitId(), fruit.fruitType());
        }
        return null;
    }

    public void replaceFruitAfterPickup() {
        if ((activeRandomEvent == null || !"DOTS_TO_FRUIT".equals(activeRandomEvent.type()))
                && fruits.isEmpty()) {
            spawnRandomFruit();
        }
    }

    public void processRandomEvents(long nowNanos, boolean fruitPicked) {
        expireRandomEvent(nowNanos);
        if (nowNanos >= nextRandomEventAtNanos) {
            nextRandomEventAtNanos = nowNanos + RANDOM_EVENT_INTERVAL_NANOS;
            if (activeRandomEvent == null) startRandomEvent(nowNanos);
        }
        if (fruitPicked && activeRandomEvent == null && random.nextInt(100) < 10) {
            startRandomEvent(nowNanos);
        }
    }

    public boolean processRandomEventTick(long nowNanos) {
        expireRandomEvent(nowNanos);
        if (nowNanos < nextRandomEventAtNanos) return false;
        processRandomEvents(nowNanos, false);
        return true;
    }

    public void expireRandomEventIfNeeded(long nowNanos) {
        expireRandomEvent(nowNanos);
    }

    private void startRandomEvent(long nowNanos) {
        String type = RANDOM_EVENT_TYPES.get(random.nextInt(RANDOM_EVENT_TYPES.size()));
        String id = runId + ":event:" + ++randomEventSequence;
        String fruitType = null;
        long durationNanos = switch (type) {
            case "BONUS_POINTS" -> 1_500_000_000L;
            case "SPEED_DOUBLE", "DOTS_TO_FRUIT" -> 10_000_000_000L;
            default -> 1_200_000_000L;
        };
        if ("BONUS_POINTS".equals(type)) score += 1600;
        if ("DOTS_TO_FRUIT".equals(type)) fruitType = convertDotsToFruit();
        activeRandomEvent = new RandomEvent(
                id,
                type,
                fruitType,
                nowNanos + durationNanos
        );
    }

    private String convertDotsToFruit() {
        FruitDefinition definition = FRUIT_DEFINITIONS.get(random.nextInt(FRUIT_DEFINITIONS.size()));
        Set<String> occupied = new HashSet<>();
        fruits.forEach(fruit -> occupied.add(key(fruit.row(), fruit.col())));
        String fruitType = definition.type();
        int[][] grid = map.grid();
        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < grid[row].length; col++) {
                String cellKey = key(row, col);
                if (grid[row][col] != Tiles.FLOOR || collected.contains(cellKey)
                        || (row == this.row && col == this.col) || occupied.contains(cellKey)) continue;
                String id = runId + ":event:" + randomEventSequence + ":" + row + ":" + col;
                fruits.add(new Fruit(id, fruitType, row, col, definition.points(), definition.durationNanos()));
                randomEventFruitIds.add(id);
            }
        }
        return fruitType;
    }

    private void expireRandomEvent(long nowNanos) {
        if (activeRandomEvent == null || nowNanos < activeRandomEvent.expiresAtNanos()) return;
        fruits.removeIf(fruit -> randomEventFruitIds.contains(fruit.fruitId()));
        randomEventFruitIds.clear();
        activeRandomEvent = null;
        if (fruits.isEmpty()) spawnRandomFruit();
    }

    public boolean hasFruitEffect(String fruitType, long nowNanos) {
        Long expiry = fruitEffects.get(fruitType);
        if (expiry == null) return false;
        if (nowNanos >= expiry) {
            fruitEffects.remove(fruitType);
            return false;
        }
        return true;
    }

    public List<FruitEffect> activeFruitEffects(long nowNanos) {
        fruitEffects.entrySet().removeIf(entry -> nowNanos >= entry.getValue());
        Instant wallNow = Instant.now();
        return fruitEffects.entrySet().stream()
                .map(entry -> new FruitEffect(
                        entry.getKey(),
                        entry.getKey(),
                        wallNow.plusNanos(entry.getValue() - nowNanos).toString()
                ))
                .toList();
    }

    private void spawnRandomFruit() {
        Set<String> unavailable = new HashSet<>();
        unavailable.add(key(row, col));
        map.ghosts().forEach(ghost -> unavailable.add(key(ghost.row(), ghost.col())));
        fruits.forEach(fruit -> unavailable.add(key(fruit.row(), fruit.col())));

        List<Cell> available = new ArrayList<>();
        int[][] grid = map.grid();
        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < grid[row].length; col++) {
                if (grid[row][col] == Tiles.FLOOR && !unavailable.contains(key(row, col))) {
                    available.add(new Cell(row, col));
                }
            }
        }

        if (available.isEmpty()) return;

        FruitDefinition definition = FRUIT_DEFINITIONS.get(random.nextInt(FRUIT_DEFINITIONS.size()));
        Cell cell = available.get(random.nextInt(available.size()));
        fruits.add(new Fruit(
                runId + ":" + ++fruitSequence,
                definition.type(),
                cell.row(),
                cell.col(),
                definition.points(),
                definition.durationNanos()
        ));
    }

    private static String key(int row, int col) {
        return row + ":" + col;
    }

    private static long remainingMs(long deadlineNanos, long nowNanos) {
        long remaining = deadlineNanos - nowNanos;
        return remaining <= 0 ? 0 : (remaining + 999_999) / 1_000_000;
    }

    private record FruitDefinition(String type, int points, long durationNanos) {}

    public record Fruit(String fruitId, String fruitType, int row, int col, int points, long durationNanos) {}

    public record FruitPickup(String fruitId, String fruitType) {}

    public record FruitEffect(String id, String fruitType, String expiresAt) {}

    public record ActiveRandomEvent(String id, String type, String fruitType, String expiresAt) {}

    private record RandomEvent(String id, String type, String fruitType, long expiresAtNanos) {}
}
