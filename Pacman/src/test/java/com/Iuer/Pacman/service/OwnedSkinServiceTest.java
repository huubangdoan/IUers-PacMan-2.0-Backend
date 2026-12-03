package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.OwnedSkinResponse;
import com.Iuer.Pacman.entity.Skin;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.entity.UserSkin;
import com.Iuer.Pacman.repository.SkinRepository;
import com.Iuer.Pacman.repository.UserRepository;
import com.Iuer.Pacman.repository.UserSkinRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OwnedSkinServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Mock UserSkinRepository userSkins;
    @Mock SkinRepository skins;
    @Mock UserRepository users;

    private OwnedSkinService service() {
        return new OwnedSkinService(userSkins, skins, users);
    }

    private User userWithId() {
        User u = mock(User.class);
        when(u.getId()).thenReturn(USER_ID);
        return u;
    }

    private UserSkin owned(String skinId, String source) {
        UserSkin u = new UserSkin();
        u.setUserId(USER_ID);
        u.setSkinId(skinId);
        u.setSource(source);
        u.setAcquiredAt(Instant.now());
        return u;
    }

    private Skin skin(String id, String name, String rarity) {
        Skin s = new Skin();
        s.setId(id);
        s.setName(name);
        s.setRarity(rarity);
        return s;
    }

    @Test
    void grantReturnsTrueWhenSkinIsNew() {
        when(skins.existsById("skin_gold")).thenReturn(true);
        when(userSkins.insertIfAbsent(USER_ID, "skin_gold", "GACHA")).thenReturn(1);

        assertTrue(service().grantSkin(USER_ID, " skin_gold ", " gacha "));
    }

    @Test
    void grantReturnsFalseWhenAlreadyOwned() {
        when(skins.existsById("skin_gold")).thenReturn(true);
        when(userSkins.insertIfAbsent(USER_ID, "skin_gold", "GACHA")).thenReturn(0);

        assertFalse(service().grantSkin(USER_ID, "skin_gold", "GACHA"));
    }

    @Test
    void grantRejectsSkinNotInCatalog() {
        when(skins.existsById("ghost")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service().grantSkin(USER_ID, "ghost", "GACHA"));
        verify(userSkins, never()).insertIfAbsent(any(), any(), any());
    }

    @Test
    void grantRejectsBlankSkinIdOrSource() {
        assertThrows(IllegalArgumentException.class, () -> service().grantSkin(USER_ID, " ", "GACHA"));
        assertThrows(IllegalArgumentException.class, () -> service().grantSkin(USER_ID, "skin_gold", " "));
        verifyNoInteractions(userSkins, skins);
    }

    @Test
    void grantRejectsMissingUserId() {
        assertThrows(IllegalArgumentException.class, () -> service().grantSkin(null, "skin_gold", "GACHA"));
        verifyNoInteractions(userSkins, skins);
    }

    @Test
    void ownsChecksRepository() {
        when(userSkins.existsByUserIdAndSkinId(USER_ID, "skin_gold")).thenReturn(true);

        assertTrue(service().owns(USER_ID, " skin_gold "));
    }

    @Test
    void listOwnedJoinsCatalogAndFallsBackWhenMissing() {
        User u = userWithId();
        UserSkin newest = owned("skin_new", "GACHA");
        UserSkin gone = owned("skin_gone", "REWARD");
        Skin catalogEntry = skin("skin_new", "New One", "EPIC");

        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(userSkins.findByUserIdOrderByAcquiredAtDescIdDesc(USER_ID)).thenReturn(List.of(newest, gone));
        when(skins.findAllById(any())).thenReturn(List.of(catalogEntry));

        List<OwnedSkinResponse> result = service().listOwned("player_a");

        assertEquals(2, result.size());
        assertEquals("New One", result.get(0).name());
        assertEquals("EPIC", result.get(0).rarity());
        assertEquals("skin_gone", result.get(1).name());   // không có trong danh mục thì dùng mã skin
        assertNull(result.get(1).rarity());
    }

    @Test
    void listOwnedIsEmptyWithoutTouchingCatalog() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(userSkins.findByUserIdOrderByAcquiredAtDescIdDesc(USER_ID)).thenReturn(List.of());

        assertTrue(service().listOwned("player_a").isEmpty());
        verifyNoInteractions(skins);
    }

    @Test
    void listOwnedRejectsUnknownUser() {
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service().listOwned("ghost"));
    }
}