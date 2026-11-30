package org.quang1807.citizenstrade.managers;

import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.config.TradeDataManager;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.models.TradeData;
import org.quang1807.citizenstrade.models.TradeDraft;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Turns old trade items that are copies of MMOItems (but lost their MMOItems data) back into
 * real MMOItems, so they follow the MMOItems config from then on.
 *
 * An item is recognised by its display name without colors: first among MMOItems of the same
 * material, then among all MMOItems. If several MMOItems share that name, the one whose lore
 * shares the most lines wins; a tie is skipped and reported. Items without a custom name are
 * vanilla and are never touched. trades.yml is backed up before anything is written.
 */
public class MMOItemsConverter {

    /** Result of a scan; {@code apply()} writes the planned changes. */
    public final class Report {
        public int scanned;
        public int alreadyMmo;
        public final Map<String, Integer> converted = new TreeMap<>();   // "name -> TYPE:ID" -> count
        public final Map<String, Integer> ambiguous = new TreeMap<>();   // name -> count
        public final Map<String, Integer> unmatched = new TreeMap<>();   // name -> count
        private final Map<String, Map<String, TradeData>> planned;
        private final long revision;

        public Report() {
            this.planned = data.snapshotTrades();
            this.revision = data.getRevision();
        }

        public int convertedCount() {
            int total = 0;
            for (int n : converted.values()) total += n;
            return total;
        }

        /** Backs up trades.yml, applies the conversions and saves. Returns the backup file. */
        public File apply() throws IOException {
            if (revision != data.getRevision()) throw new IOException("Trades changed since the conversion scan. Scan again.");
            File backup = backupTrades();
            if (!data.commitTrades(planned)) throw new IOException("Could not save converted trades.yml");
            return backup;
        }
    }

    private static final class Candidate {
        final String type;
        final String id;
        final String material;
        final List<String> lore;

        Candidate(String type, String id, ItemStack item) {
            this.type = type;
            this.id = id;
            this.material = item.getType().name();
            this.lore = plainLore(item);
        }
    }

    private final TradeDataManager data;

    public MMOItemsConverter(CitizenShop plugin) {
        this.data = plugin.getTradeDataManager();
    }

    /** Scans every trade without changing live trades or disk. */
    public Report scan() {
        Report report = new Report();
        Map<String, List<Candidate>> byName = indexMmoItems();
        for (Map<String, TradeData> trades : report.planned.values()) {
            for (Map.Entry<String, TradeData> entry : trades.entrySet()) {
                TradeData draft = TradeDraft.copy(entry.getValue());
                boolean requiredChanged = planList(draft.getRequiredItems(), byName, report);
                boolean rewardsChanged = planList(draft.getRewardItems(), byName, report);
                if (requiredChanged || rewardsChanged) entry.setValue(draft);
            }
        }
        return report;
    }

    private boolean planList(List<ItemStack> items, Map<String, List<Candidate>> byName, Report report) {
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            if (item == null || item.getType().isAir()) continue;
            report.scanned++;
            if (MMOItemsHook.identify(item) != null) {
                report.alreadyMmo++;
                continue;
            }
            String name = plainName(item);
            if (name == null) continue; // vanilla item, leave it alone

            Candidate match = pick(item, byName.get(name), report, name);
            if (match == null) continue;

            ItemStack fresh = MMOItemsHook.create(match.type, match.id);
            if (fresh == null) {
                report.unmatched.merge(name, 1, Integer::sum);
                continue;
            }
            fresh.setAmount(item.getAmount());
            items.set(i, fresh);
            changed = true;
            report.converted.merge(name + " -> " + match.type + ":" + match.id, 1, Integer::sum);
        }
        return changed;
    }

    private Candidate pick(ItemStack item, List<Candidate> all, Report report, String name) {
        if (all == null || all.isEmpty()) {
            report.unmatched.merge(name, 1, Integer::sum);
            return null;
        }
        List<Candidate> pool = new ArrayList<>();
        for (Candidate c : all) if (c.material.equals(item.getType().name())) pool.add(c);
        if (pool.isEmpty()) pool = all; // material changed in MMOItems config since the copy was made
        if (pool.size() == 1) return pool.get(0);

        // Several MMOItems with this name: choose the one sharing the most lore lines
        List<String> lore = plainLore(item);
        Candidate best = null;
        int bestScore = -1;
        boolean tie = false;
        for (Candidate c : pool) {
            int score = 0;
            for (String line : c.lore) if (lore.contains(line)) score++;
            if (score > bestScore) {
                best = c;
                bestScore = score;
                tie = false;
            } else if (score == bestScore) {
                tie = true;
            }
        }
        if (tie) {
            report.ambiguous.merge(name, 1, Integer::sum);
            return null;
        }
        return best;
    }

    /** Generates every MMOItem once and groups them by colorless display name. */
    private Map<String, List<Candidate>> indexMmoItems() {
        Map<String, List<Candidate>> byName = new HashMap<>();
        for (String type : MMOItemsHook.getTypes()) {
            for (String id : MMOItemsHook.getItemIds(type)) {
                ItemStack item = MMOItemsHook.create(type, id);
                String name = item == null ? null : plainName(item);
                if (name != null) byName.computeIfAbsent(name, k -> new ArrayList<>()).add(new Candidate(type, id, item));
            }
        }
        return byName;
    }

    private File backupTrades() throws IOException {
        File trades = data.getTradesFile();
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
        File backup = new File(trades.getParentFile(), "trades.yml.backup-" + stamp);
        Files.copy(trades.toPath(), backup.toPath());
        return backup;
    }

    private static String plainName(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return null;
        String name = MMOItemsHook.normalizeLegacyName(meta.getDisplayName());
        return name.isEmpty() ? null : name;
    }

    private static List<String> plainLore(ItemStack item) {
        List<String> lines = new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) return lines;
        for (String line : meta.getLore()) {
            String plain = ChatColor.stripColor(line).trim();
            if (!plain.isEmpty()) lines.add(plain);
        }
        return lines;
    }
}
