package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.LeaderboardBest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LeaderboardBestRepository extends JpaRepository<LeaderboardBest, Long> {
    Optional<LeaderboardBest> findByUserIdAndMapIdAndModeId(UUID userId, String mapId, String modeId);
}
