package com.Iuer.Pacman.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "leaderboard_best",
        uniqueConstraints = @UniqueConstraint(name = "uk_leaderboard_best_user_map_mode",
                columnNames = {"user_id", "map_id", "mode_id"}),
        indexes = @Index(name = "idx_leaderboard_best_rank",
                columnList = "map_id, mode_id, score, duration_seconds, finished_at, gameplay_result_id"))
public class LeaderboardBest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "map_id", nullable = false, length = 50)
    private String mapId;

    @Column(name = "mode_id", nullable = false, length = 50)
    private String modeId;

    @Column(name = "game_version", nullable = false, length = 50)
    private String gameVersion;

    @Column(nullable = false)
    private int score;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "finished_at", nullable = false)
    private Instant finishedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gameplay_result_id", nullable = false)
    private GameplayResult gameplayResult;

    protected LeaderboardBest() {}

    public LeaderboardBest(GameplayResult result) {
        this.userId = result.getUserId();
        this.mapId = result.getMapName();
        this.modeId = result.getGameMode();
        this.gameVersion = result.getGameVersion();
        updateFrom(result);
    }

    public void updateFrom(GameplayResult result) {
        this.gameVersion = result.getGameVersion();
        this.score = result.getScore();
        this.durationSeconds = result.getDurationSeconds();
        this.finishedAt = result.getEndedAt();
        this.gameplayResult = result;
    }

    public UUID getUserId() { return userId; }
    public String getMapId() { return mapId; }
    public String getModeId() { return modeId; }
    public int getScore() { return score; }
    public int getDurationSeconds() { return durationSeconds; }
    public Instant getFinishedAt() { return finishedAt; }
    public Long getGameplayResultId() { return gameplayResult.getId(); }
}
