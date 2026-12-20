package com.Iuer.Pacman.domain.game.map;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MixMap {
    public static final String ID = "mix";

    private static final int[][] GRID = {
            {2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2},
            {2,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,2},
            {2,0,0,1,0,0,0,0,1,0,0,0,1,0,0,0,0,1,0,0,2},
            {2,0,1,1,0,1,1,1,1,0,8,0,1,1,1,1,0,1,1,0,2},
            {2,0,0,1,0,7,1,0,0,0,0,0,0,0,1,7,0,1,0,0,2},
            {2,0,0,0,0,0,1,0,1,0,0,0,1,0,1,0,0,0,0,0,2},
            {2,0,0,1,1,0,0,0,1,1,1,1,1,0,0,0,1,1,0,0,2},
            {2,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,2},
            {2,0,0,7,0,1,1,0,8,0,8,0,8,0,1,1,0,7,0,0,2},
            {2,0,1,1,0,0,1,0,0,0,0,0,0,0,1,0,0,1,1,0,2},
            {2,0,9,1,0,0,1,0,8,0,8,0,8,0,1,0,0,1,9,0,2},
            {2,0,1,1,0,0,1,0,0,0,0,0,0,0,1,0,0,1,1,0,2},
            {2,0,0,7,0,1,1,0,8,0,8,0,8,0,1,1,0,7,0,0,2},
            {2,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,2},
            {2,0,0,1,1,0,0,0,1,1,1,1,1,0,0,0,1,1,0,0,2},
            {2,0,0,0,0,0,1,0,1,0,0,0,1,0,1,0,0,0,0,0,2},
            {2,0,0,1,0,7,1,0,0,0,0,0,0,0,1,7,0,1,0,0,2},
            {2,0,1,1,0,1,1,1,1,0,8,0,1,1,1,1,0,1,1,0,2},
            {2,0,0,1,0,0,0,0,1,0,0,0,1,0,0,0,0,1,0,0,2},
            {2,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,2},
            {2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2,2}
    };

    private MixMap() {}

    public static GameMap create() {
        Map<String, Map<String, Object>> features = new LinkedHashMap<>();
        features.put("dots", Map.of("points", 10));
        // Bán kính nhìn thấy (pixel, 1 ô = 32px); frontend đặt ở mép trên cùng của map
        features.put("fog", Map.of("radius", 130));
        return new GameMap(ID, "Map Mix (Chao & Fog)", GRID, 1, 1, 10,
                List.of(
                        new GhostSpawn(1, 19, "blinky"),
                        new GhostSpawn(19, 1, "pinky"),
                        new GhostSpawn(19, 19, "inky"),
                        new GhostSpawn(9, 10, "clyde")),
                features);
    }
}
