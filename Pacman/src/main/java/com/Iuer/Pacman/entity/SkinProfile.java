package com.Iuer.Pacman.entity;

import jakarta.persistence.*;

import java.util.UUID;


@Entity
@Table(name = "skin_profiles")
public class SkinProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "selected_skin", nullable = false, length = 50)
    private String selectedSkin;

    protected SkinProfile() {}

    public SkinProfile(UUID userId, String selectedSkin) {
        this.userId = userId;
        this.selectedSkin = selectedSkin;
    }

    public UUID getUserId() { return userId; }
    public String getSelectedSkin() { return selectedSkin; }
    public void setSelectedSkin(String selectedSkin) { this.selectedSkin = selectedSkin; }
}
