package com.Iuer.Pacman.dto;

import java.time.Instant;

public record GachaRollResponse(
        Long id,
        String skinId,
        String rarity,
        String banner,
        int costCoins,
        Instant rolledAt) {}