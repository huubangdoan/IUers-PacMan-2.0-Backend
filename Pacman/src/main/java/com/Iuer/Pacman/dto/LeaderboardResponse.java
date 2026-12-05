package com.Iuer.Pacman.dto;

import java.time.Instant;

public record LeaderboardResponse(
        int rank,
        String displayName,
        int score,
        int durationSeconds,
        Instant finishedAt
) {}
