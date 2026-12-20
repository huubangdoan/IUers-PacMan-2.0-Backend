package com.Iuer.Pacman.domain.game.map;

public final class Tiles {
    public static final int FLOOR = 0;     // đường đi, có dot
    public static final int WALL = 1;      // tường
    public static final int BORDER = 2;    // tường viền ngoài (chaotiles, mix) - frontend dùng giá trị 2
    public static final int TELEPORT = 7;  // dịch chuyển ngẫu nhiên tới một ô đường
    public static final int DEATH = 8;     // chạm vào là mất mạng
    public static final int WALLHACK = 9;  // nhặt để xuyên tường tạm thời

    private Tiles() {}

    public static boolean isSolid(int tile) {
        return tile == WALL || tile == BORDER;
    }

    public static boolean isChaos(int tile) {
        return tile == TELEPORT || tile == DEATH || tile == WALLHACK;
    }

    public static boolean isKnown(int tile) {
        return tile == FLOOR || tile == WALL || tile == BORDER || isChaos(tile);
    }
}
