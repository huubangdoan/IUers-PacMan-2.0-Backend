package com.Iuer.Pacman.game.map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MapRegistryTest {
    @Test
    void chaoAndMixMapsContainTheFrontendTrapTiles() {
        assertEquals(Tiles.DEATH, MapRegistry.findMap("chaotiles").grid()[3][10]);
        assertEquals(Tiles.DEATH, MapRegistry.findMap("chaotiles").grid()[17][10]);
        assertEquals(Tiles.DEATH, MapRegistry.findMap("mix").grid()[3][10]);
        assertEquals(Tiles.DEATH, MapRegistry.findMap("mix").grid()[17][10]);
    }
}
