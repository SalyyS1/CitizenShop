package org.quang1807.citizenstrade.hooks;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Checks the effects of a storage API whose mutation methods return void. */
final class StorageLedger {
    interface Access {
        long quantity(String key); // -1 means the entry no longer exists
        void subtract(String key, long amount);
        void add(String key, long amount);
    }

    private final Access access;
    private final Consumer<String> report;

    StorageLedger(Access access, Consumer<String> report) {
        this.access = access;
        this.report = report;
    }

    ExtraStorageHook.Withdrawal withdraw(List<ExtraStorageHook.Debit> debits) {
        for (ExtraStorageHook.Debit debit : debits) {
            if (read(debit.key) != debit.before) return ExtraStorageHook.Withdrawal.DECLINED;
        }
        List<ExtraStorageHook.Debit> attempted = new ArrayList<>();
        for (ExtraStorageHook.Debit debit : debits) {
            if (read(debit.key) != debit.before) return undoWithdrawal(attempted);
            attempted.add(debit);
            try {
                access.subtract(debit.key, debit.amount);
            } catch (RuntimeException | LinkageError e) {
                report.accept("Withdrawal threw for " + debit.key + ": " + e.getClass().getSimpleName());
                return undoWithdrawal(attempted);
            }
            if (read(debit.key) != debit.after()) return undoWithdrawal(attempted);
        }
        return ExtraStorageHook.Withdrawal.CONFIRMED;
    }

    private ExtraStorageHook.Withdrawal undoWithdrawal(List<ExtraStorageHook.Debit> attempted) {
        return restore(attempted) ? ExtraStorageHook.Withdrawal.DECLINED : ExtraStorageHook.Withdrawal.UNVERIFIED;
    }

    boolean restore(List<ExtraStorageHook.Debit> debits) {
        boolean restored = true;
        for (int i = debits.size() - 1; i >= 0; i--) {
            ExtraStorageHook.Debit debit = debits.get(i);
            long current = read(debit.key);
            if (current == debit.before) continue;
            if (current == debit.after()) {
                try {
                    access.add(debit.key, debit.amount);
                } catch (RuntimeException | LinkageError e) {
                    report.accept("Withdrawal rollback threw for " + debit.key + ": " + e);
                }
                if (read(debit.key) == debit.before) continue;
            }
            restored = false;
            report.accept("Cannot verify withdrawal rollback: " + debit.key + " amount=" + debit.amount
                    + " previous stock=" + debit.before + " observed stock=" + current);
        }
        return restored;
    }

    ExtraStorageHook.Deposit deposit(String key, long before, int requested, long capacity) {
        if (before < 0 || capacity <= 0 || requested <= 0) return ExtraStorageHook.Deposit.NONE;
        int amount = (int) Math.min(requested, Math.min(capacity, Long.MAX_VALUE - before));
        if (amount == 0 || read(key) != before) return ExtraStorageHook.Deposit.NONE;
        try {
            access.add(key, amount);
        } catch (RuntimeException | LinkageError e) {
            report.accept("Deposit threw for " + key + ": " + e);
        }
        long current = read(key);
        if (current == before) return ExtraStorageHook.Deposit.NONE;
        if (current > before && current - before <= amount) {
            return new ExtraStorageHook.Deposit((int) (current - before), 0);
        }
        // Do not give the affected units again if the write cannot be confirmed or disproved.
        report.accept("Uncertain deposit: " + key + " attempted=" + amount + " previous stock=" + before
                + " observed stock=" + current + "; reconcile before reimbursing the player");
        return new ExtraStorageHook.Deposit(0, amount);
    }

    private long read(String key) {
        try {
            return access.quantity(key);
        } catch (RuntimeException | LinkageError e) {
            report.accept("Cannot read quantity for " + key + ": " + e);
            return Long.MIN_VALUE;
        }
    }
}
