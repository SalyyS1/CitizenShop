package org.quang1807.citizenstrade.managers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.hooks.ExtraStorageHook;
import org.quang1807.citizenstrade.models.TradeData;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;

public class TradeManager {
    public enum ExchangeStatus {
        SUCCESS, UNAVAILABLE, MISSING_ITEMS, MISSING_MONEY, MISSING_POINTS, PAYMENT_DECLINED,
        REWARD_UNAVAILABLE, SETTLEMENT_FAILED, STALE_OFFER
    }

    private final CitizenShop plugin;
    private final EconomyManager economyManager;
    private final TradeItemMatcher itemMatcher;
    private final ExtraStorageHook extraStorage;
    private final Set<UUID> exchanging = new HashSet<>();

    public TradeManager(CitizenShop plugin) {
        this.plugin = plugin;
        this.economyManager = plugin.getEconomyManager();
        this.itemMatcher = new TradeItemMatcher(plugin);
        this.extraStorage = new ExtraStorageHook(plugin);
    }

    public boolean canAffordTrade(Player player, TradeData trade) {
        return canAffordTrade(player, trade, 1);
    }

    public boolean canAffordTrade(Player player, TradeData trade, int times) {
        if (!Bukkit.isPrimaryThread() || !servicesAvailable(trade) || !validAmount(trade, times)) return false;
        try {
            if (checkCurrency(player, trade, times) != ExchangeStatus.SUCCESS) return false;
            ExtraStorageHook.Session storage = extraStorage.open(player);
            return times <= batchLimit(storage, trade) && costStock(player, storage, trade).forCosts(trade.getRequiredItems(), itemMatcher).plan(times).full;
        } catch (RuntimeException | LinkageError e) {
            logCheckFailure(player, e);
            return false;
        }
    }

    public int calculateMaxTrades(Player player, TradeData trade) {
        if (!Bukkit.isPrimaryThread() || !servicesAvailable(trade) || !validAmount(trade, 1)) return 0;
        boolean itemsRequired = hasItems(trade.getRequiredItems());
        if (!itemsRequired && trade.getRequiredMoney() <= 0 && trade.getRequiredPoints() <= 0) return 1;

        try {
            ExtraStorageHook.Session storage = extraStorage.open(player);
            int limit = Math.min(batchLimit(storage, trade), Integer.MAX_VALUE / Math.max(1, trade.getRewardPoints()));
            if (!economyManager.supportsMoneyPrecision(trade.getRequiredMoney(), trade.getRewardMoney())) return 0;
            if (trade.getRequiredMoney() > 0) {
                double balance = economyManager.getBalance(player);
                if (!Double.isFinite(balance) || balance < 0) return 0;
                BigDecimal affordable = BigDecimal.valueOf(balance).divideToIntegralValue(BigDecimal.valueOf(trade.getRequiredMoney()));
                limit = affordable.min(BigDecimal.valueOf(limit)).intValueExact();
                if (limit > 0 && !economyManager.hasEnoughMoney(player, moneyTotal(trade.getRequiredMoney(), limit))) {
                    int low = 0;
                    int high = limit - 1;
                    while (low < high) {
                        int mid = low + (high - low + 1) / 2;
                        if (economyManager.hasEnoughMoney(player, moneyTotal(trade.getRequiredMoney(), mid))) low = mid;
                        else high = mid - 1;
                    }
                    limit = low;
                }
            }
            if (trade.getRequiredPoints() > 0) limit = Math.min(limit, economyManager.getPoints(player) / trade.getRequiredPoints());
            if (trade.getRewardMoney() > 0) limit = Math.min(limit, (int) (Double.MAX_VALUE / trade.getRewardMoney()));
            if (limit <= 0) return 0;
            return itemsRequired ? costStock(player, storage, trade).forCosts(trade.getRequiredItems(), itemMatcher).maxTrades(limit) : limit;
        } catch (RuntimeException | LinkageError e) {
            logCheckFailure(player, e);
            return 0;
        }
    }

    public boolean executeTrade(Player player, TradeData trade, int times) {
        return times > 0 && exchange(player, trade, times) == ExchangeStatus.SUCCESS;
    }

    public ExchangeStatus exchange(Player player, TradeData trade, int times) {
        return exchange(player, trade, times, () -> true);
    }

