package com.Iuer.Pacman.domain.game.map;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public final class ClassicMap {
    public static final String ID = "classic";

    private static final int[][] GRID = {
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,0,1},
            {1,0,0,1,0,0,0,1,0,0,0,1,0,0,0,1,0,0,1,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1},
            {1,0,1,0,0,1,0,0,0,1,0,0,0,1,0,0,0,1,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,0,1},
            {1,0,0,1,0,0,0,1,0,0,0,1,0,0,0,1,0,0,1,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1},
            {1,0,1,0,0,1,0,0,0,1,0,0,0,1,0,0,0,1,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,0,1},
            {1,0,0,1,0,0,0,1,0,0,0,1,0,0,0,1,0,0,1,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1,1,1,0,1},
            {1,0,1,0,0,1,0,0,0,1,0,0,0,1,0,0,0,1,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}
    };

    private ClassicMap() {}

    public static GameMap create() {
        // Thứ tự khóa giữ đúng như MapDefinition.features ở frontend
        Map<String, Map<String, Object>> features = new LinkedHashMap<>();
        features.put("dots", Map.of("points", 10));
        return new GameMap(ID, "Classic Maze", GRID, 10, 10, 10,
                List.of(
                        new GhostSpawn(1, 9, "blinky"),
                        new GhostSpawn(1, 11, "pinky"),
                        new GhostSpawn(19, 9, "inky"),
                        new GhostSpawn(19, 11, "clyde")),
                features);
    }
}