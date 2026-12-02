package com.Iuer.Pacman.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_skins")
public class UserSkin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "skin_id", nullable = false, updatable = false, length = 64)
    private String skinId;

    @Column(nullable = false, updatable = false, length = 20)
    private String source;

    @Column(name = "acquired_at", nullable = false, updatable = false)
    private Instant acquiredAt;

    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getSkinId() { return skinId; }
    public void setSkinId(String skinId) { this.skinId = skinId; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Instant getAcquiredAt() { return acquiredAt; }
    public void setAcquiredAt(Instant acquiredAt) { this.acquiredAt = acquiredAt; }
}