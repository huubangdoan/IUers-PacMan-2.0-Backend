package com.Iuer.Pacman.dto;

import java.util.List;

public record PagedCoinTransactions(
        List<CoinTransactionResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages) {}