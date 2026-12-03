package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.OwnedSkin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OwnedSkinRepository extends JpaRepository<OwnedSkin, Long> {

    @Query("SELECT o.skinId FROM OwnedSkin o WHERE o.userId = :userId")
    List<String> findSkinIdsByUserId(@Param("userId") UUID userId);
}
