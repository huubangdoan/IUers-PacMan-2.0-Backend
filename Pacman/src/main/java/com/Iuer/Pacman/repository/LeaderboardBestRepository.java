package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.LeaderboardBest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaderboardBestRepository extends JpaRepository<LeaderboardBest, Long> {
    Optional<LeaderboardBest> findByUserIdAndMapIdAndModeId(UUID userId, String mapId, String modeId);

    interface BestRow {
        UUID getUserId();
        Integer getScore();
        Integer getDurationSeconds();
        Instant getFinishedAt();
    }

    @Query(value = """
            SELECT b.user_id AS "userId",
                   b.score AS "score",
                   b.duration_seconds AS "durationSeconds",
                   b.finished_at AS "finishedAt"
            FROM leaderboard_best b
            WHERE b.map_id = :mapId AND b.mode_id = :modeId
            ORDER BY b.score DESC,
                     b.duration_seconds ASC,
                     b.finished_at ASC,
                     b.gameplay_result_id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<BestRow> findTopByMapAndMode(@Param("mapId") String mapId,
                                     @Param("modeId") String modeId,
                                     @Param("limit") int limit);
}
