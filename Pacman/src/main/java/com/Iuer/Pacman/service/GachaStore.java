package com.Iuer.Pacman.service;

import com.Iuer.Pacman.domain.gacha.Skin;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;


public interface GachaStore {
    //Khóa dòng người dùng cho tới hết transaction (chặn quay đồng thời) và trả về id. 
    UUID lockUser(String username);

    //Tổng điểm từ mọi ván đã kết thúc (bảng game_scores, do server ghi). 
    long totalGameScore(String username);

    // tổng điểm đã tiêu (âm) và hoàn (dương) trong sổ cái gacha. 
    long ledgerSum(UUID userId);

    Set<String> ownedSkinIds(UUID userId);

    void addOwnedSkins(UUID userId, Collection<String> skinIds);

    void addLedger(UUID userId, long delta, String reason);

    // Skin đang chọn, rỗng nếu chưa từng chọn. 
    String selectedSkin(UUID userId);

    void setSelectedSkin(UUID userId, String skinId);
}
