package com.Iuer.Pacman.domain.game.map;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FogMazeMap {
    public static final String ID = "fog";

    private static final int[][] GRID = {
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1},
            {1,0,0,0,1,0,0,0,0,0,1,0,0,0,0,0,1,0,0,0,1},
            {1,0,1,0,1,0,1,1,1,0,1,0,1,1,1,0,1,0,1,0,1},
            {1,0,1,0,0,0,0,0,1,0,0,0,1,0,0,0,0,0,1,0,1},
            {1,0,1,1,1,1,1,0,1,1,1,1,1,0,1,1,1,1,1,0,1},
            {1,0,0,0,0,0,1,0,0,0,0,0,0,0,1,0,0,0,0,0,1},
            {1,1,1,1,1,0,1,1,1,1,0,1,1,1,1,0,1,1,1,1,1},
            {1,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,1},
            {1,0,1,0,1,1,1,0,1,1,0,1,1,0,1,1,1,0,1,0,1},
            {1,0,0,0,0,0,0,0,1,0,0,0,1,0,0,0,0,0,0,0,1},
            {1,1,1,0,1,1,1,0,1,0,0,0,1,0,1,1,1,0,1,1,1},
            {1,0,0,0,0,0,1,0,1,1,1,1,1,0,1,0,0,0,0,0,1},
            {1,0,1,1,1,0,1,0,0,0,1,0,0,0,1,0,1,1,1,0,1},
            {1,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,1},
            {1,0,1,0,1,1,1,1,1,0,1,0,1,1,1,1,1,0,1,0,1},
            {1,0,0,0,1,0,0,0,1,0,1,0,1,0,0,0,1,0,0,0,1},
            {1,1,1,0,1,0,1,0,1,0,1,0,1,0,1,0,1,0,1,1,1},
            {1,0,0,0,0,0,1,0,0,0,0,0,0,0,1,0,0,0,0,0,1},
            {1,0,1,1,1,1,1,1,1,0,1,0,1,1,1,1,1,1,1,0,1},
            {1,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,1},
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}
    };

    private FogMazeMap() {}

    public static GameMap create() {
        Map<String, Map<String, Object>> features = new LinkedHashMap<>();
        features.put("dots", Map.of("points", 10));
        // Bán kính nhìn thấy (pixel, 1 ô = 32px); frontend đặt ở mép trên cùng của map
        features.put("fog", Map.of("radius", 130));
        return new GameMap(ID, "Fog Maze", GRID, 1, 1, 10,
                List.of(
                        new GhostSpawn(1, 19, "blinky"),
                        new GhostSpawn(19, 1, "pinky"),
                        new GhostSpawn(19, 19, "inky"),
                        new GhostSpawn(9, 10, "clyde")),
                features);
    }
}
