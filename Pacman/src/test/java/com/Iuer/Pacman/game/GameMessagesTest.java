package com.Iuer.Pacman.game;

import com.Iuer.Pacman.domain.game.GameMessages;

import com.Iuer.Pacman.entity.GameOutcome;
import com.Iuer.Pacman.entity.GameplayResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameMessagesTest {
    @Test
    void finishedAcknowledgesTheSavedOutcomeAndDuration() {
        GameplayResult result = new GameplayResult();
        result.setUserId(UUID.randomUUID());
        result.setMapName("map-1");
        result.setGameMode("normal");
        result.setGameVersion("1.0");
        result.setScore(1200);
        result.setDurationSeconds(83);
        result.setOutcome(GameOutcome.WIN);
        result.setEndedAt(Instant.parse("2026-12-12T00:00:00Z"));

        ObjectNode message = new GameMessages(new ObjectMapper())
                .finished(1200, 1800, Optional.of(result));

        assertEquals(true, message.get("saved").booleanValue());
        assertEquals("WON", message.get("result").textValue());
        assertEquals(83, message.get("durationSeconds").intValue());
        assertEquals("2026-12-12T00:00:00Z", message.get("finishedAt").textValue());
    }

    @Test
    void finishedReportsWhenNoScoreWasPersisted() {
        ObjectNode message = new GameMessages(new ObjectMapper())
                .finished(0, 0, Optional.empty());

        assertEquals(false, message.get("saved").booleanValue());
    }
}
