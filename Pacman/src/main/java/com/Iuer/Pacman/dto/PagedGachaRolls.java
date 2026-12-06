package com.Iuer.Pacman.dto;

import java.util.List;

public record PagedGachaRolls(
        List<GachaRollResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages) {}