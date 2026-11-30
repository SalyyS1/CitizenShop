package org.quang1807.citizenstrade.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.models.TradeData;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TradeDataManager {
    private static final List<String> RECIPE_FIELDS = Arrays.asList(
            "requiredMoney", "requiredPoints", "requiredItems", "rewardMoney", "rewardPoints", "rewardItems");

    private final File tradesFile;
    private final Map<String, Map<String, TradeData>> liveTrades = new HashMap<>();
    private final Logger logger;
    private FileConfiguration tradesConfig = new YamlConfiguration();
    private byte[] loadedBytes;
    private boolean loaded;
    private long revision;

    public TradeDataManager(CitizenShop plugin) {
        this(new File(plugin.getDataFolder(), "trades.yml"), plugin.getLogger());
    }

    TradeDataManager(File file, Logger logger) {
        this.tradesFile = file;
        this.logger = logger;
    }

    public File getTradesFile() {
        return tradesFile;
    }

    public FileConfiguration getTradesConfig() {
        return tradesConfig;
    }

    public long getRevision() {
        return revision;
    }

    static final class LoadedTrades {
        private final FileConfiguration config;
        private final byte[] bytes;
        private final Map<String, Map<String, TradeData>> trades;

        private LoadedTrades(FileConfiguration config, byte[] bytes, Map<String, Map<String, TradeData>> trades) {
            this.config = config;
            this.bytes = bytes;
            this.trades = trades;
        }
    }

    public void loadTrades() {
        try {
            publish(prepareLoad(false));
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "Could not load trades.yml; keeping the current trades", e);
        }
    }

    /** Parses and validates the entire catalog without touching the current catalog or file. */
    LoadedTrades prepareLoad(boolean startup) throws IOException {
        byte[] bytes = StrictYaml.readIfPresent(tradesFile);
        if (bytes == null && !startup) throw new NoSuchFileException(tradesFile.toString());
        YamlConfiguration yaml = bytes == null ? new YamlConfiguration()
                : StrictYaml.parse(tradesFile.toString(), bytes);
        return new LoadedTrades(yaml, bytes, parseTrades(yaml));
    }

    void publish(LoadedTrades next) {
        updateLiveTrades(next.trades, next.config, next.bytes);
    }

    /** Creates the initial empty file only after successful bootstrap. */
    public void writeMissingDefault() {
        if (!loaded || loadedBytes != null) return;
        try {
            Files.createDirectories(tradesFile.toPath().toAbsolutePath().getParent());
            Files.createFile(tradesFile.toPath());
            loadedBytes = new byte[0];
        } catch (FileAlreadyExistsException ignored) {
            // Do not adopt a file that appeared after staging; a subsequent reload must validate it.
        } catch (IOException | RuntimeException e) {
            logger.log(Level.WARNING, "Could not create the initial trades.yml", e);
        }
    }

    /** Returns detached, editable maps. Published values are read-only; replace them with recipe drafts. */
    public Map<String, Map<String, TradeData>> snapshotTrades() {
        return copyMaps(liveTrades);
    }

    public void saveTrades() {
        commitTrades(liveTrades);
    }

    public boolean saveTrade(String npcId, String tradeId, TradeData trade) {
        Map<String, Map<String, TradeData>> snapshot = snapshotTrades();
        snapshot.computeIfAbsent(npcId, key -> new HashMap<>()).put(tradeId, trade);
        return commitTrades(snapshot);
    }

    /** Atomically replaces the file, then publishes on the server thread. TradeData identities are retained. */
    public boolean commitTrades(Map<String, Map<String, TradeData>> trades) {
        try {
            if (!loaded) throw new IOException("No valid loaded trade catalog");
            Map<String, Map<String, TradeData>> next = copyMaps(trades);
            // Freeze caller-owned drafts, but keep the identity of previously published recipes.
            next.values().forEach(entries -> entries.replaceAll((id, trade) -> trade == null ? null : trade.frozenCopy()));
            YamlConfiguration yaml = serialize(next);
            byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
            if (!Arrays.equals(loadedBytes, StrictYaml.readIfPresent(tradesFile))) {
                throw new IOException("trades.yml changed on disk. Reload and validate it before saving.");
            }
            replaceFile(tradesFile.toPath(), bytes);
            updateLiveTrades(next, yaml, bytes);
            return true;
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "Could not save trades.yml; no new trades were published", e);
            return false;
        }
    }

    private void updateLiveTrades(Map<String, Map<String, TradeData>> trades, FileConfiguration config, byte[] bytes) {
        liveTrades.clear();
        liveTrades.putAll(trades);
        tradesConfig = config;
        loadedBytes = bytes;
        loaded = true;
        revision++;
    }

    private static Map<String, Map<String, TradeData>> copyMaps(Map<String, Map<String, TradeData>> trades) {
        Map<String, Map<String, TradeData>> result = new HashMap<>();
        trades.forEach((id, entries) -> result.put(id, new HashMap<>(entries)));
        return result;
    }

    private static Map<String, Map<String, TradeData>> parseTrades(FileConfiguration yaml) throws IOException {
        Map<String, Map<String, TradeData>> result = new HashMap<>();
        if (!yaml.contains("trades")) return result;
        ConfigurationSection trades = asSection(yaml, "trades");
        for (String npcId : trades.getKeys(false)) {
            ConfigurationSection npc = asSection(trades, npcId);
            Map<String, TradeData> entries = new HashMap<>();
            for (String tradeId : npc.getKeys(false)) {
                ConfigurationSection section = asSection(npc, tradeId);
                for (String field : section.getKeys(false)) {
                    if (!RECIPE_FIELDS.contains(field)) {
                        throw new IOException("trades.yml: unknown recipe field " + section.getCurrentPath() + "." + field);
                    }
                }
                TradeData trade = new TradeData();
                trade.setRequiredMoney(readMoney(section, "requiredMoney"));
                trade.setRequiredPoints(readPoints(section, "requiredPoints"));
                trade.setRewardMoney(readMoney(section, "rewardMoney"));
                trade.setRewardPoints(readPoints(section, "rewardPoints"));
                trade.setRequiredItems(readItems(section, "requiredItems"));
                trade.setRewardItems(readItems(section, "rewardItems"));
                validateTrade(trade, section.getCurrentPath());
                entries.put(tradeId, trade.frozenCopy());
            }
            if (!entries.isEmpty()) result.put(npcId, entries);
        }
        return result;
    }

    private YamlConfiguration serialize(Map<String, Map<String, TradeData>> trades) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        for (String key : tradesConfig.getKeys(false)) {
            if (!key.equals("trades")) yaml.set(key, tradesConfig.get(key));
        }
        for (Map.Entry<String, Map<String, TradeData>> npc : trades.entrySet()) {
            validateId(npc.getKey());
            for (Map.Entry<String, TradeData> entry : npc.getValue().entrySet()) {
                validateId(entry.getKey());
                String path = "trades." + npc.getKey() + "." + entry.getKey();
                TradeData trade = entry.getValue();
                validateTrade(trade, path);
                yaml.set(path + ".requiredMoney", trade.getRequiredMoney());
                yaml.set(path + ".requiredPoints", trade.getRequiredPoints());
                yaml.set(path + ".rewardMoney", trade.getRewardMoney());
                yaml.set(path + ".rewardPoints", trade.getRewardPoints());
                List<ItemStack> required = trade.getRequiredItems();
                List<ItemStack> reward = trade.getRewardItems();
                if (!required.isEmpty()) yaml.set(path + ".requiredItems", required);
                if (!reward.isEmpty()) yaml.set(path + ".rewardItems", reward);
            }
        }
        trades.values().removeIf(Map::isEmpty);
        return yaml;
    }

    private static void validateId(String id) throws IOException {
        if (id == null || id.trim().isEmpty() || id.indexOf('.') >= 0) {
            throw new IOException("Invalid NPC/trade identifier: " + id);
        }
    }

    private static ConfigurationSection asSection(ConfigurationSection parent, String key) throws IOException {
        ConfigurationSection value = parent.getConfigurationSection(key);
        if (value != null) return value;
        throw invalid(parent, key, "a mapping");
    }

    private static double readMoney(ConfigurationSection section, String key) throws IOException {
        if (!section.contains(key)) return 0;
        Object value = section.get(key);
        if (value instanceof Number) {
            double amount = ((Number) value).doubleValue();
            if (Double.isFinite(amount) && amount >= 0) return amount;
        }
        throw invalid(section, key, "a finite non-negative number");
    }

    private static int readPoints(ConfigurationSection section, String key) throws IOException {
        if (!section.contains(key)) return 0;
        Object value = section.get(key);
        if (value instanceof Integer && (Integer) value >= 0) return (Integer) value;
        throw invalid(section, key, "a non-negative integer no larger than " + Integer.MAX_VALUE);
    }

    private static List<ItemStack> readItems(ConfigurationSection section, String key) throws IOException {
        List<ItemStack> items = new ArrayList<>();
        if (!section.contains(key)) return items;
        List<?> values = section.getList(key);
        if (values == null) throw invalid(section, key, "a list of Bukkit item stacks");
        for (int i = 0; i < values.size(); i++) {
            Object item = values.get(i);
            if (!(item instanceof ItemStack)) throw invalid(section, key + "[" + i + "]", "a Bukkit item stack");
            items.add((ItemStack) item);
        }
        return items;
    }

    private static void validateTrade(TradeData trade, String path) throws IOException {
        if (trade == null || !Double.isFinite(trade.getRequiredMoney()) || trade.getRequiredMoney() < 0
                || !Double.isFinite(trade.getRewardMoney()) || trade.getRewardMoney() < 0
                || trade.getRequiredPoints() < 0 || trade.getRewardPoints() < 0) {
            throw new IOException("trades.yml: " + path + " has invalid currency amounts");
        }
        validateItems(trade.getRequiredItems(), path + ".requiredItems");
        validateItems(trade.getRewardItems(), path + ".rewardItems");
        if (!trade.isValid()) throw new IOException("trades.yml: " + path + " must have both a cost and a reward");
    }

    private static void validateItems(List<ItemStack> items, String path) throws IOException {
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            Material type = item == null ? null : item.getType();
            if (type == null || type == Material.AIR || type == Material.CAVE_AIR || type == Material.VOID_AIR
                    || item.getAmount() <= 0) {
                throw new IOException("trades.yml: " + path + "[" + i + "] must be a non-empty item stack");
            }
        }
    }

    private static IOException invalid(ConfigurationSection section, String key, String expected) {
        String path = section.getCurrentPath();
        return new IOException("trades.yml: " + (path.isEmpty() ? "" : path + ".") + key + " must be " + expected);
    }

    static void replaceFile(Path target, FileConfiguration contents) throws IOException {
        replaceFile(target, contents.saveToString().getBytes(StandardCharsets.UTF_8));
    }

    private static void replaceFile(Path target, byte[] contents) throws IOException {
        Path temporary = Files.createTempFile(target.toAbsolutePath().getParent(), "trades-", ".yml.tmp");
        try {
            Files.write(temporary, contents);
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException | RuntimeException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }
}
