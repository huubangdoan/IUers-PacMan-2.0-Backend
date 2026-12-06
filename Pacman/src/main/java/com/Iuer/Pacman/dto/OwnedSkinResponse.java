package com.Iuer.Pacman.dto;

import java.time.Instant;

public record OwnedSkinResponse(
        String skinId,
        String name,
        String rarity,
        String source,
        Instant acquiredAt) {}