    /** Rechecks a rendered offer after callbacks that could change the catalog, permissions or view. */
    public ExchangeStatus exchange(Player player, TradeData trade, int times, BooleanSupplier offerCurrent) {
        if (!Bukkit.isPrimaryThread() || !player.isOnline() || !exchanging.add(player.getUniqueId())) return ExchangeStatus.PAYMENT_DECLINED;
        try {
            return exchangeNow(player, trade, times, offerCurrent);
        } finally {
            exchanging.remove(player.getUniqueId());
        }
    }

    private ExchangeStatus exchangeNow(Player player, TradeData trade, int times, BooleanSupplier offerCurrent) {
        if (!offerCurrent.getAsBoolean()) return ExchangeStatus.STALE_OFFER;
        if (!servicesAvailable(trade)) return ExchangeStatus.UNAVAILABLE;
        int requested = Math.max(1, times);
        ExtraStorageHook.Session storage;
        TradeItemStock stock;
        ItemPayment.Plan plan;
        try {
            storage = extraStorage.open(player);
            if (times < 0 || !validAmount(trade, requested) || requested > batchLimit(storage, trade)) return ExchangeStatus.PAYMENT_DECLINED;
            ExchangeStatus currency = checkCurrency(player, trade, requested);
            if (currency != ExchangeStatus.SUCCESS) return currency;
            stock = costStock(player, storage, trade);
            plan = stock.forCosts(trade.getRequiredItems(), itemMatcher).plan(requested);
        } catch (RuntimeException | LinkageError e) {
            logCheckFailure(player, e);
            return ExchangeStatus.UNAVAILABLE;
        }
        if (!plan.full) return ExchangeStatus.MISSING_ITEMS;
        if (times == 0) return ExchangeStatus.PAYMENT_DECLINED;

        List<ItemStack> prepared;
        try {
            prepared = TradeItemRewards.prepare(trade.getRewardItems(), times);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().warning("Could not prepare trade rewards for " + player.getUniqueId() + ": " + e.getClass().getSimpleName());
            return ExchangeStatus.REWARD_UNAVAILABLE;
        }
        if (prepared == null) return ExchangeStatus.REWARD_UNAVAILABLE;
        if (!offerCurrent.getAsBoolean()) return ExchangeStatus.STALE_OFFER;
        if (!player.isOnline()) return ExchangeStatus.PAYMENT_DECLINED;

        TradeSettlement settlement = currencySettlement(player, trade, times);
        long[] withdrawn = {0};
        String auditContext = "Trade for " + player.getUniqueId() + " (" + times + " exchanges): ";
        Consumer<String> audit = detail -> plugin.getLogger().severe(auditContext + detail + "; reconcile before retrying");
        TradeSettlement.Result result = settlement.run("item payment", () -> {
            if (!player.isOnline() || !offerCurrent.getAsBoolean()) return TradeSettlement.Result.DECLINED;
            withdrawn[0] = stock.consume(player, plan, plugin.getLogger());
            if (withdrawn[0] == TradeItemStock.UNVERIFIED) return TradeSettlement.Result.NEEDS_REVIEW;
            return withdrawn[0] < 0 ? TradeSettlement.Result.DECLINED : TradeSettlement.Result.SUCCESS;
        }, audit);
        if (result == TradeSettlement.Result.NEEDS_REVIEW) return ExchangeStatus.SETTLEMENT_FAILED;
        if (result == TradeSettlement.Result.DECLINED) return ExchangeStatus.PAYMENT_DECLINED;

        TradeItemRewards rewards = new TradeItemRewards(player, storage, plugin.getConfigManager());
        boolean delivered = false;
        try {
            delivered = rewards.give(prepared, audit);
        } catch (RuntimeException | LinkageError e) {
            // A reward might already have reached inventory, storage or the world. Do not retry or refund blindly.
            plugin.getLogger().log(Level.SEVERE, auditContext + "item delivery interrupted", e);
        }
        if (!delivered) plugin.getLogger().severe(auditContext + "item delivery incomplete or unverified; reconcile before retrying");
        if (player.isOnline()) {
            rewards.notifyPlayer();
            if (withdrawn[0] > 0) player.sendMessage(plugin.getConfigManager().getMessage("trade-extra-storage-withdrawn")
                    .replace("{amount}", Long.toString(withdrawn[0])));
        }
        return delivered ? ExchangeStatus.SUCCESS : ExchangeStatus.SETTLEMENT_FAILED;
    }

