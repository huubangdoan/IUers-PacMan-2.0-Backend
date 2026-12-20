package com.Iuer.Pacman.domain.gacha;

import java.util.Set;


public final class GachaRules {
    private GachaRules() {}

    public static final int ROLL_COST = 1600;
    public static final int REFUND_COST = 800;
    public static final Set<Integer> ALLOWED_COUNTS = Set.of(1, 10, 100);
    public static final int EPIC_PERCENT = 2;
    public static final int RARE_PERCENT = 18;
    public static final String DEFAULT_SKIN_ID = "default";

    public static long costOf(int count) {
        return (long) ROLL_COST * count;
    }
}
