package org.quang1807.citizenstrade.managers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Runs reversible writes in order and compensates confirmed writes in reverse order. */
final class TradeSettlement {
    enum Result { SUCCESS, DECLINED, NEEDS_REVIEW }

    private final List<Step> steps = new ArrayList<>();

    void add(String name, BooleanSupplier apply, BooleanSupplier undo) {
        steps.add(new Step(name, apply, undo));
    }

    Result run(String itemStep, Supplier<Result> payItems, Consumer<String> auditFailure) {
        for (int i = 0; i <= steps.size(); i++) {
            boolean last = i == steps.size();
            String failure = last ? checkedFailure(payItems) : failure(steps.get(i).apply);
            if (failure == null) continue;

            boolean uncertain = !"declined".equals(failure);
            StringBuilder audit = new StringBuilder(last ? itemStep : steps.get(i).name).append(": ").append(failure);
            for (int applied = i - 1; applied >= 0; applied--) {
                Step previous = steps.get(applied);
                String undoFailure = failure(previous.undo);
                uncertain |= undoFailure != null;
                audit.append("; reverse ").append(previous.name).append(": ")
                        .append(undoFailure == null ? "confirmed" : undoFailure);
            }
            if (uncertain) {
                auditFailure.accept(audit.toString());
                return Result.NEEDS_REVIEW;
            }
            return Result.DECLINED;
        }
        return Result.SUCCESS;
    }

    private static String checkedFailure(Supplier<Result> operation) {
        try {
            Result result = operation.get();
            if (result == Result.SUCCESS) return null;
            return result == Result.DECLINED ? "declined" : "unconfirmed";
        } catch (RuntimeException | LinkageError e) {
            return "unconfirmed (" + e.getClass().getSimpleName() + ")";
        }
    }

    private static String failure(BooleanSupplier operation) {
        try {
            return operation.getAsBoolean() ? null : "declined";
        } catch (EconomyManager.UnverifiedChange e) {
            return "unconfirmed (" + e.getMessage() + ")";
        } catch (RuntimeException | LinkageError e) {
            // An exception does not establish whether an external write took effect.
            return "unconfirmed (" + e.getClass().getSimpleName() + ")";
        }
    }

    private static final class Step {
        final String name;
        final BooleanSupplier apply;
        final BooleanSupplier undo;

        Step(String name, BooleanSupplier apply, BooleanSupplier undo) {
            this.name = name;
            this.apply = apply;
            this.undo = undo;
        }
    }
}
