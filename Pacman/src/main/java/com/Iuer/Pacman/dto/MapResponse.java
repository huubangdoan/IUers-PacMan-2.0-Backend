package com.Iuer.Pacman.dto;

import com.Iuer.Pacman.domain.game.map.Cell;
import com.Iuer.Pacman.domain.game.map.GameMap;
import com.Iuer.Pacman.domain.game.map.GhostSpawn;

import java.util.List;
import java.util.Map;


// Dữ liệu map trả về cho frontend. Cấu trúc và thứ tự khóa khớp với MapDefinition ở frontend:
// { id, name, grid, spawns: { player: {row,col}, ghosts: [{row,col,type}] }, features }

public record MapResponse(
        String id,
        String name,
        int[][] grid,
        Spawns spawns,
        Map<String, Map<String, Object>> features,
        Map<String, Object> fog
) {
    public record Spawns(Cell player, List<GhostSpawn> ghosts) {}

    public static MapResponse from(GameMap map) {
        // Frontend để "fog" ở mức trên cùng của map (ngoài features); map không có sương mù thì fog = null
        Map<String, Map<String, Object>> features = new java.util.LinkedHashMap<>(map.features());
        Map<String, Object> fog = features.remove("fog");
        return new MapResponse(
                map.id(),
                map.name(),
                map.grid(),
                new Spawns(map.playerCell(), map.ghosts()),
                features,
                fog
        );
    }
}
