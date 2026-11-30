package org.quang1807.citizenstrade.hooks;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.quang1807.citizenstrade.CitizenShop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Optional bridge to a player's own storage. A session lives only for one view or exchange. */
public final class ExtraStorageHook {
    private final CitizenShop plugin;
    private Plugin provider;
    private ExtraStorageApi api;
    private boolean readWarning;

    public ExtraStorageHook(CitizenShop plugin) {
        this.plugin = plugin;
    }

    public Session open(Player player) {
        if (!Bukkit.isPrimaryThread() || !player.isOnline() || !player.hasPermission("exstorage.command.player.open")) return null;
        boolean withdraw = plugin.getConfigManager().getTradeConfig().getBoolean("trade.extra-storage.withdraw", true);
        boolean deposit = plugin.getConfigManager().getTradeConfig().getBoolean("trade.extra-storage.deposit", true)
                && player.hasPermission("exstorage.storage.pickup");
        if (!withdraw && !deposit) return null;
        Plugin installed = plugin.getServer().getPluginManager().getPlugin("ExtraStorage");
        if (installed == null || !installed.isEnabled()) return null;
        if (installed != provider) {
            provider = installed;
            api = null;
            readWarning = false;
            try {
                api = new ExtraStorageApi(provider);
                plugin.getLogger().info("ExtraStorage " + provider.getDescription().getVersion() + " hook enabled.");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                plugin.getLogger().warning("ExtraStorage hook unavailable; using inventory only: " + e);
            }
        }
        if (api == null) return null;
        try {
            boolean depositEnabled = deposit && api.pickupToStorage();
            if (!withdraw && !depositEnabled) return null;
            Object storage = api.storage(player.getUniqueId());
            Session session = new Session(player, api, storage, withdraw, depositEnabled);
            return storage != null && session.active() ? session : null;
        } catch (RuntimeException | LinkageError e) {
            warnRead(e);
            return null;
        }
    }

    private void warnRead(Throwable reason) {
        if (!readWarning) {
            readWarning = true;
            plugin.getLogger().warning("Cannot read some ExtraStorage data; using eligible items only: " + reason);
        }
    }

    public static final class Stock {
        public final String key;
        public final ItemStack item;
        public final long amount;

        Stock(String key, ItemStack item, long amount) {
            this.key = key;
            this.item = item;
            this.amount = amount;
        }
    }

    public static final class Debit {
        final String key;
        final long before;
        public final long amount;

        public Debit(Stock stock, long amount) {
            if (amount <= 0 || amount > stock.amount) throw new IllegalArgumentException("Invalid storage debit");
            this.key = stock.key;
            this.before = stock.amount;
            this.amount = amount;
        }

        long after() { return before - amount; }
    }

    public enum Withdrawal { CONFIRMED, DECLINED, UNVERIFIED }

    public static final class Deposit {
        static final Deposit NONE = new Deposit(0, 0);
        public final int stored;
        public final int uncertain;

        Deposit(int stored, int uncertain) {
            this.stored = stored;
            this.uncertain = uncertain;
        }
    }

    public final class Session {
        private final Player player;
        private final ExtraStorageApi bridge;
        private final Object storage;
        private final boolean canWithdraw;
        private final boolean canDeposit;
        private final StorageLedger ledger;

        private Session(Player player, ExtraStorageApi bridge, Object storage, boolean withdraw, boolean deposit) {
            this.player = player;
            this.bridge = bridge;
            this.storage = storage;
            this.canWithdraw = withdraw;
            this.canDeposit = deposit;
            this.ledger = new StorageLedger(new StorageLedger.Access() {
                @Override public long quantity(String key) {
                    return bridge.item(storage, key).filter(entry -> key.equals(bridge.key(entry)))
                            .map(bridge::quantity).orElse(-1L);
                }
                @Override public void subtract(String key, long amount) { bridge.subtract(storage, key, amount); }
                @Override public void add(String key, long amount) { bridge.add(storage, key, amount); }
            }, msg -> plugin.getLogger().warning("[ExtraStorage] Player " + player.getUniqueId() + ": " + msg));
        }

