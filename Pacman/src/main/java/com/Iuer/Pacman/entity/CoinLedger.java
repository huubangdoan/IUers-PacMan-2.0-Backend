package com.Iuer.Pacman.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "coin_ledger", indexes = @Index(name = "idx_coin_ledger_user", columnList = "user_id"))
public class CoinLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private long delta;

    @Column(nullable = false, length = 30)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected CoinLedger() {}

    public CoinLedger(UUID userId, long delta, String reason) {
        this.userId = userId;
        this.delta = delta;
        this.reason = reason;
    }

    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public long getDelta() { return delta; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}

