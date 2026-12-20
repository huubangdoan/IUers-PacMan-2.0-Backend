package com.Iuer.Pacman.game;

import com.Iuer.Pacman.domain.game.GameMessages;
import com.Iuer.Pacman.domain.game.MoveRequest;
import com.Iuer.Pacman.domain.game.PlayerState;
import com.Iuer.Pacman.service.GameEventService;
import com.Iuer.Pacman.service.MoveService;

import com.Iuer.Pacman.domain.game.map.MapRegistry;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameEventServiceTest {
    private final GameEventService events = new GameEventService();

    @Test
    void teleportRequiresTeleportTileAndChoosesAFloorCell() {
        var map = MapRegistry.findMap("chaotiles");
        var player = new PlayerState("player", MapRegistry.findMode("chaotiles"), map, Instant.EPOCH, 0);

        var rejected = events.process(player, "TELEPORT", null, 1, 0);
        assertFalse(rejected.accepted());
        assertEquals(1, rejected.row());
        assertEquals(1, rejected.col());

        player.moveTo(4, 5);
        var accepted = events.process(player, "TELEPORT", null, 2, 0);

        assertTrue(accepted.accepted());
        assertEquals(0, map.grid()[accepted.row()][accepted.col()]);
    }

    @Test
    void trapLifeLossRespawnsAndSetsInvulnerability() {
        var map = MapRegistry.findMap("chaotiles");
        var player = new PlayerState("player", MapRegistry.findMode("chaotiles"), map, Instant.EPOCH, 0);
        player.moveTo(3, 10);

        var result = events.process(player, "LIFE_LOST", "trap", 1, 1_000_000_000L);

        assertTrue(result.accepted());
        assertEquals(2, result.lives());
        assertEquals(map.playerRow(), result.row());
        assertEquals(map.playerCol(), result.col());
        assertTrue(result.invulnerabilityRemainingMs() > 0);
    }

    @Test
    void wallHackEventAllowsAValidatedMoveThroughAWall() {
        var map = MapRegistry.findMap("chaotiles");
        var player = new PlayerState("player", MapRegistry.findMode("chaotiles"), map, Instant.EPOCH, 0);
        player.moveTo(10, 2);
        events.process(player, "WALLHACK_ACTIVATED", null, 1, 1_000_000_000L);

        var move = new MoveService(() -> 1_000_000_001L)
                .process(player, new MoveRequest(2, "right", 10, 3));

        assertTrue(move.accepted());
    }

    @Test
    void randomEventTickStartsAtThirtySecondsAndDoesNotOverlap() {
        var player = new PlayerState(
                "player",
                MapRegistry.findMode("classic"),
                MapRegistry.findMap("classic"),
                Instant.EPOCH,
                0
        );

        var started = events.process(player, "RANDOM_EVENT_TICK", null, 1, 30_000_000_000L);
        var overlapping = events.process(player, "RANDOM_EVENT_TICK", null, 2, 31_000_000_000L);

        assertTrue(started.accepted());
        assertNotNull(started.randomEvent());
        assertFalse(overlapping.accepted());
        assertEquals(started.randomEvent().id(), overlapping.randomEvent().id());
        assertNotNull(overlapping.nextRandomEventAt());

        var state = new GameMessages(new ObjectMapper()).state(started);
        assertEquals("RANDOM_EVENT_TICK", state.path("event").asText());
        assertTrue(state.path("fruits").isArray());
        assertTrue(state.path("randomEvent").isObject());
        assertFalse(state.path("nextRandomEventAt").asText().isBlank());
    }
}
