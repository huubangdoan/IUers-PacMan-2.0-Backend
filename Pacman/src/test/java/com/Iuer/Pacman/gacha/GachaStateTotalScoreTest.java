package com.Iuer.Pacman.gacha;

import com.Iuer.Pacman.domain.gacha.GachaState;
import com.Iuer.Pacman.service.GachaService;
import com.Iuer.Pacman.service.GachaStore;

import com.Iuer.Pacman.controller.GachaController;
import com.Iuer.Pacman.repository.GachaRollRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GachaStateTotalScoreTest {
    private static final UUID USER_ID =
            UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Test
    void stateKeepsLifetimeScoreSeparateFromSpendableBalance() {
        GachaStore store = mock(GachaStore.class);
        when(store.lockUser("player")).thenReturn(USER_ID);
        when(store.totalGameScore("player")).thenReturn(5200L);
        when(store.ledgerSum(USER_ID)).thenReturn(-1600L);
        when(store.selectedSkin(USER_ID)).thenReturn("black");
        when(store.ownedSkinIds(USER_ID)).thenReturn(Set.of("black"));

        GachaState state = new GachaService(
                store,
                mock(GachaRollRepository.class),
                new ObjectMapper()
        ).state("player");

        assertEquals(5200L, state.totalScore());
        assertEquals(3600L, state.balance());
    }

    @Test
    void inventoryExposesLifetimeScoreToTheHud() {
        GachaStore store = mock(GachaStore.class);
        when(store.lockUser("player")).thenReturn(USER_ID);
        when(store.totalGameScore("player")).thenReturn(5200L);
        when(store.ledgerSum(USER_ID)).thenReturn(-1600L);
        when(store.selectedSkin(USER_ID)).thenReturn("black");
        when(store.ownedSkinIds(USER_ID)).thenReturn(Set.of("black"));
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("player");

        var inventory = new GachaController(new GachaService(
                store,
                mock(GachaRollRepository.class),
                new ObjectMapper()
        )).inventory(authentication);

        assertEquals(5200L, inventory.get("totalScore"));
        assertEquals(3600L, inventory.get("balance"));
    }
}
