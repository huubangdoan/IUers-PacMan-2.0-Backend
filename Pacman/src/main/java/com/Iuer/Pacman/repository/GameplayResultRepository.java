package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.GameplayResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GameplayResultRepository extends JpaRepository<GameplayResult, Long> {

    interface LeaderboardRow {
        UUID getUserId();
        Integer getScore();
        Integer getDurationSeconds();
        Instant getFinishedAt();
    }

    @Query(value = """
            SELECT t.user_id          AS "userId",
                   t.score            AS "score",
                   t.duration_seconds AS "durationSeconds",
                   t.ended_at          AS "finishedAt"
            FROM (
                SELECT g.*,
                       ROW_NUMBER() OVER (
                           PARTITION BY g.user_id
                           ORDER BY g.score DESC, g.duration_seconds ASC, g.ended_at ASC, g.id ASC
                       ) AS rn
                FROM gameplay_results g
                WHERE (CAST(:map AS TEXT)     IS NULL OR g.map_name     = CAST(:map AS TEXT))
                  AND (CAST(:mode AS TEXT)    IS NULL OR g.game_mode    = CAST(:mode AS TEXT))
                  AND (CAST(:version AS TEXT) IS NULL OR g.game_version = CAST(:version AS TEXT))
            ) t
            WHERE t.rn = 1
            ORDER BY t.score DESC, t.duration_seconds ASC, t.ended_at ASC, t.user_id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<LeaderboardRow> findTopPlayers(@Param("map") String map,
                                        @Param("mode") String mode,
                                        @Param("version") String version,
                                        @Param("limit") int limit);

    // Lịch sử ván chơi của một người, mới nhất trước
    Page<GameplayResult> findByUserIdOrderByEndedAtDescIdDesc(UUID userId, Pageable pageable);

    // Một ván, chỉ khi thuộc về đúng người đó
    Optional<GameplayResult> findByIdAndUserId(Long id, UUID userId);

    // Dùng để tránh ghi nhận lặp cùng một lượt chơi từ WebSocket.
    Optional<GameplayResult> findByRunId(UUID runId);
}
