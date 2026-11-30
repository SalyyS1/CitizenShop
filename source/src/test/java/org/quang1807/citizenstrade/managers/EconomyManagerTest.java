package org.quang1807.citizenstrade.managers;

import net.milkbowl.vault.economy.EconomyResponse;
import org.junit.jupiter.api.Test;

import static net.milkbowl.vault.economy.EconomyResponse.ResponseType.FAILURE;
import static net.milkbowl.vault.economy.EconomyResponse.ResponseType.SUCCESS;
import static org.junit.jupiter.api.Assertions.*;

class EconomyManagerTest {
    @Test
    void vaultMustConfirmTheRequestedAmount() {
        assertTrue(EconomyManager.confirmedMoney(new EconomyResponse(10, 90, SUCCESS, null), 10));
        assertFalse(EconomyManager.confirmedMoney(new EconomyResponse(0, 100, FAILURE, "declined"), 10));
        assertThrows(EconomyManager.UnverifiedChange.class,
                () -> EconomyManager.confirmedMoney(new EconomyResponse(9, 91, SUCCESS, null), 10));
        assertThrows(EconomyManager.UnverifiedChange.class,
                () -> EconomyManager.confirmedMoney(new EconomyResponse(1, 99, FAILURE, "declined"), 10));
    }

    @Test
    void pointsConfirmationChecksTheSignedDeltaEvenWhenProviderAccepts() {
        assertTrue(EconomyManager.confirmedPoints(true, -10, 100, 90));
        assertTrue(EconomyManager.confirmedPoints(true, 6, 90, 96));
        assertFalse(EconomyManager.confirmedPoints(false, -10, 100, 100));
        assertThrows(EconomyManager.UnverifiedChange.class, () -> EconomyManager.confirmedPoints(true, -10, 100, 99));
        assertThrows(EconomyManager.UnverifiedChange.class,
                () -> EconomyManager.confirmedPoints(true, 1, Integer.MAX_VALUE, Integer.MIN_VALUE));
    }

    @Test
    void bulkMoneyAmountAvoidsDoubleMultiplicationRoundingArtifact() {
        assertEquals(0.3, TradeManager.moneyTotal(0.10, 3));
    }
}
