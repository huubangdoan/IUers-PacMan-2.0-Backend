package com.Iuer.Pacman.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Lightweight root health endpoint so external uptime/cron pings to "/" succeed without auth.
 */
@RestController
public class RootController {

    @GetMapping("/")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
