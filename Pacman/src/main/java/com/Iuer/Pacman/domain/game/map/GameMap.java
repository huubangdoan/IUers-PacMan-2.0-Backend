package com.Iuer.Pacman.domain.game.map;

import java.util.List;
import java.util.Map;

public record GameMap(
        String id,
        String name,
        int[][] grid,
        int playerRow,
        int playerCol,
        int pointsPerDot,
        List<GhostSpawn> ghosts,
        Map<String, Map<String, Object>> features
) {
    public Cell playerCell() {
        return new Cell(playerRow, playerCol);
    }

    public boolean inBounds(int row, int col) {
        return row >= 0 && row < grid.length && col >= 0 && col < grid[row].length;
    }

    /** Ô đi được bình thường: mọi ô trong lưới trừ tường 1 và viền 2 (gồm cả ô chaos 7/8/9). */
    public boolean isWalkable(int row, int col) {
        return inBounds(row, col) && !Tiles.isSolid(grid[row][col]);
    }

    /** Chỉ ô đường (0) mới có dot; ô chaos không có dot. */
    public boolean hasDot(int row, int col) {
        return inBounds(row, col) && grid[row][col] == Tiles.FLOOR;
    }

    public int dotCount() {
        int count = 0;
        for (int[] line : grid) for (int tile : line) if (tile == Tiles.FLOOR) count++;
        return count;
    }
}
