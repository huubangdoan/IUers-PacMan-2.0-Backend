package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.GachaRollResponse;
import com.Iuer.Pacman.dto.PagedGachaRolls;
import com.Iuer.Pacman.entity.GachaRoll;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.GachaRollRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class GachaRollService {

    public static final int MAX_PAGE_SIZE = 100;

    private final GachaRollRepository rolls;
    private final UserRepository users;

    public GachaRollService(GachaRollRepository rolls, UserRepository users) {
        this.rolls = rolls;
        this.users = users;
    }

    /**
     * Ghi một lượt quay. CHỈ do code server gọi, không mở thành API cho client.
     * Ném IllegalArgumentException nếu dữ liệu không hợp lệ.
     */
    @Transactional
    public GachaRollResponse recordRoll(UUID userId, String skinId, String rarity,
                                        String banner, int costCoins) {
        if (userId == null) {
            throw new IllegalArgumentException("Thiếu userId");
        }
        if (skinId == null || skinId.isBlank()) {
            throw new IllegalArgumentException("Thiếu skinId");
        }
        if (costCoins < 0) {
            throw new IllegalArgumentException("costCoins không được âm");
        }

        GachaRoll roll = new GachaRoll();
        roll.setUserId(userId);
        roll.setSkinId(skinId.trim());
        roll.setRarity(blankToNull(rarity));
        roll.setBanner(blankToNull(banner));
        roll.setCostCoins(costCoins);
        roll.setRolledAt(Instant.now());

        return toResponse(rolls.save(roll));
    }

    /** Lịch sử quay của chính người dùng, mới nhất trước. */
    public PagedGachaRolls history(String username, int page, int size) {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Người dùng không tồn tại"));

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        Page<GachaRoll> p = rolls.findByUserIdOrderByRolledAtDescIdDesc(
                user.getId(), PageRequest.of(safePage, safeSize));

        return new PagedGachaRolls(
                p.getContent().stream().map(this::toResponse).toList(),
                safePage, safeSize, p.getTotalElements(), p.getTotalPages());
    }

    private GachaRollResponse toResponse(GachaRoll r) {
        return new GachaRollResponse(
                r.getId(), r.getSkinId(), r.getRarity(), r.getBanner(),
                r.getCostCoins(), r.getRolledAt());
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}