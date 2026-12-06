package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.GameplayResultResponse;
import com.Iuer.Pacman.dto.PagedGameplayResults;
import com.Iuer.Pacman.dto.SubmitResultRequest;
import com.Iuer.Pacman.entity.GameplayResult;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.GameplayResultRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class GameplayResultService {

    public static final int MAX_SCORE = 1_000_000;            // đổi theo game của bạn
    public static final int MAX_DURATION_SECONDS = 24 * 3600;
    public static final long TOLERANCE_SECONDS = 5;
    public static final int MAX_PAGE_SIZE = 100;

    private final GameplayResultRepository results;
    private final UserRepository users;

    public GameplayResultService(GameplayResultRepository results, UserRepository users) {
        this.results = results;
        this.users = users;
    }

    /** Lưu một ván chơi. Ném IllegalArgumentException nếu dữ liệu không hợp lệ. */
    public GameplayResultResponse submit(String username, SubmitResultRequest req) {
        validate(req);
        User user = findUser(username);

        GameplayResult g = new GameplayResult();
        g.setUserId(user.getId());
        g.setMapName(req.map().trim());
        g.setGameMode(req.mode().trim());
        g.setGameVersion(req.version().trim());
        g.setScore(req.score());
        g.setDurationSeconds(req.durationSeconds());
        g.setOutcome(req.outcome());
        g.setStartedAt(req.startedAt());
        g.setEndedAt(req.endedAt());

        return toResponse(results.save(g));
    }

    /** Lịch sử ván chơi của chính người dùng, mới nhất trước. */
    public PagedGameplayResults history(String username, int page, int size) {
        User user = findUser(username);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        Page<GameplayResult> p = results.findByUserIdOrderByEndedAtDescIdDesc(
                user.getId(), PageRequest.of(safePage, safeSize));

        return new PagedGameplayResults(
                p.getContent().stream().map(this::toResponse).toList(),
                safePage, safeSize, p.getTotalElements(), p.getTotalPages());
    }

    /** Một ván theo id, chỉ trả về nếu thuộc về người đang đăng nhập. */
    public Optional<GameplayResultResponse> findMine(String username, Long id) {
        User user = findUser(username);
        return results.findByIdAndUserId(id, user.getId()).map(this::toResponse);
    }

    private User findUser(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Người dùng không tồn tại"));
    }

    private void validate(SubmitResultRequest r) {
        if (isBlank(r.map()) || isBlank(r.mode()) || isBlank(r.version())) {
            throw new IllegalArgumentException("Thiếu map, mode hoặc version");
        }
        if (r.outcome() == null || r.startedAt() == null || r.endedAt() == null) {
            throw new IllegalArgumentException("Thiếu outcome hoặc thời gian bắt đầu/kết thúc");
        }
        if (r.score() < 0 || r.score() > MAX_SCORE) {
            throw new IllegalArgumentException("Điểm không hợp lệ");
        }
        if (r.durationSeconds() <= 0 || r.durationSeconds() > MAX_DURATION_SECONDS) {
            throw new IllegalArgumentException("Thời lượng không hợp lệ");
        }
        if (r.endedAt().isBefore(r.startedAt())) {
            throw new IllegalArgumentException("Thời gian kết thúc trước thời gian bắt đầu");
        }
        if (r.endedAt().isAfter(Instant.now().plusSeconds(60))) {
            throw new IllegalArgumentException("Thời gian kết thúc nằm ở tương lai");
        }
        long actual = Duration.between(r.startedAt(), r.endedAt()).getSeconds();
        if (Math.abs(actual - r.durationSeconds()) > TOLERANCE_SECONDS) {
            throw new IllegalArgumentException("Thời lượng không khớp với thời gian bắt đầu/kết thúc");
        }
    }

    private GameplayResultResponse toResponse(GameplayResult g) {
        return new GameplayResultResponse(
                g.getId(), g.getMapName(), g.getGameMode(), g.getGameVersion(),
                g.getScore(), g.getDurationSeconds(), g.getOutcome(),
                g.getStartedAt(), g.getEndedAt());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}