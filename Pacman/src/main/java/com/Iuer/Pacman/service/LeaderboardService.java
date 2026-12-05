package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.LeaderboardEntry;
import com.Iuer.Pacman.dto.LeaderboardResponse;
import com.Iuer.Pacman.entity.GameOutcome;
import com.Iuer.Pacman.entity.GameplayResult;
import com.Iuer.Pacman.entity.LeaderboardBest;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.GameplayResultRepository;
import com.Iuer.Pacman.repository.GameplayResultRepository.LeaderboardRow;
import com.Iuer.Pacman.repository.LeaderboardBestRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LeaderboardService {

    public static final int TOP_N = 10;

    private final GameplayResultRepository results;
    private final UserRepository users;
    private final LeaderboardBestRepository bestResults;

    public LeaderboardService(GameplayResultRepository results, UserRepository users) {
        this(results, users, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public LeaderboardService(GameplayResultRepository results, UserRepository users,
                              LeaderboardBestRepository bestResults) {
        this.results = results;
        this.users = users;
        this.bestResults = bestResults;
    }

    public List<LeaderboardEntry> top10(String map, String mode, String version) {
        List<LeaderboardRow> rows = results.findTopPlayers(
                blankToNull(map), blankToNull(mode), blankToNull(version), TOP_N);

        List<UUID> ids = rows.stream().map(LeaderboardRow::getUserId).toList();
        Map<UUID, String> names = users.findAllById(ids).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        List<LeaderboardEntry> board = new ArrayList<>();
        int rank = 1;
        for (LeaderboardRow r : rows) {
            board.add(new LeaderboardEntry(
                    rank++,
                    names.getOrDefault(r.getUserId(), "(unknown)"),
                    r.getScore(),
                    r.getDurationSeconds()));
        }
        return board;
    }

    public List<LeaderboardResponse> top(String mapId, String modeId, int limit) {
        List<LeaderboardBestRepository.BestRow> rows = bestResults.findTopByMapAndMode(mapId, modeId, limit);
        List<UUID> ids = rows.stream().map(LeaderboardBestRepository.BestRow::getUserId).toList();
        Map<UUID, String> names = users.findAllById(ids).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        List<LeaderboardResponse> board = new ArrayList<>(rows.size());
        int rank = 1;
        for (LeaderboardBestRepository.BestRow row : rows) {
            board.add(new LeaderboardResponse(rank++, names.getOrDefault(row.getUserId(), "(unknown)"),
                    row.getScore(), row.getDurationSeconds(), row.getFinishedAt()));
        }
        return board;
    }

    public void recordBest(GameplayResult result) {
        if (result.getOutcome() != GameOutcome.WIN) return;

        LeaderboardBest current = bestResults.findByUserIdAndMapIdAndModeId(
                result.getUserId(), result.getMapName(), result.getGameMode()).orElse(null);
        if (current == null) {
            bestResults.save(new LeaderboardBest(result));
            return;
        }

        boolean better = result.getScore() > current.getScore()
                || (result.getScore() == current.getScore()
                    && result.getDurationSeconds() < current.getDurationSeconds())
                || (result.getScore() == current.getScore()
                    && result.getDurationSeconds() == current.getDurationSeconds()
                    && result.getEndedAt().isBefore(current.getFinishedAt()));
        if (better) {
            current.updateFrom(result);
            bestResults.save(current);
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
