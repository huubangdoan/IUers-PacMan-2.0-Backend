package com.Iuer.Pacman.repository;

import com.Iuer.Pacman.entity.CoinTransaction;
import com.Iuer.Pacman.entity.CoinTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CoinTransactionRepository extends JpaRepository<CoinTransaction, Long> {

    Page<CoinTransaction> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    Page<CoinTransaction> findByUserIdAndTxTypeOrderByCreatedAtDescIdDesc(
            UUID userId, CoinTransactionType txType, Pageable pageable);

    Optional<CoinTransaction> findByIdAndUserId(Long id, UUID userId);

    boolean existsByUserIdAndTxTypeAndRefTypeAndRefId(
            UUID userId, CoinTransactionType txType, String refType, String refId);

    // Tổng số coin đã hoàn cho một giao dịch "dùng" gốc
    @Query("select coalesce(sum(t.amount), 0L) from CoinTransaction t where t.refundOf = :originalId")
    Long sumRefundedAmount(@Param("originalId") Long originalId);
}