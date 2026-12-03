package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.OwnedSkinResponse;
import com.Iuer.Pacman.entity.Skin;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.entity.UserSkin;
import com.Iuer.Pacman.repository.SkinRepository;
import com.Iuer.Pacman.repository.UserRepository;
import com.Iuer.Pacman.repository.UserSkinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OwnedSkinService {

    private final UserSkinRepository userSkins;
    private final SkinRepository skins;
    private final UserRepository users;

    public OwnedSkinService(UserSkinRepository userSkins, SkinRepository skins, UserRepository users) {
        this.userSkins = userSkins;
        this.skins = skins;
        this.users = users;
    }

    /**
     * Cấp một skin cho người chơi. CHỈ do code server gọi (gacha, mua, thưởng), không mở thành API cho client.
     *
     * @return true nếu là skin mới, false nếu người chơi đã sở hữu từ trước (trùng)
     * @throws IllegalArgumentException nếu dữ liệu không hợp lệ hoặc skin không có trong danh mục
     */
    @Transactional
    public boolean grantSkin(UUID userId, String skinId, String source) {
        if (userId == null) {
            throw new IllegalArgumentException("Thiếu userId");
        }
        if (skinId == null || skinId.isBlank()) {
            throw new IllegalArgumentException("Thiếu skinId");
        }
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Thiếu nguồn nhận skin");
        }

        String cleanSkinId = skinId.trim();
        String cleanSource = source.trim().toUpperCase(Locale.ROOT);

        if (!skins.existsById(cleanSkinId)) {
            throw new IllegalArgumentException("Skin không tồn tại: " + cleanSkinId);
        }
        return userSkins.insertIfAbsent(userId, cleanSkinId, cleanSource) == 1;
    }

    public boolean owns(UUID userId, String skinId) {
        return userSkins.existsByUserIdAndSkinId(userId, skinId.trim());
    }

    /** Danh sách skin của chính người dùng, mới nhận trước, kèm tên và độ hiếm từ danh mục. */
    public List<OwnedSkinResponse> listOwned(String username) {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Người dùng không tồn tại"));

        List<UserSkin> owned = userSkins.findByUserIdOrderByAcquiredAtDescIdDesc(user.getId());
        if (owned.isEmpty()) {
            return List.of();
        }

        List<String> ids = owned.stream().map(UserSkin::getSkinId).toList();
        Map<String, Skin> catalog = skins.findAllById(ids).stream()
                .collect(Collectors.toMap(Skin::getId, s -> s));

        return owned.stream().map(o -> {
            Skin s = catalog.get(o.getSkinId());
            return new OwnedSkinResponse(
                    o.getSkinId(),
                    s != null ? s.getName() : o.getSkinId(),
                    s != null ? s.getRarity() : null,
                    o.getSource(),
                    o.getAcquiredAt());
        }).toList();
    }
}