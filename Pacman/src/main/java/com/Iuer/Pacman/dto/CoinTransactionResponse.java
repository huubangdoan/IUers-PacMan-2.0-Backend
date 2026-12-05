package com.Iuer.Pacman.dto;

import com.Iuer.Pacman.entity.CoinTransactionType;
import java.time.Instant;

public record CoinTransactionResponse(
        Long id,
        CoinTransactionType type,
        long amount,
        long balanceAfter,
        String reason,
        String refType,
        String refId,
        Long refundOf,
        Instant createdAt) {}