package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.LeaderboardEntry;
import com.Iuer.Pacman.entity.GameOutcome;
import com.Iuer.Pacman.entity.GameplayResult;
import com.Iuer.Pacman.entity.LeaderboardBest;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.GameplayResultRepository;
import com.Iuer.Pacman.repository.GameplayResultRepository.LeaderboardRow;
import com.Iuer.Pacman.repository.LeaderboardBestRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    private static final UUID ID_A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID ID_B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Mock GameplayResultRepository results;
    @Mock UserRepository users;
    @Mock LeaderboardBestRepository bestResults;

    private LeaderboardRow row(UUID userId, int score, int duration) {
        LeaderboardRow r = mock(LeaderboardRow.class);
        when(r.getUserId()).thenReturn(userId);
        when(r.getScore()).thenReturn(score);
        when(r.getDurationSeconds()).thenReturn(duration);
        return r;
    }

    private User user(UUID id, String name) {
        User u = mock(User.class);
        when(u.getId()).thenReturn(id);
        when(u.getUsername()).thenReturn(name);
        return u;
    }

    private GameplayResult result(int score, int duration, Instant finishedAt) {
        GameplayResult result = new GameplayResult();
        result.setUserId(ID_A);
        result.setMapName("map-a");
        result.setGameMode("mode-a");
        result.setGameVersion("1.0");
        result.setScore(score);
        result.setDurationSeconds(duration);
        result.setOutcome(GameOutcome.WIN);
        result.setEndedAt(finishedAt);
        return result;
    }

    @Test
    void assignsRanksAndUsernamesInOrder() {
        LeaderboardRow first = row(ID_B, 7000, 130);
        LeaderboardRow second = row(ID_A, 7000, 150);
        User userA = user(ID_A, "a");
        User userB = user(ID_B, "b");

        when(results.findTopPlayers(null, null, null, 10)).thenReturn(List.of(first, second));
        when(users.findAllById(any())).thenReturn(List.of(userA, userB));

        List<LeaderboardEntry> board = new LeaderboardService(results, users).top10(null, null, null);

        assertEquals(2, board.size());
        assertEquals(new LeaderboardEntry(1, "b", 7000, 130), board.get(0));
        assertEquals(new LeaderboardEntry(2, "a", 7000, 150), board.get(1));
    }

    @Test
    void blankFiltersBecomeNull() {
        when(results.findTopPlayers(null, null, null, 10)).thenReturn(List.of());
        when(users.findAllById(any())).thenReturn(List.of());

        assertEquals(0, new LeaderboardService(results, users).top10(" ", "", null).size());
    }

    @Test
    void unknownUserShowsPlaceholder() {
        LeaderboardRow only = row(ID_A, 100, 60);

        when(results.findTopPlayers(null, null, null, 10)).thenReturn(List.of(only));
        when(users.findAllById(any())).thenReturn(List.of());

        List<LeaderboardEntry> board = new LeaderboardService(results, users).top10(null, null, null);

        assertEquals("(unknown)", board.get(0).username());
    }

    @Test
    void leaderboardQueryRanksHighestScoresAndIncludesLosses() throws NoSuchMethodException {
        String query = GameplayResultRepository.class
                .getMethod("findTopPlayers", String.class, String.class, String.class, int.class)
                .getAnnotation(Query.class)
                .value();

        assertFalse(query.contains("g.outcome = 'WIN'"));
        assertTrue(query.contains("ORDER BY g.score DESC, g.duration_seconds ASC"));
    }

    @Test
    void fasterLowerScoreDoesNotReplaceHigherPersonalBest() {
        Instant slowFinish = Instant.parse("2026-12-12T00:03:00Z");
        Instant fastFinish = Instant.parse("2026-12-12T00:04:00Z");
        LeaderboardBest current = new LeaderboardBest(result(900, 150, slowFinish));
        when(bestResults.findByUserIdAndMapIdAndModeId(ID_A, "map-a", "mode-a"))
                .thenReturn(Optional.of(current));

        new LeaderboardService(results, users, bestResults)
                .recordBest(result(300, 75, fastFinish));

        assertEquals(150, current.getDurationSeconds());
        assertEquals(900, current.getScore());
    }

    @Test
    void higherScoringLossCanReplacePersonalBest() {
        Instant currentFinish = Instant.parse("2026-12-12T00:03:00Z");
        Instant lossFinish = Instant.parse("2026-12-12T00:04:00Z");
        LeaderboardBest current = new LeaderboardBest(result(500, 120, currentFinish));
        GameplayResult loss = result(700, 180, lossFinish);
        loss.setOutcome(GameOutcome.LOSE);
        when(bestResults.findByUserIdAndMapIdAndModeId(ID_A, "map-a", "mode-a"))
                .thenReturn(Optional.of(current));

        new LeaderboardService(results, users, bestResults).recordBest(loss);

        assertEquals(700, current.getScore());
        assertEquals(180, current.getDurationSeconds());
    }
}