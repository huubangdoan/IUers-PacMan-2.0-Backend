package com.Iuer.Pacman.domain.game;

import com.Iuer.Pacman.entity.GameOutcome;
import com.Iuer.Pacman.entity.GameplayResult;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

/** Dựng và gửi các thông điệp server -> frontend (READY, STATE, FINISHED, ERROR). */
@Component
public class GameMessages {
    private final ObjectMapper objectMapper;

    public GameMessages(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ObjectNode ready(PlayerState player, long bestScore) {
        ObjectNode ready = objectMapper.createObjectNode()
                .put("type", "READY")
                .put("mapId", player.map().id())
                .put("modeId", player.mode().id())
                .put("row", player.row())
                .put("col", player.col())
                .put("sequence", player.sequence())
                .put("score", player.score())
                .put("bestScore", bestScore)
                .put("lives", player.lives())
                .put("serverTime", Instant.now().toString());
        addCollected(ready, player.collected());
        addFruits(ready, player.fruits());
        addEffects(ready, player.activeFruitEffects(System.nanoTime()));
        addRandomEvent(ready, player.activeRandomEvent(System.nanoTime()));
        ready.put("nextRandomEventAt", player.nextRandomEventAt(System.nanoTime()));
        return ready;
    }

    public ObjectNode state(MoveResult result, int lives) {
        ObjectNode state = objectMapper.createObjectNode()
                .put("type", "STATE")
                .put("sequence", result.sequence())
                .put("accepted", result.accepted())
                .put("row", result.row())
                .put("col", result.col())
                .put("score", result.score())
                .put("lives", lives)
                .put("serverTime", Instant.now().toString());
        addCollected(state, result.collected());
        addFruits(state, result.fruits());
        addEffects(state, result.effects());
        addRandomEvent(state, result.randomEvent());
        state.put("nextRandomEventAt", result.nextRandomEventAt());
        if (result.pickedFruit() != null) {
            state.set("pickedFruit", objectMapper.valueToTree(result.pickedFruit()));
        }
        return state;
    }

    public ObjectNode state(GameEventResult result) {
        ObjectNode state = objectMapper.createObjectNode()
                .put("type", "STATE")
                .put("sequence", result.sequence())
                .put("accepted", result.accepted())
                .put("row", result.row())
                .put("col", result.col())
                .put("score", result.score())
                .put("lives", result.lives())
                .put("event", result.event())
                .put("wallHackRemainingMs", result.wallHackRemainingMs())
                .put("invulnerabilityRemainingMs", result.invulnerabilityRemainingMs())
                .put("serverTime", Instant.now().toString())
                .put("nextRandomEventAt", result.nextRandomEventAt());
        addCollected(state, result.collected());
        addFruits(state, result.fruits());
        addEffects(state, result.effects());
        addRandomEvent(state, result.randomEvent());
        return state;
    }

    public ObjectNode finished(int score, long bestScore, Optional<GameplayResult> savedResult) {
        ObjectNode finished = objectMapper.createObjectNode()
                .put("type", "FINISHED")
                .put("score", score)
                .put("bestScore", bestScore);
        if (savedResult.isPresent()) {
            GameplayResult result = savedResult.get();
            finished.put("saved", true)
                    .put("result", result.getOutcome() == GameOutcome.WIN ? "WON" : "LOST")
                    .put("durationSeconds", result.getDurationSeconds())
                    .put("finishedAt", result.getEndedAt().toString());
        } else {
            finished.put("saved", false);
        }
        return finished;
    }

    public ObjectNode error(String text) {
        return objectMapper.createObjectNode().put("type", "ERROR").put("message", text);
    }

    public void send(WebSocketSession socket, JsonNode payload) throws IOException {
        if (socket.isOpen()) socket.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
    }

    public void sendError(WebSocketSession socket, String text) throws IOException {
        send(socket, error(text));
    }

    private void addCollected(ObjectNode message, Collection<String> cells) {
        var array = message.putArray("collected");
        cells.forEach(array::add);
    }

    private void addFruits(ObjectNode message, Collection<PlayerState.Fruit> fruits) {
        message.set("fruits", objectMapper.valueToTree(fruits.stream()
                .map(fruit -> new FruitMessage(
                        fruit.fruitId(),
                        fruit.fruitType(),
                        fruit.row(),
                        fruit.col()
                ))
                .toList()));
    }

    private void addEffects(ObjectNode message, Collection<PlayerState.FruitEffect> effects) {
        message.set("effects", objectMapper.valueToTree(effects));
    }

    private void addRandomEvent(ObjectNode message, PlayerState.ActiveRandomEvent event) {
        if (event == null) message.putNull("randomEvent");
        else message.set("randomEvent", objectMapper.valueToTree(event));
    }

    private record FruitMessage(String fruitId, String fruitType, int row, int col) {}
}
