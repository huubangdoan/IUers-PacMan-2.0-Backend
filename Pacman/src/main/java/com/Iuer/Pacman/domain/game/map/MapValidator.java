package com.Iuer.Pacman.domain.game.map;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class MapValidator {
    public static final int MAX_SIZE = 64;

    private MapValidator() {}

    public static void validate(GameMap map) {
        List<String> errors = check(map);
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Map '" + map.id() + "' không hợp lệ: " + errors.get(0));
        }
    }

    public static List<String> check(GameMap map) {
        List<String> errors = new java.util.ArrayList<>();
        if (map.id() == null || map.id().isBlank()) errors.add("thiếu id");
        if (map.name() == null || map.name().isBlank()) errors.add("thiếu tên");
        int[][] grid = map.grid();
        if (grid == null || grid.length == 0 || grid[0].length == 0) {
            errors.add("grid rỗng");
            return errors;
        }
        int rows = grid.length, cols = grid[0].length;
        if (rows > MAX_SIZE || cols > MAX_SIZE) errors.add("grid quá lớn (tối đa " + MAX_SIZE + "x" + MAX_SIZE + ")");
        for (int[] row : grid) {
            if (row.length != cols) {
                errors.add("grid phải là hình chữ nhật");
                return errors;
            }
        }

        boolean hasChaos = false;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int tile = grid[r][c];
                if (!Tiles.isKnown(tile)) errors.add("ô (" + r + "," + c + ") có giá trị " + tile + ", chỉ cho phép 0,1,2,7,8,9");
                if (Tiles.isChaos(tile)) hasChaos = true;
                boolean border = r == 0 || c == 0 || r == rows - 1 || c == cols - 1;
                if (border && !Tiles.isSolid(tile)) errors.add("viền map phải là tường, lỗi tại (" + r + "," + c + ")");
            }
        }
        if (!errors.isEmpty()) return errors;
        for (int r = 1; r < rows - 1; r++) for (int c = 1; c < cols - 1; c++) {
            if (grid[r][c] == Tiles.BORDER) errors.add("ô viền (2) chỉ được nằm ở rìa map, lỗi tại (" + r + "," + c + ")");
        }
        if (!errors.isEmpty()) return errors;

        if (map.pointsPerDot() <= 0) errors.add("pointsPerDot phải > 0");
        if (map.dotCount() == 0) errors.add("map không có dot nào");

        // Ô xuất phát phải là ô đường (0): không đứng sẵn trên ô chết/teleport/tường
        if (!isFloor(map, map.playerRow(), map.playerCol())) errors.add("ô xuất phát của Pacman phải là ô đường (0)");
        Set<String> used = new HashSet<>();
        used.add(map.playerRow() + ":" + map.playerCol());
        if (map.ghosts() == null || map.ghosts().isEmpty()) errors.add("map phải có ít nhất 1 ghost");
        else for (GhostSpawn ghost : map.ghosts()) {
            if (ghost.type() == null || ghost.type().isBlank()) errors.add("ghost thiếu type");
            if (!isFloor(map, ghost.row(), ghost.col())) {
                errors.add("ô xuất phát của ghost '" + ghost.type() + "' phải là ô đường (0)");
            } else if (!used.add(ghost.row() + ":" + ghost.col())) {
                errors.add("ghost '" + ghost.type() + "' trùng ô xuất phát với Pacman hoặc ghost khác");
            }
        }
        if (!errors.isEmpty()) return errors;

        // Mọi ô không phải tường phải nối được tới ô xuất phát (không có vùng bị cô lập)
        boolean[][] reachAll = flood(map, true);
        // Mọi dot phải ăn được mà KHÔNG phải bước lên ô chết (8), nếu không map không thể thắng
        boolean[][] reachSafe = flood(map, false);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int tile = grid[r][c];
                if (!Tiles.isSolid(tile) && !reachAll[r][c]) errors.add("ô (" + r + "," + c + ") không thể đi tới từ ô xuất phát");
                else if (tile == Tiles.FLOOR && !reachSafe[r][c]) errors.add("dot (" + r + "," + c + ") chỉ ăn được khi đi qua ô chết (8)");
            }
        }
        for (GhostSpawn ghost : map.ghosts() == null ? List.<GhostSpawn>of() : map.ghosts()) {
            if (isFloor(map, ghost.row(), ghost.col()) && !reachAll[ghost.row()][ghost.col()]) {
                errors.add("ghost '" + ghost.type() + "' bị cô lập khỏi Pacman");
            }
        }

        checkFeatures(map, hasChaos, errors);
        return errors;
    }

    private static void checkFeatures(GameMap map, boolean hasChaos, List<String> errors) {
        Map<String, Map<String, Object>> features = map.features();
        if (features == null) {
            errors.add("thiếu features");
            return;
        }
        Map<String, Object> fog = features.get("fog");
        if (fog != null && !(number(fog, "radius") > 0)) errors.add("fog.radius phải > 0");
        Map<String, Object> speed = features.get("playerSpeed");
        if (speed != null && !(number(speed, "multiplier") > 0)) errors.add("playerSpeed.multiplier phải > 0");
    }

    private static double number(Map<String, Object> feature, String key) {
        return feature.get(key) instanceof Number n ? n.doubleValue() : Double.NaN;
    }

    private static boolean[][] flood(GameMap map, boolean allowDeath) {
        int[][] grid = map.grid();
        boolean[][] seen = new boolean[grid.length][grid[0].length];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{map.playerRow(), map.playerCol()});
        seen[map.playerRow()][map.playerCol()] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int[] d : dirs) {
                int r = cur[0] + d[0], c = cur[1] + d[1];
                if (!map.isWalkable(r, c) || seen[r][c]) continue;
                if (!allowDeath && grid[r][c] == Tiles.DEATH) continue;
                seen[r][c] = true;
                queue.add(new int[]{r, c});
            }
        }
        return seen;
    }

    private static boolean isFloor(GameMap map, int row, int col) {
        return map.inBounds(row, col) && map.grid()[row][col] == Tiles.FLOOR;
    }
}
