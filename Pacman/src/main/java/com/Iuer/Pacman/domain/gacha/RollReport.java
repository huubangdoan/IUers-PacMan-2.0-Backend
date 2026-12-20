package com.Iuer.Pacman.domain.gacha;

import java.util.List;

public record RollReport(int count, long cost, long refund, long balance, List<RollOutcome> results) {}
