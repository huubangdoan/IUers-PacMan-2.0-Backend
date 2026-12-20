package com.Iuer.Pacman.game;

import com.Iuer.Pacman.domain.game.Direction;
import com.Iuer.Pacman.domain.game.GameMessages;
import com.Iuer.Pacman.domain.game.MoveRateLimiter;
import com.Iuer.Pacman.domain.game.MoveRequest;
import com.Iuer.Pacman.domain.game.MoveResult;
import com.Iuer.Pacman.domain.game.PlayerState;
import com.Iuer.Pacman.service.MoveService;

import com.Iuer.Pacman.domain.game.map.GameMap;
import com.Iuer.Pacman.domain.game.map.GameMode;
import com.Iuer.Pacman.domain.game.map.GhostSpawn;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FruitGameplayTest {
    private static final long NOW = 1_000_000_000L;

    @Test
    void eachRunSpawnsOneRandomFruitOnAFloorTileAwayFromSpawns() {
        PlayerState player = newPlayer(noRandomEvents());

        assertEquals(1, player.fruits().size());
        assertTrue(Set.of("apple", "chilli", "watermelon", "durian", "kiwi", "dragonfruit")
                .contains(player.fruits().getFirst().fruitType()));
        assertTrue(player.fruits().stream().allMatch(fruit ->
                player.map().grid()[fruit.row()][fruit.col()] == 0
                        && !(fruit.row() == player.map().playerRow() && fruit.col() == player.map().playerCol())
                        && player.map().ghosts().stream().noneMatch(ghost ->
                                fruit.row() == ghost.row() && fruit.col() == ghost.col())
        ));
        var ready = new GameMessages(new ObjectMapper()).ready(player, 0);
        assertEquals(1, ready.path("fruits").size());
        assertFalse(ready.path("serverTime").asText().isBlank());
        assertFalse(ready.path("nextRandomEventAt").asText().isBlank());
    }

    @Test
    void chilliIncreasesOnlyTheServerMoveRefillRate() {
        MoveRateLimiter normal = new MoveRateLimiter(10, 1, 0);
        MoveRateLimiter boosted = new MoveRateLimiter(10, 1, 0);
        normal.tryConsume(0);
        boosted.tryConsume(0);

        assertFalse(normal.tryConsume(66_666_667L));
        assertTrue(boosted.tryConsume(66_666_667L, 1.5));
    }

    @Test
    void everyFruitPickupUsesItsConfiguredScoreAndEffectDuration() {
        Map<String, Integer> points = Map.of(
                "apple", 200,
                "chilli", 50,
                "watermelon", 0,
                "durian", 100,
                "kiwi", 150,
                "dragonfruit", 200
        );

        for (String fruitType : points.keySet()) {
            PlayerState player = newPlayer(fruitTypeRandom(fruitType));
            PlayerState.Fruit fruit = player.fruits().getFirst();
            MoveResult result = new MoveService(() -> NOW)
                    .process(player, moveOnto(player, fruit, 1, true));

            assertTrue(result.accepted());
            assertEquals(points.get(fruitType) + 10, result.score());
            assertEquals(1, result.fruits().size());
            assertNotEquals(fruit.fruitId(), result.fruits().getFirst().fruitId());
            if (fruitType.equals("durian")) {
                assertTrue(result.effects().isEmpty());
            } else {
                assertEquals(fruitType, result.effects().getFirst().fruitType());
                assertTrue(player.hasFruitEffect(fruitType, NOW + 4_999_999_999L));
                assertFalse(player.hasFruitEffect(fruitType, NOW + 5_000_000_000L));
            }
        }
    }

    @Test
    void acceptedMoveCollectsAppleAwardsPointsAndActivatesFiveSecondEffect() {
        PlayerState player = newPlayer(fruitTypeRandom("apple"));
        PlayerState.Fruit apple = player.fruits().getFirst();
        MoveRequest move = moveOnto(player, apple, 1, true);

        MoveResult result = new MoveService(() -> NOW).process(player, move);

        assertTrue(result.accepted());
        assertNotNull(result.pickedFruit());
        assertEquals("apple", result.pickedFruit().fruitType());
        assertEquals(210, result.score());
        assertEquals("apple", result.effects().getFirst().fruitType());
        assertTrue(player.hasFruitEffect("apple", NOW));
        assertFalse(player.hasFruitEffect("apple", NOW + 5_000_000_000L));
        assertFalse(result.fruits().stream().anyMatch(fruit -> fruit.fruitId().equals(apple.fruitId())));
        assertEquals(1, result.fruits().size());

        var message = new GameMessages(new ObjectMapper()).state(result, player.lives());
        assertFalse(message.path("effects").get(0).path("expiresAt").asText().isBlank());
        assertEquals("apple", message.path("pickedFruit").path("fruitType").asText());
        assertTrue(message.path("serverTime").asText().length() > 0);
    }

    @Test
    void rejectedMoveDoesNotCollectFruitOrAwardPoints() {
        PlayerState player = newPlayer(fruitTypeRandom("apple"));
        PlayerState.Fruit apple = player.fruits().getFirst();
        MoveRequest intendedMove = moveOnto(player, apple, 1, false);

        MoveResult result = new MoveService(() -> NOW).process(player, new MoveRequest(
                intendedMove.sequence(),
                "up",
                intendedMove.row(),
                intendedMove.col()
        ));

        assertFalse(result.accepted());
        assertEquals(0, result.score());
        assertEquals(1, result.fruits().size());
        assertFalse(player.hasFruitEffect("apple", NOW));
    }

    @Test
    void timedBonusEventAddsPointsAndIsIncludedInState() {
        PlayerState player = newPlayer(scriptedRandom(0, 0, 0));
        MoveResult result = new MoveService(() -> 30_000_000_000L)
                .process(player, new MoveRequest(1, "invalid", player.row(), player.col()));

        var message = new GameMessages(new ObjectMapper()).state(result, player.lives());

        assertEquals(1600, result.score());
        assertEquals("BONUS_POINTS", message.path("randomEvent").path("type").asText());
    }

    @Test
    void fruitPickupHasTenPercentChanceToStartAnEvent() {
        PlayerState player = newPlayer(scriptedRandom(0, 0, 9, 0));
        PlayerState.Fruit fruit = player.fruits().getFirst();
        MoveResult result = new MoveService(() -> NOW)
                .process(player, moveOnto(player, fruit, 1, true));

        assertEquals(1810, result.score());
        assertEquals("BONUS_POINTS", result.randomEvent().type());
    }

    @Test
    void fruitPickupDoesNotTriggerEventAtTenPercentBoundary() {
        PlayerState player = newPlayer(scriptedRandom(0, 0, 10));
        MoveResult result = new MoveService(() -> NOW)
                .process(player, moveOnto(player, player.fruits().getFirst(), 1, true));

        assertEquals(210, result.score());
        assertNull(result.randomEvent());
    }

    @Test
    void speedEventBoostIsActiveForItsTenSecondWindow() {
        PlayerState player = newPlayer(scriptedRandom(0, 0, 1));

        player.processRandomEvents(30_000_000_000L, false);

        assertTrue(player.hasRandomSpeedBoost(30_000_000_000L));
        assertFalse(player.hasRandomSpeedBoost(40_000_000_000L));
    }

    @Test
    void dotConversionCreatesTemporaryFruitAndRevertsToOneNormalFruit() {
        PlayerState player = newPlayer(scriptedRandom(0, 0, 2, 5));
        MoveService service = new MoveService(() -> 30_000_000_000L);
        MoveResult started = service.process(player,
                new MoveRequest(1, "invalid", player.row(), player.col()));

        assertTrue(started.fruits().size() > 1);
        assertEquals("dragonfruit", new GameMessages(new ObjectMapper())
                .state(started, player.lives()).path("randomEvent").path("fruitType").asText());

        assertTrue(started.fruits().stream().anyMatch(fruit -> fruit.row() == 3 && fruit.col() == 2));
        MoveResult picked = new MoveService(() -> 31_000_000_000L)
                .process(player, new MoveRequest(2, "left", 3, 2));
        assertEquals(started.fruits().size() - 1, picked.fruits().size());

        MoveResult expired = new MoveService(() -> 40_000_000_000L)
                .process(player, new MoveRequest(3, "invalid", player.row(), player.col()));

        assertEquals(1, expired.fruits().size());
        assertFalse(new GameMessages(new ObjectMapper()).state(expired, player.lives())
                .path("randomEvent").isObject());
    }

    @Test
    void expiredDotFruitCannotBeCollectedAfterItsEventDeadline() {
        PlayerState player = newPlayer(scriptedRandom(0, 0, 2, 5));
        new MoveService(() -> 30_000_000_000L)
                .process(player, new MoveRequest(1, "invalid", player.row(), player.col()));

        MoveResult result = new MoveService(() -> 40_000_000_000L)
                .process(player, new MoveRequest(2, "left", 3, 2));

        assertTrue(result.accepted());
        assertNull(result.pickedFruit());
        assertEquals(1, result.fruits().size());
    }

    private static MoveRequest moveOnto(PlayerState player, PlayerState.Fruit fruit, int sequence, boolean positionPlayer) {
        String direction = fruit.col() == 1 ? "left" : "right";
        int fromCol = fruit.col() == 1 ? fruit.col() + 1 : fruit.col() - 1;
        if (positionPlayer) player.teleportTo(fruit.row(), fromCol);
        return new MoveRequest(sequence, direction, fruit.row(), fruit.col());
    }

    private static PlayerState newPlayer(Random random) {
        int size = 7;
        int[][] grid = new int[size][size];
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                grid[row][col] = row == 0 || col == 0 || row == size - 1 || col == size - 1 ? 1 : 0;
            }
        }
        GameMap map = new GameMap(
                "test",
                "Test",
                grid,
                3,
                3,
                10,
                List.of(new GhostSpawn(1, 1, "blinky")),
                Map.of()
        );
        return new PlayerState(
                "player",
                new GameMode("test", "test", 10),
                map,
                Instant.EPOCH,
                0,
                random
        );
    }

    private static Random noRandomEvents() {
        return new Random(0) {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        };
    }

    private static Random fruitTypeRandom(String fruitType) {
        int fruitIndex = List.of("apple", "chilli", "watermelon", "durian", "kiwi", "dragonfruit")
                .indexOf(fruitType);
        return scriptedRandom(fruitIndex, 0, 99);
    }

    private static Random scriptedRandom(int... values) {
        return new Random(0) {
            private int index;

            @Override
            public int nextInt(int bound) {
                return Math.floorMod(values[index++ % values.length], bound);
            }
        };
    }
}
