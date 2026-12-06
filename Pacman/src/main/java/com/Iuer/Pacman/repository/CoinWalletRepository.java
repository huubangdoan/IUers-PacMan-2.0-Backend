package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.CoinWallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CoinWalletRepository extends JpaRepository<CoinWallet, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from CoinWallet w where w.userId = :userId")
    Optional<CoinWallet> findByUserIdForUpdate(@Param("userId") UUID userId);

    @Modifying
    @Query(value = """
            INSERT INTO coin_wallets (user_id, balance)
            VALUES (:userId, 0)
            ON CONFLICT (user_id) DO NOTHING
            """, nativeQuery = true)
    int createIfAbsent(@Param("userId") UUID userId);
}