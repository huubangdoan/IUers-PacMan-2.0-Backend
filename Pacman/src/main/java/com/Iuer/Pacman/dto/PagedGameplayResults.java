package com.Iuer.Pacman.dto;

import java.util.List;

public record PagedGameplayResults(
        List<GameplayResultResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages) {}