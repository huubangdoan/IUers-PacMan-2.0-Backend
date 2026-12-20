package com.Iuer.Pacman.service;

import com.Iuer.Pacman.domain.game.GameEventResult;
import com.Iuer.Pacman.domain.game.PlayerState;

import com.Iuer.Pacman.domain.game.map.Tiles;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

@Service
public class GameEventService {
    private static final long WALL_HACK_DURATION_NANOS = 850_000_000L;

    private final RandomGenerator random = new SecureRandom();

    public GameEventResult process(
            PlayerState player,
            String event,
            String cause,
            int sequence,
            long nowNanos
    ) {
        synchronized (player) {
            if (!"RANDOM_EVENT_TICK".equals(event)) {
                player.processRandomEvents(nowNanos, false);
            }
            boolean accepted = sequence == player.sequence() + 1
                    && apply(player, event, cause, nowNanos);
            if (sequence == player.sequence() + 1) {
                player.advanceSequenceTo(sequence);
            }

            return new GameEventResult(
                    event,
                    accepted,
                    player.sequence(),
                    player.row(),
                    player.col(),
                    player.score(),
                    player.lives(),
                    List.copyOf(player.collected()),
                    player.wallHackRemainingMs(nowNanos),
                    player.invulnerabilityRemainingMs(nowNanos),
                    player.fruits(),
                    player.activeFruitEffects(nowNanos),
                    player.activeRandomEvent(nowNanos),
                    player.nextRandomEventAt(nowNanos)
            );
        }
    }

    private boolean apply(PlayerState player, String event, String cause, long nowNanos) {
        if (event == null) return false;
        int tile = player.map().grid()[player.row()][player.col()];
        return switch (event) {
            case "TELEPORT" -> tile == Tiles.TELEPORT && teleport(player);
            case "LIFE_LOST" -> loseLife(player, cause, tile, nowNanos);
            case "WALLHACK_ACTIVATED" -> {
                if (tile != Tiles.WALLHACK) yield false;
                player.activateWallHack(nowNanos + WALL_HACK_DURATION_NANOS);
                yield true;
            }
            case "RANDOM_EVENT_TICK" -> player.processRandomEventTick(nowNanos);
            default -> false;
        };
    }

    private boolean teleport(PlayerState player) {
        List<int[]> destinations = new ArrayList<>();
        int[][] grid = player.map().grid();
        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < grid[row].length; col++) {
                if (grid[row][col] == Tiles.FLOOR) destinations.add(new int[]{row, col});
            }
        }
        if (destinations.isEmpty()) return false;

        int[] destination = destinations.get(random.nextInt(destinations.size()));
        player.teleportTo(destination[0], destination[1]);
        return true;
    }

    private boolean loseLife(PlayerState player, String cause, int tile, long nowNanos) {
        if ("trap".equals(cause) && tile != Tiles.DEATH) return false;
        if (!"trap".equals(cause) && !"ghost".equals(cause)) return false;
        return player.loseLife(nowNanos);
    }
}
