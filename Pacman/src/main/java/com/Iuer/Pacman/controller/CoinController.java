package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.service.CoinService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/coins")
public class CoinController {

    private final CoinService service;

    public CoinController(CoinService service) {
        this.service = service;
    }

    // GET /api/coins/balance
    @GetMapping("/balance")
    public ResponseEntity<?> balance(Authentication auth) {
        try {
            return ResponseEntity.ok(service.getBalance(auth.getName()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }

    // GET /api/coins/history?page=0&size=20&type=SPEND   (type tùy chọn: EARN, SPEND, REFUND)
    @GetMapping("/history")
    public ResponseEntity<?> history(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "type", required = false) String type,
            Authentication auth) {
        try {
            return ResponseEntity.ok(service.history(auth.getName(), page, size, type));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }
}