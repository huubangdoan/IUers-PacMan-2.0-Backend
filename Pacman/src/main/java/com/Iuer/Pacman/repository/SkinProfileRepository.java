package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.SkinProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SkinProfileRepository extends JpaRepository<SkinProfile, UUID> {}
