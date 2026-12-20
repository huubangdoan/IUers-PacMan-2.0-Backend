package com.Iuer.Pacman.controller;

import com.Iuer.Pacman.domain.game.GameMessages;
import com.Iuer.Pacman.domain.game.MoveRequest;
import com.Iuer.Pacman.domain.game.PlayerState;
import com.Iuer.Pacman.service.GameEventService;
import com.Iuer.Pacman.service.GameResultService;
import com.Iuer.Pacman.service.MoveService;

import com.Iuer.Pacman.entity.GameplayResult;
import com.Iuer.Pacman.domain.game.map.GameMap;
import com.Iuer.Pacman.domain.game.map.GameMode;
import com.Iuer.Pacman.domain.game.map.MapRegistry;

import com.Iuer.Pacman.security.DenyListService;
import com.Iuer.Pacman.repository.GameScoreRepository;
import com.Iuer.Pacman.security.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;


@Component
public class GameWebSocketHandlerV2 extends TextWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(GameWebSocketHandlerV2.class);

    private final ObjectMapper objectMapper;
    private final JwtUtil jwtUtil;
    private final DenyListService denyList;
    private final GameScoreRepository gameScoreRepository;
    private final MoveService moveService;
    private final GameEventService gameEventService;
    private final GameMessages messages;
    private final GameResultService resultService;
    private final ConcurrentHashMap<String, PlayerState> sessions = new ConcurrentHashMap<>();

    public GameWebSocketHandlerV2(
            ObjectMapper objectMapper,
            JwtUtil jwtUtil,
            DenyListService denyList,
            GameScoreRepository gameScoreRepository,
            MoveService moveService,
            GameEventService gameEventService,
            GameMessages messages,
            GameResultService resultService
    ) {
        this.objectMapper = objectMapper;
        this.jwtUtil = jwtUtil;
        this.denyList = denyList;
        this.gameScoreRepository = gameScoreRepository;
        this.moveService = moveService;
        this.gameEventService = gameEventService;
        this.messages = messages;
        this.resultService = resultService;
    }

    @Override
    protected void handleTextMessage(WebSocketSession socket, TextMessage message) throws Exception {
        JsonNode request;
        try {
            request = objectMapper.readTree(message.getPayload());
        } catch (Exception exception) {
            messages.sendError(socket, "Invalid JSON message");
            return;
        }

        PlayerState player = sessions.get(socket.getId());
        String type = request.path("type").asText();
        if (player == null) {
            if (!"AUTH".equals(type)) {
                messages.sendError(socket, "Authenticate before sending game actions");
                socket.close(CloseStatus.POLICY_VIOLATION);
                return;
            }
            authenticate(socket, request);
            return;
        }

        switch (type) {
            case "MOVE" -> messages.send(socket, messages.state(
                    moveService.process(player, MoveRequest.from(request)),
                    player.lives()
            ));
            case "TELEPORT", "LIFE_LOST", "WALLHACK_ACTIVATED", "RANDOM_EVENT_TICK" -> messages.send(socket, messages.state(
                    gameEventService.process(
                            player,
                            type,
                            request.path("cause").asText(),
                            request.path("sequence").asInt(-1),
                            System.nanoTime()
                    )
            ));
            case "FINISH" -> finish(socket, player);
            default -> messages.sendError(socket, "Unsupported game message");
        }
    }

    private void authenticate(WebSocketSession socket, JsonNode request) throws IOException {
        String token = request.path("token").asText();
        if (token.isBlank() || !jwtUtil.validateToken(token)) {
            messages.sendError(socket, "Invalid or expired token");
            socket.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        Claims claims = jwtUtil.extractAllClaims(token);
        if (claims.getSubject() == null || claims.getId() == null
                || denyList.isDenied(claims.getId())
                || denyList.isIssuedBeforeRevoke(claims.getSubject(), claims.getIssuedAt())) {
            messages.sendError(socket, "Token has been revoked");
            socket.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        String modeId = request.path("modeId").asText("classic");
        String requestedMapId = request.path("mapId").asText("classic");
        GameMode mode;
        GameMap map;
        try {
            mode = MapRegistry.findMode(modeId);
            map = MapRegistry.findMap(mode.mapId());
        } catch (IllegalArgumentException exception) {
            messages.sendError(socket, exception.getMessage());
            socket.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        if (!requestedMapId.equals(map.id())) {
            messages.sendError(socket, "Game mode does not match the selected map");
            socket.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        // Đồng hồ ván bắt đầu từ lúc server chấp nhận AUTH
        PlayerState player = new PlayerState(claims.getSubject(), mode, map, Instant.now(), System.nanoTime());
        sessions.put(socket.getId(), player);
        long bestScore = gameScoreRepository.findBestScoreByUsername(player.username());
        messages.send(socket, messages.ready(player, bestScore));
    }

    private void finish(WebSocketSession socket, PlayerState player) throws IOException {
        Optional<GameplayResult> savedResult;
        try {
            savedResult = saveOnce(player);
        } catch (Exception e) {
            // Lưu lỗi: giữ nguyên phiên và chưa đánh dấu xong, để client gửi FINISH lại được
            log.error("Không lưu được kết quả ván của {}", player.username(), e);
            messages.sendError(socket, "Không lưu được kết quả ván, vui lòng thử lại");
            return;
        }
        long bestScore = gameScoreRepository.findBestScoreByUsername(player.username());
        messages.send(socket, messages.finished(player.score(), bestScore, savedResult));
        sessions.remove(socket.getId());
        socket.close(CloseStatus.NORMAL);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession socket, CloseStatus status) {
        PlayerState player = sessions.remove(socket.getId());
        if (player != null) {
            try {
                saveOnce(player);
            } catch (Exception e) {
                log.error("Không lưu được kết quả ván (mất kết nối) của {}", player.username(), e);
            }
        }
    }

    
    private Optional<GameplayResult> saveOnce(PlayerState player) {
        synchronized (player) {
            if (player.isFinished()) return Optional.empty();
            Optional<GameplayResult> savedResult = resultService.finishRun(player);
            player.markFinished();
            return savedResult;
        }
    }
}