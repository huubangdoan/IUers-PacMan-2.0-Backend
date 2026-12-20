package com.Iuer.Pacman.domain.game.map;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;


public final class MapRegistry {
    private static final Map<String, GameMap> MAPS = register(
            ClassicMap.create(), CompactMap.create(),
            FogMazeMap.create(), ChaoTilesMap.create(), MixMap.create());
    private static final Map<String, GameMode> MODES = modes(
            new GameMode("classic", ClassicMap.ID, 10),
            new GameMode("compact", CompactMap.ID, 10),
            new GameMode("fog", FogMazeMap.ID, 10),
            new GameMode("chaotiles", ChaoTilesMap.ID, 10),
            new GameMode("mix", MixMap.ID, 10));

    private MapRegistry() {}

    public static GameMode findMode(String id) {
        GameMode mode = MODES.get(id);
        if (mode == null) throw new IllegalArgumentException("Unknown game mode");
        return mode;
    }

    public static GameMap findMap(String id) {
        GameMap map = MAPS.get(id);
        if (map == null) throw new IllegalArgumentException("Unknown game map");
        return map;
    }

    public static Collection<GameMap> maps() {
        return MAPS.values();
    }

    private static Map<String, GameMap> register(GameMap... maps) {
        Map<String, GameMap> byId = new LinkedHashMap<>();
        for (GameMap map : maps) {
            MapValidator.validate(map);
            if (byId.put(map.id(), map) != null) {
                throw new IllegalStateException("Trùng id map: " + map.id());
            }
        }
        return Collections.unmodifiableMap(byId);
    }

    private static Map<String, GameMode> modes(GameMode... modes) {
        Map<String, GameMode> byId = new LinkedHashMap<>();
        for (GameMode mode : modes) {
            if (!MAPS.containsKey(mode.mapId())) {
                throw new IllegalStateException("Mode '" + mode.id() + "' refers to unknown map '" + mode.mapId() + "'");
            }
            if (byId.put(mode.id(), mode) != null) {
                throw new IllegalStateException("Trùng id mode: " + mode.id());
            }
        }
        return Collections.unmodifiableMap(byId);
    }
}
