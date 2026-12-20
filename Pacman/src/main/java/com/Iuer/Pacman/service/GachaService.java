package com.Iuer.Pacman.service;

import com.Iuer.Pacman.domain.gacha.GachaEngine;
import com.Iuer.Pacman.domain.gacha.GachaException;
import com.Iuer.Pacman.domain.gacha.GachaRules;
import com.Iuer.Pacman.domain.gacha.GachaState;
import com.Iuer.Pacman.domain.gacha.RollOutcome;
import com.Iuer.Pacman.domain.gacha.RollReport;
import com.Iuer.Pacman.domain.gacha.Skin;
import com.Iuer.Pacman.domain.gacha.SkinCatalog;

import com.Iuer.Pacman.entity.GachaRoll;
import com.Iuer.Pacman.repository.GachaRollRepository;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.random.RandomGenerator;


@Service
public class GachaService {
    private final GachaStore store;
    private final GachaRollRepository rolls;
    private final ObjectMapper objectMapper;
    private final RandomGenerator rng;
    private final GachaEngine engine = new GachaEngine();

    @Autowired
    public GachaService(GachaStore store, GachaRollRepository rolls, ObjectMapper objectMapper) {
        this(store, rolls, objectMapper, new SecureRandom());
    }

    public GachaService(GachaStore store, GachaRollRepository rolls, ObjectMapper objectMapper, RandomGenerator rng) {
        this.store = store;
        this.rolls = rolls;
        this.objectMapper = objectMapper;
        this.rng = rng;
    }

    @Transactional
    public GachaState state(String username) {
        UUID userId = store.lockUser(username);
        return snapshot(userId, username);
    }

    @Transactional
    public RollReport roll(String username, int count, String idempotencyKey) {
        // 1. Số lượt phải nằm trong danh sách cho phép (1, 10, 100)
        if (!GachaRules.ALLOWED_COUNTS.contains(count)) {
            throw new GachaException("INVALID_COUNT", 400,
                    "Số lượt quay không hợp lệ, chỉ được quay " + new TreeSet<>(GachaRules.ALLOWED_COUNTS));
        }
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
            throw new GachaException("INVALID_IDEMPOTENCY_KEY", 400,
                    "idempotencyKey là bắt buộc và tối đa 128 ký tự");
        }

        // Khóa user làm tuần tự hóa roll cùng tài khoản và bảo vệ cả kiểm tra key.
        UUID userId = store.lockUser(username);
        var previous = rolls.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (previous.isPresent()) {
            GachaRoll saved = previous.get();
            if (saved.getCount() != count) {
                throw new GachaException("IDEMPOTENCY_KEY_REUSED", 409,
                        "idempotencyKey đã được dùng cho một gói quay khác");
            }
            return reportFrom(saved);
        }

        // Tính coin từ điểm server đã lưu và ledger, không tin số dư client.
        long balance = balanceOf(userId, username);

        // 3. Đủ điểm mới được quay
        long cost = GachaRules.costOf(count);
        if (balance < cost) {
            throw new GachaException("INSUFFICIENT_FUNDS", 400,
                    "Không đủ điểm. Cần " + cost + ", hiện có " + balance);
        }

        // 4. Quay ngẫu nhiên ở server
        Set<String> owned = store.ownedSkinIds(userId);
        List<RollOutcome> outcomes = engine.roll(count, owned, rng);

        // 5. Ghi sổ: trừ điểm, hoàn điểm cho skin trùng, thêm skin mới
        long refund = outcomes.stream().filter(RollOutcome::duplicate).count() * (long) GachaRules.REFUND_COST;
        List<String> newSkins = new ArrayList<>();
        for (RollOutcome outcome : outcomes) {
            if (!outcome.duplicate()) newSkins.add(outcome.skin().id());
        }
        store.addLedger(userId, -cost, "GACHA_SPEND");
        if (refund > 0) store.addLedger(userId, refund, "GACHA_REFUND");
        if (!newSkins.isEmpty()) store.addOwnedSkins(userId, newSkins);

        RollReport report = new RollReport(count, cost, refund, balance - cost + refund, outcomes);
        rolls.save(new GachaRoll(userId, idempotencyKey, count, cost, refund,
                report.balance(), serialize(outcomes)));
        return report;
    }

    @Transactional
    public String select(String username, String skinId) {
        if (skinId == null || skinId.isBlank()) {
            throw new GachaException("INVALID_SKIN", 400, "Thiếu skinId");
        }
        UUID userId = store.lockUser(username);

        if (!GachaRules.DEFAULT_SKIN_ID.equals(skinId)) {
            if (SkinCatalog.find(skinId).isEmpty()) {
                throw new GachaException("UNKNOWN_SKIN", 404, "Skin không tồn tại");
            }
            if (!store.ownedSkinIds(userId).contains(skinId)) {
                throw new GachaException("SKIN_NOT_OWNED", 403, "Bạn chưa sở hữu skin này");
            }
        }
        store.setSelectedSkin(userId, skinId);
        return skinId;
    }

    private GachaState snapshot(UUID userId, String username) {
        String selected = store.selectedSkin(userId);
        List<String> owned = new ArrayList<>(new TreeSet<>(store.ownedSkinIds(userId)));
        long totalScore = store.totalGameScore(username);
        return new GachaState(
                totalScore + store.ledgerSum(userId),
                totalScore,
                selected == null ? GachaRules.DEFAULT_SKIN_ID : selected,
                owned);
    }

    private long balanceOf(UUID userId, String username) {
        return store.totalGameScore(username) + store.ledgerSum(userId);
    }

    private String serialize(List<RollOutcome> outcomes) {
        try {
            return objectMapper.writeValueAsString(outcomes.stream()
                    .map(outcome -> new RollItem(outcome.skin().id(), outcome.duplicate())).toList());
        } catch (Exception e) {
            throw new IllegalStateException("Không thể lưu kết quả lượt quay", e);
        }
    }

    private RollReport reportFrom(GachaRoll saved) {
        try {
            RollItem[] items = objectMapper.readValue(saved.getResultsJson(), RollItem[].class);
            List<RollOutcome> outcomes = new ArrayList<>(items.length);
            for (RollItem item : items) {
                Skin skin = SkinCatalog.find(item.skinId()).orElseThrow(() ->
                        new IllegalStateException("Skin đã lưu không còn trong catalog: " + item.skinId()));
                outcomes.add(new RollOutcome(skin, item.duplicate()));
            }
            return new RollReport(saved.getCount(), saved.getCost(), saved.getRefund(), saved.getBalance(), outcomes);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể đọc kết quả lượt quay đã lưu", e);
        }
    }

    private record RollItem(String skinId, boolean duplicate) {}
}
