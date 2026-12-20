package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.dto.MapResponse;
import com.Iuer.Pacman.domain.game.map.GameMap;
import com.Iuer.Pacman.domain.game.map.MapRegistry;
import com.Iuer.Pacman.domain.game.map.MapValidator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/maps")
public class MapController {

    /** Danh sách map server đang có. */
    @GetMapping
    public List<Map<String, Object>> list() {
        return MapRegistry.maps().stream().map(MapController::summary).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getMap(@PathVariable String id) {
        try {
            return ResponseEntity.ok(MapResponse.from(MapRegistry.findMap(id)));
        } catch (IllegalArgumentException exception) {
            // Frontend (api.js) đọc thông báo lỗi từ trường "message"
            return notFound(id);
        }
    }

    @GetMapping("/{id}/validation")
    public ResponseEntity<?> validation(@PathVariable String id) {
        try {
            GameMap map = MapRegistry.findMap(id);
            List<String> errors = MapValidator.check(map);
            Map<String, Object> body = summary(map);
            body.put("valid", errors.isEmpty());
            body.put("errors", errors);
            return ResponseEntity.ok(body);
        } catch (IllegalArgumentException exception) {
            return notFound(id);
        }
    }

    private static Map<String, Object> summary(GameMap map) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", map.id());
        body.put("name", map.name());
        body.put("rows", map.grid().length);
        body.put("cols", map.grid()[0].length);
        body.put("dots", map.dotCount());
        body.put("features", map.features().keySet());
        return body;
    }

    private static ResponseEntity<?> notFound(String id) {
        return ResponseEntity.status(404).body(Map.of("message", "Không tìm thấy map '" + id + "'"));
    }
}
