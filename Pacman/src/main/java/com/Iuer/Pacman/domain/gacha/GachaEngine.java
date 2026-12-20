package com.Iuer.Pacman.domain.gacha;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;


public final class GachaEngine {

    public List<RollOutcome> roll(int count, Set<String> ownedBefore, RandomGenerator rng) {
        Set<String> owned = new HashSet<>(ownedBefore);
        List<RollOutcome> outcomes = new ArrayList<>(count);
        boolean hasRareOrBetter = false;
        boolean hasEpic = false;

        for (int i = 0; i < count; i++) {
            Skin skin;
            if (count == 10 && i == 9 && !hasRareOrBetter) {
                skin = pick(Rarity.RARE, rng);
            } else if (count == 100 && i == 99 && !hasEpic) {
                skin = pick(Rarity.EPIC, rng);
            } else {
                skin = pickByRate(rng);
            }

            if (skin.rarity() != Rarity.COMMON) hasRareOrBetter = true;
            if (skin.rarity() == Rarity.EPIC) hasEpic = true;

            boolean duplicate = !owned.add(skin.id());
            outcomes.add(new RollOutcome(skin, duplicate));
        }
        return outcomes;
    }

    private Skin pickByRate(RandomGenerator rng) {
        int chance = rng.nextInt(100);
        Rarity rarity;
        if (chance < GachaRules.EPIC_PERCENT) {
            rarity = Rarity.EPIC;
        } else if (chance < GachaRules.EPIC_PERCENT + GachaRules.RARE_PERCENT) {
            rarity = Rarity.RARE;
        } else {
            rarity = Rarity.COMMON;
        }
        return pick(rarity, rng);
    }

    private Skin pick(Rarity rarity, RandomGenerator rng) {
        List<Skin> pool = SkinCatalog.byRarity(rarity);
        return pool.get(rng.nextInt(pool.size()));
    }
}
