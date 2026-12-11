package com.Iuer.Pacman.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "owned_skins",
        uniqueConstraints = @UniqueConstraint(name = "uk_owned_skins_user_skin", columnNames = {"user_id", "skin_id"}))
public class OwnedSkin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "skin_id", nullable = false, length = 50)
    private String skinId;

    @Column(name = "acquired_at", nullable = false, updatable = false)
    private Instant acquiredAt = Instant.now();

    protected OwnedSkin() {}

    public OwnedSkin(UUID userId, String skinId) {
        this.userId = userId;
        this.skinId = skinId;
    }

    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getSkinId() { return skinId; }
    public Instant getAcquiredAt() { return acquiredAt; }
}
