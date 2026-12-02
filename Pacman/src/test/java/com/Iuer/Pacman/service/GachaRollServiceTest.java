package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.GachaRollResponse;
import com.Iuer.Pacman.dto.PagedGachaRolls;
import com.Iuer.Pacman.entity.GachaRoll;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.GachaRollRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GachaRollServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Mock GachaRollRepository rolls;
    @Mock UserRepository users;

    private GachaRollService service() {
        return new GachaRollService(rolls, users);
    }

    private User userWithId() {
        User u = mock(User.class);
        when(u.getId()).thenReturn(USER_ID);
        return u;
    }

    private GachaRoll roll(String skinId, String rarity) {
        GachaRoll r = new GachaRoll();
        r.setUserId(USER_ID);
        r.setSkinId(skinId);
        r.setRarity(rarity);
        r.setCostCoins(100);
        r.setRolledAt(Instant.now());
        return r;
    }

    @Test
    void recordRollSavesEntryWithServerTimestamp() {
        when(rolls.save(any(GachaRoll.class))).thenAnswer(inv -> inv.getArgument(0));

        GachaRollResponse response = service().recordRoll(USER_ID, " skin_gold ", "EPIC", "standard", 100);

        ArgumentCaptor<GachaRoll> captor = ArgumentCaptor.forClass(GachaRoll.class);
        verify(rolls).save(captor.capture());
        GachaRoll saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertEquals("skin_gold", saved.getSkinId());
        assertEquals("EPIC", saved.getRarity());
        assertEquals("standard", saved.getBanner());
        assertEquals(100, saved.getCostCoins());
        assertNotNull(saved.getRolledAt());
        assertEquals("skin_gold", response.skinId());
    }

    @Test
    void blankOptionalFieldsBecomeNull() {
        when(rolls.save(any(GachaRoll.class))).thenAnswer(inv -> inv.getArgument(0));

        service().recordRoll(USER_ID, "skin_1", " ", "", 0);

        ArgumentCaptor<GachaRoll> captor = ArgumentCaptor.forClass(GachaRoll.class);
        verify(rolls).save(captor.capture());
        assertNull(captor.getValue().getRarity());
        assertNull(captor.getValue().getBanner());
    }

    @Test
    void rejectsBlankSkinId() {
        assertThrows(IllegalArgumentException.class,
                () -> service().recordRoll(USER_ID, " ", "EPIC", "standard", 100));
        verifyNoInteractions(rolls);
    }

    @Test
    void rejectsNegativeCost() {
        assertThrows(IllegalArgumentException.class,
                () -> service().recordRoll(USER_ID, "skin_1", "EPIC", "standard", -1));
        verifyNoInteractions(rolls);
    }

    @Test
    void historyClampsPageSizeToMax() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(rolls.findByUserIdOrderByRolledAtDescIdDesc(eq(USER_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service().history("player_a", -3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(rolls).findByUserIdOrderByRolledAtDescIdDesc(eq(USER_ID), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(100, captor.getValue().getPageSize());
    }

    @Test
    void historyKeepsRepositoryOrderAndReportsTotals() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        GachaRoll newer = roll("skin_new", "RARE");
        GachaRoll older = roll("skin_old", "COMMON");
        when(rolls.findByUserIdOrderByRolledAtDescIdDesc(eq(USER_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(newer, older), PageRequest.of(0, 20), 2));

        PagedGachaRolls result = service().history("player_a", 0, 20);

        assertEquals(2, result.items().size());
        assertEquals("skin_new", result.items().get(0).skinId());
        assertEquals("skin_old", result.items().get(1).skinId());
        assertEquals(2, result.totalItems());
    }

    @Test
    void unknownUserIsRejected() {
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service().history("ghost", 0, 20));
    }
}