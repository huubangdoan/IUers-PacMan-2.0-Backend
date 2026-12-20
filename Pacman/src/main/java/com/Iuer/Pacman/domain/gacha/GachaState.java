package com.Iuer.Pacman.domain.gacha;

import java.util.List;

// Trạng thái gacha/skin của một người chơi: điểm hiện có, skin đang chọn, skin đã sở hữu.
public record GachaState(long balance, long totalScore, String selected, List<String> owned) {}
