package com.Iuer.Pacman.domain.gacha;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


public final class SkinCatalog {
    private SkinCatalog() {}

    private static final List<Skin> ALL = List.of(
            // COMMON
            new Skin("black", "Black", Rarity.COMMON),
            new Skin("blue", "Blue", Rarity.COMMON),
            new Skin("green", "Green", Rarity.COMMON),
            new Skin("grey", "Grey", Rarity.COMMON),
            new Skin("orange", "Orange", Rarity.COMMON),
            new Skin("pink", "Pink", Rarity.COMMON),
            new Skin("purple", "Purple", Rarity.COMMON),
            new Skin("red", "Red", Rarity.COMMON),
            new Skin("white", "White", Rarity.COMMON),
            new Skin("bang", "Huu Bang", Rarity.COMMON),
            new Skin("chau", "Phuong Chau", Rarity.COMMON),
            // RARE
            new Skin("fire", "Fire PacMan", Rarity.RARE),
            new Skin("ice", "Ice PacMan", Rarity.RARE),
            new Skin("devil", "Devil PacMan", Rarity.RARE),
            new Skin("lgbt", "LGBT PacMan", Rarity.RARE),
            new Skin("basketball", "Basketball PacMan", Rarity.RARE),
            new Skin("volleyball", "Volleyball PacMan", Rarity.RARE),
            new Skin("tennis", "Tennis PacMan", Rarity.RARE),
            new Skin("panda", "Panda PacMan", Rarity.RARE),
            new Skin("polar-bear", "Polar PacMan", Rarity.RARE),
            new Skin("brown-bear", "Brown PacMan", Rarity.RARE),
            new Skin("koala", "Koala PacMan", Rarity.RARE),
            new Skin("lime", "Lime PacMan", Rarity.RARE),
            new Skin("saiyan", "Saiyan PacMan", Rarity.RARE),
            new Skin("samurai", "Samurai PacMan", Rarity.RARE),
            new Skin("ghost", "Ghost PacMan", Rarity.RARE),
            // EPIC
            new Skin("thanos", "Thanos PacMan", Rarity.EPIC),
            new Skin("batman", "Bat-Man PacMan", Rarity.EPIC),
            new Skin("iron-man", "Iron-Man PacMan", Rarity.EPIC),
            new Skin("joker", "Joker PacMan", Rarity.EPIC)
    );

    private static final Map<String, Skin> BY_ID = new LinkedHashMap<>();
    static {
        for (Skin skin : ALL) {
            if (BY_ID.put(skin.id(), skin) != null) {
                throw new IllegalStateException("Trùng id skin: " + skin.id());
            }
        }
    }

    public static List<Skin> all() { return ALL; }

    public static Optional<Skin> find(String id) {
        return Optional.ofNullable(id == null ? null : BY_ID.get(id));
    }

    public static List<Skin> byRarity(Rarity rarity) {
        return ALL.stream().filter(s -> s.rarity() == rarity).toList();
    }
}
