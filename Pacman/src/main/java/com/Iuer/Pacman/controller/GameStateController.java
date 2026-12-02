package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.service.GameStateService;
import com.Iuer.Pacman.state.GameStateResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/game/state")
public class GameStateController {
    private final GameStateService gameStateService;

    public GameStateController(GameStateService gameStateService) {
        this.gameStateService = gameStateService;
    }

    @GetMapping
    public GameStateResponse getState(Principal principal) {
        return gameStateService.getState(principal.getName());
    }

    @PostMapping("/session")
    public ResponseEntity<?> startOrReset() {
        return locked();
    }

    @PostMapping("/events")
    public ResponseEntity<?> applyEvent() {
        return locked();
    }

    private static ResponseEntity<Map<String, String>> locked() {
        return ResponseEntity.status(410).body(Map.of(
                "message", "Trạng thái effect do server tự quản lý, không nhận từ client"));
    }
}
