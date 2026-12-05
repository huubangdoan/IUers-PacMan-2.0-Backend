package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.CoinBalanceResponse;
import com.Iuer.Pacman.dto.CoinTransactionResponse;
import com.Iuer.Pacman.dto.PagedCoinTransactions;
import com.Iuer.Pacman.entity.CoinTransaction;
import com.Iuer.Pacman.entity.CoinTransactionType;
import com.Iuer.Pacman.entity.CoinWallet;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.CoinTransactionRepository;
import com.Iuer.Pacman.repository.CoinWalletRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class CoinService {

    public static final long MAX_AMOUNT = 1_000_000_000L;
    public static final int MAX_REASON_LENGTH = 50;
    public static final int MAX_REF_TYPE_LENGTH = 30;
    public static final int MAX_REF_ID_LENGTH = 64;
    public static final int MAX_PAGE_SIZE = 100;

    /** Không đủ coin để dùng. */
    public static class InsufficientCoinsException extends RuntimeException {
        public InsufficientCoinsException(String message) { super(message); }
    }

    /** Sự kiện này đã được ghi nhận rồi (cùng refType và refId). */
    public static class DuplicateCoinTransactionException extends RuntimeException {
        public DuplicateCoinTransactionException(String message) { super(message); }
    }

    private final CoinWalletRepository wallets;
    private final CoinTransactionRepository transactions;
    private final UserRepository users;

    public CoinService(CoinWalletRepository wallets, CoinTransactionRepository transactions, UserRepository users) {
        this.wallets = wallets;
        this.transactions = transactions;
        this.users = users;
    }

    // ----- Ghi: CHỈ do code server gọi, không mở thành API cho client -----

    /** Cộng coin (thưởng ván chơi, quà...). refType và refId (nếu có) bảo đảm mỗi sự kiện chỉ nhận một lần. */
    @Transactional
    public CoinTransactionResponse earn(UUID userId, long amount, String reason, String refType, String refId) {
        return change(CoinTransactionType.EARN, userId, amount, reason, refType, refId);
    }

    /** Trừ coin (quay gacha, mua đồ...). Ném InsufficientCoinsException nếu không đủ. */
    @Transactional
    public CoinTransactionResponse spend(UUID userId, long amount, String reason, String refType, String refId) {
        return change(CoinTransactionType.SPEND, userId, amount, reason, refType, refId);
    }

    /** Hoàn coin cho một giao dịch "dùng" đã có. Tổng số hoàn không vượt quá số đã dùng. */
    @Transactional
    public CoinTransactionResponse refund(UUID userId, Long originalTransactionId, long amount, String reason) {
        if (originalTransactionId == null) {
            throw new IllegalArgumentException("Thiếu giao dịch gốc cần hoàn");
        }
        requireValid(userId, amount);
        String cleanReason = requireReason(reason);

        CoinWallet wallet = lockWallet(userId);   // khóa ví trước khi kiểm tra, tránh hai lần hoàn cùng lúc

        CoinTransaction original = transactions.findByIdAndUserId(originalTransactionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giao dịch gốc"));
        if (original.getTxType() != CoinTransactionType.SPEND) {
            throw new IllegalArgumentException("Chỉ hoàn được giao dịch dùng coin");
        }

        Long refundedSoFar = transactions.sumRefundedAmount(originalTransactionId);
        long alreadyRefunded = refundedSoFar == null ? 0L : refundedSoFar;
        if (amount > original.getAmount() - alreadyRefunded) {
            throw new IllegalArgumentException("Số coin hoàn vượt quá số coin đã dùng");
        }

        return append(wallet, CoinTransactionType.REFUND, userId, amount, cleanReason, null, null, originalTransactionId);
    }

    // ----- Đọc: dành cho người chơi xem của chính mình -----

    public CoinBalanceResponse getBalance(String username) {
        User user = findUser(username);
        long balance = wallets.findById(user.getId()).map(CoinWallet::getBalance).orElse(0L);
        return new CoinBalanceResponse(balance);
    }

    /** Lịch sử giao dịch, mới nhất trước. type tùy chọn: EARN, SPEND hoặc REFUND. */
    public PagedCoinTransactions history(String username, int page, int size, String type) {
        CoinTransactionType filter = parseType(type);
        User user = findUser(username);

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize);

        Page<CoinTransaction> p = (filter == null)
                ? transactions.findByUserIdOrderByCreatedAtDescIdDesc(user.getId(), pageable)
                : transactions.findByUserIdAndTxTypeOrderByCreatedAtDescIdDesc(user.getId(), filter, pageable);

        return new PagedCoinTransactions(
                p.getContent().stream().map(this::toResponse).toList(),
                safePage, safeSize, p.getTotalElements(), p.getTotalPages());
    }

    // ----- Nội bộ -----

    private CoinTransactionResponse change(CoinTransactionType type, UUID userId, long amount,
                                           String reason, String refType, String refId) {
        requireValid(userId, amount);
        String cleanReason = requireReason(reason);

        String cleanRefType = blankToNull(refType);
        String cleanRefId = blankToNull(refId);
        if ((cleanRefType == null) != (cleanRefId == null)) {
            throw new IllegalArgumentException("refType và refId phải đi cùng nhau");
        }
        if (cleanRefType != null) {
            cleanRefType = cleanRefType.toUpperCase(Locale.ROOT);
            if (cleanRefType.length() > MAX_REF_TYPE_LENGTH || cleanRefId.length() > MAX_REF_ID_LENGTH) {
                throw new IllegalArgumentException("refType hoặc refId quá dài");
            }
        }

        CoinWallet wallet = lockWallet(userId);

        if (cleanRefType != null
                && transactions.existsByUserIdAndTxTypeAndRefTypeAndRefId(userId, type, cleanRefType, cleanRefId)) {
            throw new DuplicateCoinTransactionException(
                    "Sự kiện " + cleanRefType + "/" + cleanRefId + " đã được ghi nhận");
        }

        return append(wallet, type, userId, amount, cleanReason, cleanRefType, cleanRefId, null);
    }

    /** Cập nhật ví và thêm dòng sổ cái. Ví là entity đang được quản lý nên Hibernate tự lưu khi giao dịch kết thúc. */
    private CoinTransactionResponse append(CoinWallet wallet, CoinTransactionType type, UUID userId, long amount,
                                           String reason, String refType, String refId, Long refundOf) {
        long newBalance = (type == CoinTransactionType.SPEND)
                ? wallet.getBalance() - amount
                : Math.addExact(wallet.getBalance(), amount);
        if (newBalance < 0) {
            throw new InsufficientCoinsException(
                    "Không đủ coin: có " + wallet.getBalance() + ", cần " + amount);
        }

        Instant now = Instant.now();
        wallet.setBalance(newBalance);
        wallet.setUpdatedAt(now);

        CoinTransaction t = new CoinTransaction();
        t.setUserId(userId);
        t.setTxType(type);
        t.setAmount(amount);
        t.setBalanceAfter(newBalance);
        t.setReason(reason);
        t.setRefType(refType);
        t.setRefId(refId);
        t.setRefundOf(refundOf);
        t.setCreatedAt(now);

        return toResponse(transactions.save(t));
    }

    /** Lấy ví và khóa dòng; tạo ví (số dư 0) nếu người chơi chưa có. */
    private CoinWallet lockWallet(UUID userId) {
        return wallets.findByUserIdForUpdate(userId).orElseGet(() -> {
            wallets.createIfAbsent(userId);
            return wallets.findByUserIdForUpdate(userId)
                    .orElseThrow(() -> new IllegalStateException("Không tạo được ví coin"));
        });
    }

    private User findUser(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Người dùng không tồn tại"));
    }

    private static void requireValid(UUID userId, long amount) {
        if (userId == null) {
            throw new IllegalArgumentException("Thiếu userId");
        }
        if (amount <= 0 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException("Số coin phải lớn hơn 0 và không quá " + MAX_AMOUNT);
        }
    }

    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Thiếu lý do giao dịch");
        }
        String clean = reason.trim().toUpperCase(Locale.ROOT);
        if (clean.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException("Lý do giao dịch quá dài");
        }
        return clean;
    }

    private static CoinTransactionType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return CoinTransactionType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Loại giao dịch không hợp lệ (EARN, SPEND hoặc REFUND)");
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private CoinTransactionResponse toResponse(CoinTransaction t) {
        return new CoinTransactionResponse(
                t.getId(), t.getTxType(), t.getAmount(), t.getBalanceAfter(), t.getReason(),
                t.getRefType(), t.getRefId(), t.getRefundOf(), t.getCreatedAt());
    }
}