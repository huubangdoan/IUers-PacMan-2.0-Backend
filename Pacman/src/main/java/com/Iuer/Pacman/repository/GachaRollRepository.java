package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.GachaRoll;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GachaRollRepository extends JpaRepository<GachaRoll, Long> {

    // Lịch sử quay của một người, mới nhất trước
    Page<GachaRoll> findByUserIdOrderByRolledAtDescIdDesc(UUID userId, Pageable pageable);
}