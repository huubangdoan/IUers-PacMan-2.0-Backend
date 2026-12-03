package com.Iuer.Pacman.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gacha_rolls",
        uniqueConstraints = @UniqueConstraint(name = "uk_gacha_roll_user_key", columnNames = {"user_id", "idempotency_key"}),
        indexes = @Index(name = "idx_gacha_roll_user_created", columnList = "user_id, created_at"))
public class GachaRoll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(nullable = false)
    private int count;

    @Column(nullable = false)
    private long cost;

    @Column(nullable = false)
    private long refund;

    @Column(nullable = false)
    private long balance;

    @Column(name = "results_json", nullable = false, columnDefinition = "text")
    private String resultsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected GachaRoll() {}

    public GachaRoll(UUID userId, String idempotencyKey, int count, long cost,
                     long refund, long balance, String resultsJson) {
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.count = count;
        this.cost = cost;
        this.refund = refund;
        this.balance = balance;
        this.resultsJson = resultsJson;
    }

    public UUID getUserId() { return userId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public int getCount() { return count; }
    public long getCost() { return cost; }
    public long getRefund() { return refund; }
    public long getBalance() { return balance; }
    public String getResultsJson() { return resultsJson; }
}
