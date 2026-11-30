package org.quang1807.citizenstrade.hooks;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.quang1807.citizenstrade.hooks.ExtraStorageHook.Withdrawal.*;

class StorageLedgerTest {
    private final TestAccess access = new TestAccess();
    private final List<String> reports = new ArrayList<>();
    private final StorageLedger ledger = new StorageLedger(access, reports::add);

    @Test
    void staleSecondKeyDeclinesBeforeAnyWithdrawal() {
        access.quantities.put("iron", 8L);
        access.quantities.put("gold", 2L);
        assertEquals(DECLINED, ledger.withdraw(Arrays.asList(debit("iron", 8, 3), debit("gold", 3, 2))));
        assertEquals(0, access.subtractCalls);
        assertEquals(8L, access.quantity("iron"));
    }

    @Test
    void rejectedSecondKeyRestoresFirstEvenWhenItsQuantityWentToZero() {
        access.quantities.put("iron", 8L);
        access.quantities.put("gold", 2L);
        access.ignoredDebit = "gold";
        assertEquals(DECLINED, ledger.withdraw(Arrays.asList(debit("iron", 8, 8), debit("gold", 2, 2))));
        assertEquals(8L, access.quantity("iron"));
        assertEquals(2L, access.quantity("gold"));
        assertEquals(1, access.addCalls);
    }

    @Test
    void throwingAfterAWriteRollsBackThatWriteAsWell() {
        access.quantities.put("iron", 8L);
        access.throwAfterSubtract = true;
        assertEquals(DECLINED, ledger.withdraw(Collections.singletonList(debit("iron", 8, 3))));
        assertEquals(8L, access.quantity("iron"));
        assertEquals(1, access.addCalls);
        assertTrue(reports.stream().anyMatch(message -> message.contains("Withdrawal threw")));
    }

    @Test
    void successfulWithdrawalCanBeRestoredButNotReplayed() {
        access.quantities.put("iron", 8L);
        List<ExtraStorageHook.Debit> payment = Collections.singletonList(debit("iron", 8, 3));
        assertEquals(CONFIRMED, ledger.withdraw(payment));
        assertEquals(5L, access.quantity("iron"));
        assertTrue(ledger.restore(payment));
        assertTrue(ledger.restore(payment));
        assertEquals(8L, access.quantity("iron"));
        assertEquals(1, access.addCalls);
    }

    @Test
    void unverifiableRollbackIsNotReportedAsADecline() {
        access.quantities.put("iron", 8L);
        access.quantities.put("gold", 2L);
        access.ignoredDebit = "gold";
        access.addLimit = 0;
        assertEquals(UNVERIFIED, ledger.withdraw(Arrays.asList(debit("iron", 8, 3), debit("gold", 2, 2))));
        assertEquals(5L, access.quantity("iron"));
        assertTrue(reports.stream().anyMatch(message -> message.contains("Cannot verify withdrawal rollback")));
    }

    @Test
    void depositReportsOnlyWhatFitInRemainingSpace() {
        access.quantities.put("iron", 8L);
        ExtraStorageHook.Deposit result = ledger.deposit("iron", 8, 13, 5);
        assertEquals(5, result.stored);
        assertEquals(0, result.uncertain);
        assertEquals(13L, access.quantity("iron"));
    }

    @Test
    void fullOverfullMissingAndStaleEntriesAreNotWritten() {
        access.quantities.put("iron", 8L);
        assertEquals(0, ledger.deposit("iron", 8, 12, 0).stored);
        assertEquals(0, ledger.deposit("iron", 8, 12, -1).stored);
        assertEquals(0, ledger.deposit("missing", -1, 12, 12).stored);
        assertEquals(0, ledger.deposit("iron", 7, 12, 12).stored);
        assertEquals(0, access.addCalls);
    }

    @Test
    void depositDoesNotOverflowLongQuantity() {
        access.quantities.put("iron", Long.MAX_VALUE - 2);
        assertEquals(2, ledger.deposit("iron", Long.MAX_VALUE - 2, 12, Long.MAX_VALUE).stored);
        assertEquals(Long.MAX_VALUE, access.quantity("iron"));
    }

    @Test
    void rejectedDepositLeavesAllUnitsAvailableForFallback() {
        access.quantities.put("iron", 8L);
        access.addLimit = 0;
        ExtraStorageHook.Deposit result = ledger.deposit("iron", 8, 12, 5);
        assertEquals(0, result.stored);
        assertEquals(0, result.uncertain);
        assertEquals(8L, access.quantity("iron"));
    }

    @Test
    void partialWriteUsesTheObservedQuantityNotTheRequestedQuantity() {
        access.quantities.put("iron", 8L);
        access.addLimit = 3;
        ExtraStorageHook.Deposit result = ledger.deposit("iron", 8, 12, 5);
        assertEquals(3, result.stored);
        assertEquals(0, result.uncertain);
        assertEquals(11L, access.quantity("iron"));
    }

    @Test
    void unresolvedWriteWithholdsOnlyAttemptedUnitsFromFallback() {
        access.quantities.put("iron", 8L);
        access.failReadAfterAdd = true;
        ExtraStorageHook.Deposit result = ledger.deposit("iron", 8, 12, 5);
        assertEquals(0, result.stored);
        assertEquals(5, result.uncertain);
        assertEquals(Long.valueOf(13L), access.quantities.get("iron"));
        assertTrue(reports.stream().anyMatch(message -> message.contains("Uncertain deposit")));
    }

    private static ExtraStorageHook.Debit debit(String key, long before, long amount) {
        return new ExtraStorageHook.Debit(new ExtraStorageHook.Stock(key, null, before), amount);
    }

    // A controllable boundary for the ledger, not a substitute for a live ExtraStorage test.
    private static final class TestAccess implements StorageLedger.Access {
        final Map<String, Long> quantities = new HashMap<>();
        int subtractCalls;
        int addCalls;
        long addLimit = Long.MAX_VALUE;
        String ignoredDebit;
        boolean throwAfterSubtract;
        boolean failReadAfterAdd;

        @Override public long quantity(String key) {
            if (failReadAfterAdd && addCalls > 0) throw new IllegalStateException("Read failed");
            return quantities.getOrDefault(key, -1L);
        }

        @Override public void subtract(String key, long amount) {
            subtractCalls++;
            if (!key.equals(ignoredDebit)) quantities.computeIfPresent(key, (k, count) -> count - amount);
            if (throwAfterSubtract) throw new IllegalStateException("Write changed storage before failing");
        }

        @Override public void add(String key, long amount) {
            addCalls++;
            quantities.computeIfPresent(key, (k, count) -> count + Math.min(amount, addLimit));
        }
    }
}
