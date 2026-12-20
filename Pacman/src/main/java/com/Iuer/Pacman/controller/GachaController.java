package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.domain.gacha.GachaException;
import com.Iuer.Pacman.domain.gacha.GachaRules;
import com.Iuer.Pacman.service.GachaService;
import com.Iuer.Pacman.domain.gacha.GachaState;
import com.Iuer.Pacman.domain.gacha.RollOutcome;
import com.Iuer.Pacman.domain.gacha.RollReport;
import com.Iuer.Pacman.domain.gacha.SkinCatalog;
import com.Iuer.Pacman.domain.gacha.Skin;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;


@RestController
@RequestMapping("/api")
public class GachaController {
    private final GachaService gachaService;

    public GachaController(GachaService gachaService) {
        this.gachaService = gachaService;
    }

    
    @GetMapping("/gacha/config")
    public Map<String, Object> config() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rollCost", GachaRules.ROLL_COST);
        body.put("refundCost", GachaRules.REFUND_COST);
        body.put("pullSizes", new TreeSet<>(GachaRules.ALLOWED_COUNTS));
        body.put("ratesPercent", Map.of(
                "epic", GachaRules.EPIC_PERCENT,
                "rare", GachaRules.RARE_PERCENT,
                "common", 100 - GachaRules.EPIC_PERCENT - GachaRules.RARE_PERCENT));
        body.put("defaultSkin", GachaRules.DEFAULT_SKIN_ID);
        body.put("skins", SkinCatalog.all().stream()
                .map(s -> Map.of("id", s.id(), "name", s.name(), "rarity", s.rarity().name()))
                .toList());
        return body;
    }

    
    @GetMapping("/gacha/me")
    public GachaState me(Authentication auth) {
        return gachaService.state(auth.getName());
    }

    
    @PostMapping("/gacha/roll")
    public Map<String, Object> roll(@RequestBody RollRequest request, Authentication auth) {
        RollReport report = gachaService.roll(auth.getName(), request.count(), request.idempotencyKey());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("count", report.count());
        body.put("cost", report.cost());
        body.put("refund", report.refund());
        body.put("balance", report.balance());
        body.put("results", report.results().stream().map(GachaController::toJson).toList());
        return body;
    }

    
    @PutMapping({"/gacha/selected", "/me/skin"})
    public Map<String, String> select(@RequestBody SelectRequest request, Authentication auth) {
        return Map.of("selected", gachaService.select(auth.getName(), request.skinId()));
    }

    @GetMapping("/cosmetics/catalog")
    public Map<String, Object> catalog() {
        return Map.of("skins", SkinCatalog.all().stream().map(GachaController::skinJson).toList());
    }

    @GetMapping("/me/inventory")
    public Map<String, Object> inventory(Authentication auth) {
        GachaState state = gachaService.state(auth.getName());
        return Map.of("balance", state.balance(), "totalScore", state.totalScore(),
                "selectedSkinId", state.selected(),
                "ownedSkins", state.owned().stream().map(id -> Map.of("skinId", id)).toList());
    }

    @ExceptionHandler(GachaException.class)
    public ResponseEntity<Map<String, String>> handle(GachaException e) {
        return ResponseEntity.status(e.status()).body(Map.of("message", e.getMessage(), "code", e.code()));
    }

    private static Map<String, Object> toJson(RollOutcome o) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("skinId", o.skin().id());
        json.put("name", o.skin().name());
        json.put("rarity", o.skin().rarity().name());
        json.put("duplicate", o.duplicate());
        return json;
    }

    private static Map<String, Object> skinJson(Skin skin) {
        return Map.of("id", skin.id(), "name", skin.name(), "rarity", skin.rarity().name());
    }

    public record RollRequest(int count, String idempotencyKey) {}

    public record SelectRequest(String skinId) {}
}
