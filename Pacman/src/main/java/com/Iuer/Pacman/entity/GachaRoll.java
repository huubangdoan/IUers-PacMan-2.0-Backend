package com.Iuer.Pacman.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gacha_rolls")
public class GachaRoll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "skin_id", nullable = false, updatable = false, length = 64)
    private String skinId;

    @Column(updatable = false, length = 20)
    private String rarity;

    @Column(updatable = false, length = 50)
    private String banner;

    @Column(name = "cost_coins", nullable = false, updatable = false)
    private int costCoins;

    @Column(name = "rolled_at", nullable = false, updatable = false)
    private Instant rolledAt;

    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getSkinId() { return skinId; }
    public void setSkinId(String skinId) { this.skinId = skinId; }
    public String getRarity() { return rarity; }
    public void setRarity(String rarity) { this.rarity = rarity; }
    public String getBanner() { return banner; }
    public void setBanner(String banner) { this.banner = banner; }
    public int getCostCoins() { return costCoins; }
    public void setCostCoins(int costCoins) { this.costCoins = costCoins; }
    public Instant getRolledAt() { return rolledAt; }
    public void setRolledAt(Instant rolledAt) { this.rolledAt = rolledAt; }
}