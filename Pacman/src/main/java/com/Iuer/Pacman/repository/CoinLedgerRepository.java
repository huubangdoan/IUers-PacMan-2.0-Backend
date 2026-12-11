package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.CoinLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface CoinLedgerRepository extends JpaRepository<CoinLedger, Long> {

    @Query("SELECT COALESCE(SUM(c.delta), 0) FROM CoinLedger c WHERE c.userId = :userId")
    long sumDeltaByUserId(@Param("userId") UUID userId);
}
