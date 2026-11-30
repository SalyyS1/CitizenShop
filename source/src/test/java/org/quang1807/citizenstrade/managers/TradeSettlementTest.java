package org.quang1807.citizenstrade.managers;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.quang1807.citizenstrade.managers.TradeSettlement.Result.*;

class TradeSettlementTest {
    @Test
    void declinedCurrencyRewardRefundsConfirmedCostsWithoutTakingItems() {
        List<String> calls = new ArrayList<>();
        TradeSettlement settlement = new TradeSettlement();
        settlement.add("money debit", () -> calls.add("debit money"), () -> calls.add("refund money"));
        settlement.add("points debit", () -> calls.add("debit points"), () -> calls.add("refund points"));
        settlement.add("points credit", () -> { calls.add("credit points"); return false; }, () -> fail("Never credited"));

        assertEquals(DECLINED, settlement.run("items", () -> fail("Items must not be taken"), detail -> fail(detail)));
        assertEquals(Arrays.asList("debit money", "debit points", "credit points", "refund points", "refund money"), calls);
    }

    @Test
    void failedItemPaymentReversesCreditsBeforeRefundingCosts() {
        List<String> calls = new ArrayList<>();
        TradeSettlement settlement = new TradeSettlement();
        settlement.add("money debit", () -> calls.add("debit money"), () -> calls.add("refund money"));
        settlement.add("money credit", () -> calls.add("credit money"), () -> calls.add("reverse credit"));

        assertEquals(DECLINED, settlement.run("items", () -> { calls.add("take items"); return DECLINED; }, detail -> fail(detail)));
        assertEquals(Arrays.asList("debit money", "credit money", "take items", "reverse credit", "refund money"), calls);
    }

    @Test
    void unknownProviderWriteIsNotAutomaticallyCompensatedAndRollbackContinuesAfterFailure() {
        List<String> calls = new ArrayList<>();
        List<String> audit = new ArrayList<>();
        TradeSettlement settlement = new TradeSettlement();
        settlement.add("money debit", () -> true, () -> calls.add("refund money"));
        settlement.add("points debit", () -> true, () -> { calls.add("refund points"); return false; });
        settlement.add("points credit", () -> { throw new IllegalStateException(); }, () -> fail("Credit unconfirmed"));

        assertEquals(NEEDS_REVIEW, settlement.run("items", () -> fail("Never take items"), audit::add));
        assertEquals(Arrays.asList("refund points", "refund money"), calls);
        assertEquals(1, audit.size());
        assertTrue(audit.get(0).contains("points credit: unconfirmed (IllegalStateException)"));
        assertTrue(audit.get(0).contains("reverse points debit: declined"));
        assertTrue(audit.get(0).contains("reverse money debit: confirmed"));
    }

    @Test
    void unverifiedItemRestorationRequiresReconciliationEvenAfterCleanCurrencyRefund() {
        List<String> audit = new ArrayList<>();
        TradeSettlement settlement = new TradeSettlement();
        settlement.add("money debit", () -> true, () -> true);

        assertEquals(NEEDS_REVIEW, settlement.run("items", () -> NEEDS_REVIEW, audit::add));
        assertEquals(Arrays.asList("items: unconfirmed; reverse money debit: confirmed"), audit);
    }

    @Test
    void successfulWriteAndItemPaymentDoNotTriggerRollback() {
        TradeSettlement settlement = new TradeSettlement();
        settlement.add("money credit", () -> true, () -> fail("No rollback on success"));

        assertEquals(SUCCESS, settlement.run("items", () -> SUCCESS, detail -> fail(detail)));
    }
}
