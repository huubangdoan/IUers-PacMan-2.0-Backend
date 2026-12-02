package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.service.GachaRollService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/gacha")
public class GachaController {

    private final GachaRollService service;

    public GachaController(GachaRollService service) {
        this.service = service;
    }

    // GET /api/gacha/history?page=0&size=20
    @GetMapping("/history")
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
}