    private TradeSettlement currencySettlement(Player player, TradeData trade, int times) {
        TradeSettlement settlement = new TradeSettlement();
        double money = moneyTotal(trade.getRequiredMoney(), times);
        int points = trade.getRequiredPoints() * times;
        double moneyReward = moneyTotal(trade.getRewardMoney(), times);
        int pointsReward = trade.getRewardPoints() * times;
        if (money > 0) settlement.add("Vault debit " + money, () -> economyManager.withdrawMoney(player, money),
                () -> economyManager.depositMoney(player, money));
        if (points > 0) settlement.add("PlayerPoints debit " + points, () -> economyManager.withdrawPoints(player, points),
                () -> economyManager.depositPoints(player, points));
        if (moneyReward > 0) settlement.add("Vault credit " + moneyReward, () -> economyManager.depositMoney(player, moneyReward),
                () -> economyManager.withdrawMoney(player, moneyReward));
        if (pointsReward > 0) settlement.add("PlayerPoints credit " + pointsReward, () -> economyManager.depositPoints(player, pointsReward),
                () -> economyManager.withdrawPoints(player, pointsReward));
        return settlement;
    }

    private void logCheckFailure(Player player, Throwable e) {
        plugin.getLogger().warning("Could not verify trade affordability for " + player.getUniqueId() + ": " + e.getClass().getSimpleName());
    }

    private ExchangeStatus checkCurrency(Player player, TradeData trade, int times) {
        double cost = moneyTotal(trade.getRequiredMoney(), times);
        double reward = moneyTotal(trade.getRewardMoney(), times);
        if (!economyManager.supportsMoneyPrecision(trade.getRequiredMoney(), trade.getRewardMoney())
                || !economyManager.supportsMoneyPrecision(cost, reward)) return ExchangeStatus.UNAVAILABLE;
        if (cost > 0 && !economyManager.hasEnoughMoney(player, cost)) return ExchangeStatus.MISSING_MONEY;
        if (trade.getRequiredPoints() > 0 && !economyManager.hasEnoughPoints(player, trade.getRequiredPoints() * times)) return ExchangeStatus.MISSING_POINTS;
        return ExchangeStatus.SUCCESS;
    }

    /** Explains missing rows using the very same allocation as the tooltip and checkout. */
    public List<String> explainMissingItems(Player player, TradeData trade) {
        List<String> lines = new ArrayList<>();
        if (!hasItems(trade.getRequiredItems())) return lines;
        TradeItemStock stock = costStock(player, extraStorage.open(player), trade);
        ItemPayment.Plan plan = stock.forCosts(trade.getRequiredItems(), itemMatcher).plan(1);
        for (int row = 0; row < plan.supplied.length; row++) {
            ItemStack required = trade.getRequiredItems().get(row);
            if (!ItemPayment.present(required) || plan.supplied[row] >= required.getAmount()) continue;
            String closest = null;
            boolean matching = false;
            for (ItemStack candidate : stock.items) {
                if (!ItemPayment.present(candidate)) continue;
                String reason = itemMatcher.explainMismatch(required, candidate);
                if (reason == null) matching = true;
                else if (closest == null && candidate.getType() == required.getType()) closest = reason;
            }
            String detail = closest != null ? "Closest item rejected: " + closest
                    : matching ? "Not enough matching items across all requirements" : "No matching item in the bag or eligible storage";
            lines.add(required.getType() + " x" + required.getAmount() + ": found " + plan.supplied[row]
                    + " matching (storage: " + plan.fromStorage[row] + "). " + detail);
        }
        return lines;
    }

    private int batchLimit(ExtraStorageHook.Session storage, TradeData trade) {
        int rewardLimit = TradeItemRewards.batchLimit(trade.getRewardItems());
        if (storage == null) return rewardLimit;
        int configured = plugin.getConfigManager().getTradeConfig().getInt("trade.extra-storage.max-trades-per-click", 128);
        return Math.min(rewardLimit, Math.max(1, Math.min(1024, configured)));
    }

