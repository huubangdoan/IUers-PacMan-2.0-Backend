package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.UserSkin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UserSkinRepository extends JpaRepository<UserSkin, Long> {

    // Skin của một người, mới nhận trước
    List<UserSkin> findByUserIdOrderByAcquiredAtDescIdDesc(UUID userId);

    boolean existsByUserIdAndSkinId(UUID userId, String skinId);

    @Modifying
    @Query(value = """
            INSERT INTO user_skins (user_id, skin_id, source)
            VALUES (:userId, :skinId, :source)
            ON CONFLICT (user_id, skin_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("userId") UUID userId,
                       @Param("skinId") String skinId,
                       @Param("source") String source);
}