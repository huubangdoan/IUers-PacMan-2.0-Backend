package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.GachaRoll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GachaRollRepository extends JpaRepository<GachaRoll, Long> {

    Optional<GachaRoll> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
}
