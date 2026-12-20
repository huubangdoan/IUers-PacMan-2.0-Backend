package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.dto.LeaderboardEntry;
import com.Iuer.Pacman.dto.LeaderboardResponse;
import com.Iuer.Pacman.domain.game.map.GameMode;
import com.Iuer.Pacman.domain.game.map.MapRegistry;
import com.Iuer.Pacman.service.LeaderboardService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    // Backward-compatible route.
    @GetMapping("/api/leaderboard")
    public List<LeaderboardEntry> legacyTop10(
            @RequestParam(name = "map", required = false) String map,
            @RequestParam(name = "mode", required = false) String mode,
            @RequestParam(name = "version", required = false) String version) {
        return leaderboardService.top10(map, mode, version);
    }

    @GetMapping("/api/leaderboards/{mapId}")
    public List<LeaderboardResponse> top(
            @PathVariable String mapId,
            @RequestParam(name = "modeId", required = false) String modeId,
            @RequestParam(name = "limit", defaultValue = "10") int limit) {
        if (limit < 1 || limit > LeaderboardService.TOP_N) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "limit phải nằm trong khoảng 1 đến 10");
        }

        try {
            MapRegistry.findMap(mapId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Map không tồn tại");
        }
        String selectedMode = modeId == null || modeId.isBlank() ? mapId : modeId.trim();
        GameMode mode;
        try {
            mode = MapRegistry.findMode(selectedMode);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Mode không tồn tại");
        }
        if (!mode.mapId().equals(mapId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mode không thuộc map được yêu cầu");
        }
        return leaderboardService.top(mapId, selectedMode, limit);
    }
}
