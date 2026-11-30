package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.GameplayResultResponse;
import com.Iuer.Pacman.dto.SubmitResultRequest;
import com.Iuer.Pacman.entity.GameOutcome;
import com.Iuer.Pacman.entity.GameplayResult;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.GameplayResultRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameplayResultServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Mock GameplayResultRepository results;
    @Mock UserRepository users;

    private GameplayResultService service() {
        return new GameplayResultService(results, users);
    }

    private SubmitResultRequest request(int score, int durationSeconds, long actualSeconds) {
        Instant end = Instant.now().minusSeconds(1);
        return new SubmitResultRequest("classic", "solo", "1.0", score, durationSeconds,
                GameOutcome.WIN, end.minusSeconds(actualSeconds), end);
    }

    private User userWithId() {
        User u = mock(User.class);
        when(u.getId()).thenReturn(USER_ID);
        return u;
    }

    @Test
    void submitSavesResultForTheLoggedInUser() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(results.save(any(GameplayResult.class))).thenAnswer(inv -> inv.getArgument(0));

        GameplayResultResponse response = service().submit("player_a", request(5000, 120, 120));

        ArgumentCaptor<GameplayResult> captor = ArgumentCaptor.forClass(GameplayResult.class);
        verify(results).save(captor.capture());
        GameplayResult saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertEquals("classic", saved.getMapName());
        assertEquals(5000, saved.getScore());
        assertEquals(120, saved.getDurationSeconds());
        assertEquals(GameOutcome.WIN, saved.getOutcome());
        assertEquals(5000, response.score());
    }

    @Test
    void rejectsNegativeScore() {
        assertThrows(IllegalArgumentException.class,
                () -> service().submit("player_a", request(-1, 120, 120)));
        verifyNoInteractions(results);
    }

    @Test
    void rejectsDurationThatDoesNotMatchTimestamps() {
        assertThrows(IllegalArgumentException.class,
                () -> service().submit("player_a", request(5000, 600, 120)));
        verifyNoInteractions(results);
    }

    @Test
    void rejectsBlankMap() {
        Instant end = Instant.now().minusSeconds(1);
        SubmitResultRequest bad = new SubmitResultRequest(" ", "solo", "1.0", 100, 60,
                GameOutcome.WIN, end.minusSeconds(60), end);

        assertThrows(IllegalArgumentException.class, () -> service().submit("player_a", bad));
        verifyNoInteractions(results);
    }

    @Test
    void rejectsEndTimeInTheFuture() {
        Instant end = Instant.now().plusSeconds(3600);
        SubmitResultRequest bad = new SubmitResultRequest("classic", "solo", "1.0", 100, 60,
                GameOutcome.WIN, end.minusSeconds(60), end);

        assertThrows(IllegalArgumentException.class, () -> service().submit("player_a", bad));
        verifyNoInteractions(results);
    }

    @Test
    void unknownUserIsRejected() {
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> service().submit("ghost", request(5000, 120, 120)));
    }

    @Test
    void historyClampsPageSizeToMax() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(results.findByUserIdOrderByEndedAtDescIdDesc(eq(USER_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service().history("player_a", -3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(results).findByUserIdOrderByEndedAtDescIdDesc(eq(USER_ID), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(100, captor.getValue().getPageSize());
    }
}