        private boolean active() {
            return Bukkit.isPrimaryThread() && bridge.enabled() && player.isOnline() && player.hasPermission("exstorage.command.player.open")
                    && !bridge.blacklistedWorld(player.getWorld()) && bridge.status(storage);
        }

        public List<Stock> stock() {
            if (!canWithdraw) return Collections.emptyList();
            List<Stock> result = new ArrayList<>();
            try {
                if (!active()) return Collections.emptyList();
                for (Map.Entry<String, ?> entry : bridge.items(storage).entrySet()) {
                    try {
                        Object item = entry.getValue();
                        long quantity = bridge.quantity(item);
                        if (quantity <= 0 || !bridge.loaded(item)) continue;
                        ItemStack sample = bridge.stack(item);
                        if (sample == null || sample.getType().isAir()) continue;
                        // A missing custom provider can resolve a key as a vanilla material instead.
                        if (!bridge.item(storage, sample).map(bridge::key).filter(entry.getKey()::equals).isPresent()) continue;
                        ItemStack copy = sample.clone();
                        copy.setAmount(1);
                        result.add(new Stock(entry.getKey(), copy, quantity));
                    } catch (RuntimeException | LinkageError e) {
                        warnRead(e);
                    }
                }
            } catch (RuntimeException | LinkageError e) {
                warnRead(e);
            }
            result.sort(Comparator.comparing(stock -> stock.key));
            return result;
        }

        public Withdrawal withdrawChecked(List<Debit> debits) {
            if (debits.isEmpty()) return Withdrawal.CONFIRMED;
            try {
                if (!canWithdraw || !active()) return Withdrawal.DECLINED;
            } catch (RuntimeException | LinkageError e) {
                warnRead(e);
                return Withdrawal.DECLINED;
            }
            return ledger.withdraw(debits);
        }

        public boolean restoreChecked(List<Debit> debits) {
            if (!Bukkit.isPrimaryThread() || !bridge.enabled()) {
                plugin.getLogger().warning("Cannot restore ExtraStorage payment for " + player.getUniqueId() + ": provider unavailable");
                return false;
            }
            return ledger.restore(debits);
        }

        public boolean depositBeforeInventory() {
            if (!canDeposit) return false;
            try {
                return active() && !bridge.onlyWhenFull();
            } catch (RuntimeException | LinkageError e) {
                warnRead(e);
                return false;
            }
        }

        public Deposit deposit(ItemStack reward) {
            if (!canDeposit || reward == null || reward.getType() == Material.AIR || reward.getAmount() <= 0) return Deposit.NONE;
            String key;
            long current;
            long capacity;
            try {
                // ExtraStorage stores a template key, not the exact stack. Only store plain rewards
                // with a plain round trip; upgrades, lore, rolled stats and other item data stay intact.
                if (!reward.isSimilar(new ItemStack(reward.getType())) || !active() || !bridge.pickupToStorage()
                        || !player.hasPermission("exstorage.storage.pickup") || !bridge.canStore(storage, reward)) return Deposit.NONE;
                Optional<?> found = bridge.item(storage, reward);
                if (!found.isPresent()) return Deposit.NONE;
                Object entry = found.get();
                key = bridge.key(entry);
                if (!bridge.accepts(key) || !bridge.loaded(entry) || !reward.isSimilar(bridge.stack(entry))) return Deposit.NONE;
                current = bridge.quantity(entry);
                long limit = bridge.space(storage);
                long used = limit == -1 ? 0 : bridge.used(storage);
                capacity = used < 0 ? 0 : (limit == -1 ? Long.MAX_VALUE : Math.max(0, limit)) - used;
            } catch (RuntimeException | LinkageError e) {
                warnRead(e);
                return Deposit.NONE;
            }
            return ledger.deposit(key, current, reward.getAmount(), capacity);
        }
    }
}
