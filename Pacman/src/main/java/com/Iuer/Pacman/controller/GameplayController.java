package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.dto.GameplayResultResponse;
import com.Iuer.Pacman.service.GameplayResultService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

@RestController
@RequestMapping("/api/game/results")
public class GameplayController {

    private final GameplayResultService service;

    public GameplayController(GameplayResultService service) {
        this.service = service;
    }

    // POST /api/game/results : không nhận kết quả từ client nữa
    @PostMapping
    public ResponseEntity<?> submit() {
        return ResponseEntity.status(410).body(Map.of(
                "message", "Kết quả ván do server tự ghi, không nhận từ client"));
    }

    // GET /api/game/results/me?page=0&size=20
    @GetMapping("/me")
    public ResponseEntity<?> myHistory(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            Authentication auth) {
        try {
            return ResponseEntity.ok(service.history(auth.getName(), page, size));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }

    // GET /api/game/results/{id}
    @GetMapping("/{id}")
    public ResponseEntity<?> getMine(@PathVariable("id") Long id, Authentication auth) {
        try {
            Optional<GameplayResultResponse> result = service.findMine(auth.getName(), id);
            return result.<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "Không tìm thấy ván chơi")));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }
}