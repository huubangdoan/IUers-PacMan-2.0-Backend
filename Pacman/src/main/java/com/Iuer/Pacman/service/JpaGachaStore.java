package com.Iuer.Pacman.service;

import com.Iuer.Pacman.domain.gacha.GachaException;

import com.Iuer.Pacman.entity.CoinLedger;
import com.Iuer.Pacman.entity.OwnedSkin;
import com.Iuer.Pacman.entity.SkinProfile;
import com.Iuer.Pacman.repository.CoinLedgerRepository;
import com.Iuer.Pacman.repository.GameScoreTotalRepository;
import com.Iuer.Pacman.repository.OwnedSkinRepository;
import com.Iuer.Pacman.repository.SkinProfileRepository;
import com.Iuer.Pacman.repository.UserLockRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;


@Component
public class JpaGachaStore implements GachaStore {
    private final UserLockRepository users;
    private final GameScoreTotalRepository scores;
    private final CoinLedgerRepository ledger;
    private final OwnedSkinRepository owned;
    private final SkinProfileRepository profiles;

    public JpaGachaStore(
            UserLockRepository users,
            GameScoreTotalRepository scores,
            CoinLedgerRepository ledger,
            OwnedSkinRepository owned,
            SkinProfileRepository profiles
    ) {
        this.users = users;
        this.scores = scores;
        this.ledger = ledger;
        this.owned = owned;
        this.profiles = profiles;
    }

    @Override
    public UUID lockUser(String username) {
        return users.findByUsernameForUpdate(username)
                .orElseThrow(() -> new GachaException("USER_NOT_FOUND", 401, "Người dùng không tồn tại"))
                .getId();
    }

    @Override
    public long totalGameScore(String username) {
        return scores.sumScoreByUsername(username);
    }

    @Override
    public long ledgerSum(UUID userId) {
        return ledger.sumDeltaByUserId(userId);
    }

    @Override
    public Set<String> ownedSkinIds(UUID userId) {
        return new HashSet<>(owned.findSkinIdsByUserId(userId));
    }

    @Override
    public void addOwnedSkins(UUID userId, Collection<String> skinIds) {
        owned.saveAll(skinIds.stream().map(id -> new OwnedSkin(userId, id)).toList());
    }

    @Override
    public void addLedger(UUID userId, long delta, String reason) {
        ledger.save(new CoinLedger(userId, delta, reason));
    }

    @Override
    public String selectedSkin(UUID userId) {
        return profiles.findById(userId).map(SkinProfile::getSelectedSkin).orElse(null);
    }

    @Override
    public void setSelectedSkin(UUID userId, String skinId) {
        SkinProfile profile = profiles.findById(userId).orElseGet(() -> new SkinProfile(userId, skinId));
        profile.setSelectedSkin(skinId);
        profiles.save(profile);
    }
}
