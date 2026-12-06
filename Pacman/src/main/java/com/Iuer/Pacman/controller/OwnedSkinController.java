package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.service.OwnedSkinService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/skins")
public class OwnedSkinController {

    private final OwnedSkinService service;

    public OwnedSkinController(OwnedSkinService service) {
        this.service = service;
    }

    // GET /api/skins/owned
    @GetMapping("/owned")
    public ResponseEntity<?> myOwnedSkins(Authentication auth) {
        try {
            return ResponseEntity.ok(service.listOwned(auth.getName()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }
}