    private static TradeItemStock costStock(Player player, ExtraStorageHook.Session storage, TradeData trade) {
        return new TradeItemStock(player, storage, hasItems(trade.getRequiredItems()));
    }

    static double moneyTotal(double amount, int times) {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(times)).doubleValue();
    }

    private static boolean validAmount(TradeData trade, int times) {
        return times > 0 && trade.getRequiredMoney() >= 0 && trade.getRewardMoney() >= 0
                && trade.getRequiredPoints() >= 0 && trade.getRewardPoints() >= 0
                && (trade.getRequiredMoney() > 0 || trade.getRequiredPoints() > 0 || hasItems(trade.getRequiredItems()))
                && (trade.getRewardMoney() > 0 || trade.getRewardPoints() > 0 || hasItems(trade.getRewardItems()))
                && times <= Integer.MAX_VALUE / Math.max(1, trade.getRequiredPoints())
                && times <= Integer.MAX_VALUE / Math.max(1, trade.getRewardPoints())
                && Double.isFinite(trade.getRequiredMoney() * times)
                && Double.isFinite(trade.getRewardMoney() * times);
    }

    public String explainItemMismatch(ItemStack required, ItemStack sample) { return itemMatcher.explainMismatch(required, sample); }

    public String itemIdentity(ItemStack item) { return itemMatcher.getMMOItemKey(item); }

    private boolean servicesAvailable(TradeData trade) {
        return ((trade.getRequiredMoney() <= 0 && trade.getRewardMoney() <= 0) || economyManager.isEconomyEnabled())
                && ((trade.getRequiredPoints() <= 0 && trade.getRewardPoints() <= 0) || economyManager.isPlayerPointsEnabled());
    }

    public PaymentSnapshot snapshot(Player player) { return new PaymentSnapshot(player); }

    public final class PaymentSnapshot {
        private final Player player;
        private final TradeItemStock stock;
        private final Map<Double, Boolean> moneyChecks = new HashMap<>();
        public final double balance;
        public final int points;
        public final boolean moneyAvailable;
        public final boolean pointsAvailable;

        private PaymentSnapshot(Player player) {
            this.player = player;
            this.stock = new TradeItemStock(player, extraStorage.open(player), true);
            boolean moneyReady = economyManager.isEconomyEnabled();
            boolean pointsReady = economyManager.isPlayerPointsEnabled();
            double currentBalance = 0;
            int currentPoints = 0;
            if (moneyReady) {
                try {
                    currentBalance = economyManager.getBalance(player);
                    moneyReady = Double.isFinite(currentBalance);
                } catch (RuntimeException | LinkageError e) {
                    moneyReady = false;
                    logCheckFailure(player, e);
                }
            }
            if (pointsReady) {
                try {
                    currentPoints = economyManager.getPoints(player);
                } catch (RuntimeException | LinkageError e) {
                    pointsReady = false;
                    logCheckFailure(player, e);
                }
            }
            this.moneyAvailable = moneyReady;
            this.pointsAvailable = pointsReady;
            this.balance = moneyReady ? currentBalance : 0;
            this.points = pointsReady ? currentPoints : 0;
        }

        public int[] supplied(TradeData trade) { return itemSupply(trade).total; }

        public ItemSupply itemSupply(TradeData trade) {
            return new ItemSupply(stock.forCosts(trade.getRequiredItems(), itemMatcher).plan(1));
        }

        public boolean hasMoney(double need) {
            return moneyAvailable && moneyChecks.computeIfAbsent(need, value -> {
                try {
                    return economyManager.hasEnoughMoney(player, value);
                } catch (RuntimeException | LinkageError e) {
                    logCheckFailure(player, e);
                    return false;
                }
            });
        }
    }

    public static final class ItemSupply {
        public final int[] total;
        public final int[] fromStorage;

        private ItemSupply(ItemPayment.Plan plan) {
            total = new int[plan.supplied.length];
            fromStorage = new int[total.length];
            for (int i = 0; i < total.length; i++) {
                total[i] = (int) plan.supplied[i];
                fromStorage[i] = (int) plan.fromStorage[i];
            }
        }
    }

    private static boolean hasItems(List<ItemStack> items) {
        return items != null && items.stream().anyMatch(ItemPayment::present);
    }
}
