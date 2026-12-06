package com.Iuer.Pacman.service;

import com.Iuer.Pacman.dto.CoinTransactionResponse;
import com.Iuer.Pacman.entity.CoinTransaction;
import com.Iuer.Pacman.entity.CoinTransactionType;
import com.Iuer.Pacman.entity.CoinWallet;
import com.Iuer.Pacman.entity.User;
import com.Iuer.Pacman.repository.CoinTransactionRepository;
import com.Iuer.Pacman.repository.CoinWalletRepository;
import com.Iuer.Pacman.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CoinServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Mock CoinWalletRepository wallets;
    @Mock CoinTransactionRepository transactions;
    @Mock UserRepository users;

    private CoinService service() {
        return new CoinService(wallets, transactions, users);
    }

    private CoinWallet wallet(long balance) {
        CoinWallet w = new CoinWallet();
        w.setUserId(USER_ID);
        w.setBalance(balance);
        w.setUpdatedAt(Instant.now());
        return w;
    }

    private User userWithId() {
        User u = mock(User.class);
        when(u.getId()).thenReturn(USER_ID);
        return u;
    }

    private void lockReturns(CoinWallet w) {
        when(wallets.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(w));
    }

    private void echoSave() {
        when(transactions.save(any(CoinTransaction.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private CoinTransaction savedTransaction() {
        ArgumentCaptor<CoinTransaction> captor = ArgumentCaptor.forClass(CoinTransaction.class);
        verify(transactions).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void earnIncreasesBalanceAndRecordsLedgerRow() {
        CoinWallet w = wallet(100);
        lockReturns(w);
        echoSave();

        CoinTransactionResponse r = service().earn(USER_ID, 50, " match_reward ", "match", "m1");

        assertEquals(150, w.getBalance());
        CoinTransaction saved = savedTransaction();
        assertEquals(CoinTransactionType.EARN, saved.getTxType());
        assertEquals(50, saved.getAmount());
        assertEquals(150, saved.getBalanceAfter());
        assertEquals("MATCH_REWARD", saved.getReason());
        assertEquals("MATCH", saved.getRefType());
        assertEquals("m1", saved.getRefId());
        assertEquals(150, r.balanceAfter());
    }

    @Test
    void spendReducesBalance() {
        CoinWallet w = wallet(100);
        lockReturns(w);
        echoSave();

        service().spend(USER_ID, 30, "gacha_roll", null, null);

        assertEquals(70, w.getBalance());
        CoinTransaction saved = savedTransaction();
        assertEquals(CoinTransactionType.SPEND, saved.getTxType());
        assertEquals(70, saved.getBalanceAfter());
    }

    @Test
    void spendRejectsWhenBalanceIsNotEnough() {
        CoinWallet w = wallet(30);
        lockReturns(w);

        assertThrows(CoinService.InsufficientCoinsException.class,
                () -> service().spend(USER_ID, 50, "gacha_roll", null, null));

        verify(transactions, never()).save(any(CoinTransaction.class));
        assertEquals(30, w.getBalance());
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> service().earn(USER_ID, 0, "reward", null, null));
        assertThrows(IllegalArgumentException.class, () -> service().spend(USER_ID, -5, "gacha_roll", null, null));
        verifyNoInteractions(wallets, transactions);
    }

    @Test
    void rejectsBlankReason() {
        assertThrows(IllegalArgumentException.class, () -> service().earn(USER_ID, 10, " ", null, null));
        verifyNoInteractions(wallets, transactions);
    }

    @Test
    void sameEventCannotBeRecordedTwice() {
        CoinWallet w = wallet(100);
        lockReturns(w);
        when(transactions.existsByUserIdAndTxTypeAndRefTypeAndRefId(
                USER_ID, CoinTransactionType.EARN, "MATCH", "m1")).thenReturn(true);

        assertThrows(CoinService.DuplicateCoinTransactionException.class,
                () -> service().earn(USER_ID, 50, "match_reward", "match", "m1"));

        verify(transactions, never()).save(any(CoinTransaction.class));
        assertEquals(100, w.getBalance());
    }

    @Test
    void createsWalletWhenPlayerHasNone() {
        CoinWallet w = wallet(0);
        when(wallets.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.empty(), Optional.of(w));
        echoSave();

        service().earn(USER_ID, 10, "welcome_bonus", null, null);

        verify(wallets).createIfAbsent(USER_ID);
        assertEquals(10, w.getBalance());
    }

    @Test
    void refundLinksToOriginalSpendAndRestoresCoins() {
        CoinWallet w = wallet(900);
        lockReturns(w);
        echoSave();
        CoinTransaction original = mock(CoinTransaction.class);
        when(original.getTxType()).thenReturn(CoinTransactionType.SPEND);
        when(original.getAmount()).thenReturn(100L);
        when(transactions.findByIdAndUserId(7L, USER_ID)).thenReturn(Optional.of(original));
        when(transactions.sumRefundedAmount(7L)).thenReturn(0L);

        CoinTransactionResponse r = service().refund(USER_ID, 7L, 40, "gacha_duplicate_refund");

        assertEquals(940, w.getBalance());
        CoinTransaction saved = savedTransaction();
        assertEquals(CoinTransactionType.REFUND, saved.getTxType());
        assertEquals(Long.valueOf(7L), saved.getRefundOf());
        assertEquals(940, saved.getBalanceAfter());
        assertEquals(940, r.balanceAfter());
    }

    @Test
    void refundRejectsTransactionThatIsNotASpend() {
        CoinWallet w = wallet(900);
        lockReturns(w);
        CoinTransaction original = mock(CoinTransaction.class);
        when(original.getTxType()).thenReturn(CoinTransactionType.EARN);
        when(transactions.findByIdAndUserId(7L, USER_ID)).thenReturn(Optional.of(original));

        assertThrows(IllegalArgumentException.class,
                () -> service().refund(USER_ID, 7L, 40, "refund"));
        verify(transactions, never()).save(any(CoinTransaction.class));
    }

    @Test
    void refundCannotExceedWhatWasSpent() {
        CoinWallet w = wallet(900);
        lockReturns(w);
        CoinTransaction original = mock(CoinTransaction.class);
        when(original.getTxType()).thenReturn(CoinTransactionType.SPEND);
        when(original.getAmount()).thenReturn(100L);
        when(transactions.findByIdAndUserId(7L, USER_ID)).thenReturn(Optional.of(original));
        when(transactions.sumRefundedAmount(7L)).thenReturn(70L);

        assertThrows(IllegalArgumentException.class,
                () -> service().refund(USER_ID, 7L, 40, "refund"));   // chỉ còn hoàn được 30
        verify(transactions, never()).save(any(CoinTransaction.class));
        assertEquals(900, w.getBalance());
    }

    @Test
    void refundRejectsUnknownOriginalTransaction() {
        CoinWallet w = wallet(900);
        lockReturns(w);
        when(transactions.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service().refund(USER_ID, 99L, 10, "refund"));
    }

    @Test
    void historyClampsPageSizeAndFiltersByType() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(transactions.findByUserIdAndTxTypeOrderByCreatedAtDescIdDesc(
                eq(USER_ID), eq(CoinTransactionType.SPEND), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service().history("player_a", -2, 999, "spend");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(transactions).findByUserIdAndTxTypeOrderByCreatedAtDescIdDesc(
                eq(USER_ID), eq(CoinTransactionType.SPEND), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(100, captor.getValue().getPageSize());
    }

    @Test
    void historyRejectsInvalidType() {
        assertThrows(IllegalArgumentException.class, () -> service().history("player_a", 0, 20, "abc"));
        verifyNoInteractions(users, transactions);
    }

    @Test
    void balanceComesFromWallet() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(wallets.findById(USER_ID)).thenReturn(Optional.of(wallet(250)));

        assertEquals(250, service().getBalance("player_a").balance());
    }

    @Test
    void balanceIsZeroWhenPlayerHasNoWallet() {
        User u = userWithId();
        when(users.findByUsername("player_a")).thenReturn(Optional.of(u));
        when(wallets.findById(USER_ID)).thenReturn(Optional.empty());

        assertEquals(0, service().getBalance("player_a").balance());
    }
}