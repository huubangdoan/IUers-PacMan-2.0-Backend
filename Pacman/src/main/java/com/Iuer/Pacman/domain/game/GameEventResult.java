package com.Iuer.Pacman.domain.game;

import java.util.List;

public record GameEventResult(
        String event,
        boolean accepted,
        int sequence,
        int row,
        int col,
        int score,
        int lives,
        List<String> collected,
        long wallHackRemainingMs,
        long invulnerabilityRemainingMs,
        List<PlayerState.Fruit> fruits,
        List<PlayerState.FruitEffect> effects,
        PlayerState.ActiveRandomEvent randomEvent,
        String nextRandomEventAt
) {}
