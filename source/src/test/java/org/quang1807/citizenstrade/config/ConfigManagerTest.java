package org.quang1807.citizenstrade.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.quang1807.citizenstrade.models.TradeData;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerTest {
    @TempDir Path directory;

    @Test
    void oldConfigUsesBundledShopMessagesAndKeepsCustomText() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("messages:\n  trade-completed: '&6Đã đổi theo cấu hình riêng'\n");
        try (InputStreamReader bundled = new InputStreamReader(
                ConfigManagerTest.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            config.setDefaults(YamlConfiguration.loadConfiguration(bundled));
        }

        assertEquals("&eChi phí cho một lượt", ConfigManager.readMessage(config, "shop-availability-title"));
        assertEquals("&a✓ {name} &7{have}/{need}", ConfigManager.readMessage(config, "shop-availability-enough"));
        assertEquals("&c✗ {name} &7{have}/{need} · thiếu {missing}",
                ConfigManager.readMessage(config, "shop-availability-missing"));
        assertEquals("&6Đã đổi theo cấu hình riêng", ConfigManager.readMessage(config, "trade-completed"));
        assertEquals("&cMessage not found: unknown-message", ConfigManager.readMessage(config, "unknown-message"));
        assertFalse(config.contains("messages.shop-availability-title", true));
    }

    @Test
    void startupUsesDefaultGuiWithoutOverwritingBadFileOrDiscardingGoodTrades() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        byte[] tradeBytes = write("trades.yml", "trades:\n  58:\n    1: {requiredMoney: 12, rewardPoints: 2}\n");
        byte[] guiBytes = write("gui.yml", "npc-shop: [\n");

        config.loadState(trades, true);
        config.writeMissingDefaults();
        config.saveConfigs();

        assertNotNull(config.getConfig());
        assertNotNull(config.getGuiConfig().getString("npc-shop.title"));
        assertEquals(12.0, trades.snapshotTrades().get("58").get("1").getRequiredMoney());
        assertEquals(1, trades.getRevision());
        assertTrue(Files.exists(directory.resolve("config.yml")));
        assertTrue(Files.exists(directory.resolve("trade-settings.yml")));
        assertArrayEquals(guiBytes, Files.readAllBytes(directory.resolve("gui.yml")));
        assertArrayEquals(tradeBytes, Files.readAllBytes(directory.resolve("trades.yml")));
        assertEquals(1, config.getLoadIssues(trades).size());
        assertTrue(config.getLoadIssues(trades).get(0).startsWith("gui.yml: invalid YAML at line "));
    }

    @Test
    void failedReloadKeepsAllFourLiveFilesAndSuccessfulReloadReplacesThem() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        write("config.yml", "messages: {trade-completed: 'old'}\n");
        write("gui.yml", "npc-shop: {title: 'old'}\n");
        write("trade-settings.yml", "trade: {debug-nbt-matching: false}\n");
        write("trades.yml", "trades:\n  58:\n    1: {requiredMoney: 2, rewardPoints: 3}\n");
        config.loadState(trades, true);
        FileConfiguration originalConfig = config.getConfig();
        FileConfiguration originalGui = config.getGuiConfig();
        FileConfiguration originalSettings = config.getTradeConfig();
        FileConfiguration originalTrades = trades.getTradesConfig();
        TradeData original = trades.snapshotTrades().get("58").get("1");
        long revision = trades.getRevision();

        write("config.yml", "messages: {trade-completed: 'new'}\n");
        write("gui.yml", "npc-shop: {title: 'new'}\n");
        write("trade-settings.yml", "trade: {debug-nbt-matching: true}\n");
        byte[] invalid = write("trades.yml", "trades:\n  58:\n    1: {requiredItems: invalid, rewardPoints: 3}\n");
        assertThrows(IOException.class, () -> config.loadState(trades, false));
        assertSame(originalConfig, config.getConfig());
        assertSame(originalGui, config.getGuiConfig());
        assertSame(originalSettings, config.getTradeConfig());
        assertSame(originalTrades, trades.getTradesConfig());
        assertSame(original, trades.snapshotTrades().get("58").get("1"));
        assertEquals(revision, trades.getRevision());
        assertArrayEquals(invalid, Files.readAllBytes(directory.resolve("trades.yml")));
        assertEquals(1, config.getLoadIssues(trades).size());
        assertTrue(config.getLoadIssues(trades).get(0).contains("trades.58.1.requiredItems"));

        write("trades.yml", "trades:\n  58:\n    1: {requiredMoney: 5, rewardPoints: 3}\n");
        config.loadState(trades, false);
        assertEquals("new", config.getMessage("trade-completed"));
        assertEquals("new", config.getGuiConfig().getString("npc-shop.title"));
        assertTrue(config.isNBTDebugEnabled());
        assertEquals(128, config.getTradeConfig().getInt("trade.extra-storage.max-trades-per-click"));
        assertEquals(5.0, trades.snapshotTrades().get("58").get("1").getRequiredMoney());
        assertEquals(revision + 1, trades.getRevision());
        assertTrue(config.getLoadIssues(trades).isEmpty());
    }

    @Test
    void startupReportsInvalidValuesAndTurnsOffStorageWithBrokenTradeSettings() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        byte[] main = write("config.yml", "messages: {trade-completed: false}");
        byte[] gui = write("gui.yml", "npc-shop: {trade-rows: [{required: [2], arrow: 2, reward: 5}]}");
        byte[] tradeSettings = write("trade-settings.yml", "trade: {extra-storage: {max-trades-per-click: '128'}}");

        config.loadState(trades, true);
        config.saveConfigs();

        assertEquals(3, config.getLoadIssues(trades).size());
        assertTrue(config.getLoadIssues(trades).get(0).contains("messages.trade-completed"));
        assertTrue(config.getLoadIssues(trades).get(1).startsWith("gui.yml:"));
        assertTrue(config.getLoadIssues(trades).get(2).contains("max-trades-per-click"));
        assertFalse(config.getTradeConfig().getBoolean("trade.extra-storage.withdraw"));
        assertFalse(config.getTradeConfig().getBoolean("trade.extra-storage.deposit"));
        assertArrayEquals(main, Files.readAllBytes(directory.resolve("config.yml")));
        assertArrayEquals(gui, Files.readAllBytes(directory.resolve("gui.yml")));
        assertArrayEquals(tradeSettings, Files.readAllBytes(directory.resolve("trade-settings.yml")));
    }

    @Test
    void incompleteTradeDoesNotBlockStartupAndSuccessfulReloadRestoresWrites() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        String incomplete = "trades:\n  58:\n    16: {requiredMoney: 5, rewardPoints: 1}\n"
                + "    17: {rewardPoints: 2}\n    18: {requiredMoney: 10}\n  59: invalid\n";
        byte[] invalid = write("trades.yml", incomplete);

        config.loadState(trades, true);
        config.writeMissingDefaults();
        trades.writeMissingDefault();
        assertEquals(1, trades.snapshotTrades().get("58").size());
        assertFalse(trades.snapshotTrades().containsKey("59"));
        assertEquals(3, config.getLoadIssues(trades).size());
        assertTrue(config.getLoadIssues(trades).contains("trades.yml: trades.58.17 is missing cost"));
        assertTrue(config.getLoadIssues(trades).contains("trades.yml: trades.58.18 is missing reward"));
        assertTrue(config.getLoadIssues(trades).contains("trades.yml: trades.59 must be a mapping"));
        assertFalse(trades.commitTrades(trades.snapshotTrades()));
        assertArrayEquals(invalid, Files.readAllBytes(directory.resolve("trades.yml")));

        long revision = trades.getRevision();
        assertThrows(IOException.class, () -> config.loadState(trades, false));
        assertEquals(revision, trades.getRevision());
        write("trades.yml", "trades:\n  58:\n    16: {requiredMoney: 5, rewardPoints: 1}\n"
                + "    17: {requiredPoints: 3, rewardPoints: 2}\n");
        write("gui.yml", "npc-shop: [\n");
        assertThrows(IOException.class, () -> config.loadState(trades, false));
        assertEquals(1, config.getLoadIssues(trades).size());
        assertTrue(config.getLoadIssues(trades).get(0).startsWith("gui.yml:"));
        assertFalse(trades.commitTrades(trades.snapshotTrades()), "A corrected file still needs validation first");
        write("gui.yml", "{}\n");
        config.loadState(trades, false);
        assertEquals(revision + 1, trades.getRevision());
        assertTrue(config.getLoadIssues(trades).isEmpty());
        assertEquals(3, trades.snapshotTrades().get("58").get("17").getRequiredPoints());
        assertTrue(trades.commitTrades(trades.snapshotTrades()));
    }

    @Test
    void startupIsolatesNullFieldsAmbiguousIdsAndUnreadableItems() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        byte[] bytes = write("trades.yml", "trades:\n  58:\n    16: {requiredMoney: 5, rewardPoints: 1}\n"
                + "    17: {requiredItems: null, requiredMoney: 2, rewardPoints: 1}\n"
                + "    18: {requiredMoney: 2, rewardItems: [{'==': MissingItemAlias}]}\n"
                + "    19: {requiredMoney: 7, rewardPoints: 2}\n    '19': {requiredMoney: 3, rewardPoints: 2}\n"
                + "    20: {requiredItems: {type: STONE}, requiredMoney: 5, rewardPoints: 1}\n");
        config.loadState(trades, true);

        assertEquals(java.util.Collections.singleton("16"), trades.snapshotTrades().get("58").keySet());
        assertEquals(4, config.getLoadIssues(trades).size());
        assertTrue(config.getLoadIssues(trades).stream().anyMatch(issue -> issue.contains("trades.58.17")));
        assertTrue(config.getLoadIssues(trades).stream().anyMatch(issue -> issue.contains("trades.58.18")));
        assertTrue(config.getLoadIssues(trades).stream().anyMatch(issue -> issue.contains("trades.58.19")));
        assertTrue(config.getLoadIssues(trades).stream().anyMatch(issue -> issue.contains("trades.58.20.requiredItems")));
        assertFalse(trades.commitTrades(trades.snapshotTrades()));
        assertArrayEquals(bytes, Files.readAllBytes(directory.resolve("trades.yml")));
        config.writeMissingDefaults();
        long revision = trades.getRevision();
        write("trades.yml", "trades:\n  58:\n    16: {requiredMoney: 5, rewardPoints: 1}\n"
                + "    18: {requiredMoney: 2, rewardItems: [{'==': MissingItemAlias}]}\n");
        assertThrows(IOException.class, () -> config.loadState(trades, false));
        assertTrue(config.getLoadIssues(trades).get(0).contains("trades.58.18"));
        assertEquals(revision, trades.getRevision());
    }

    @Test
    void malformedCatalogStartsEmptyAndCannotBeOverwritten() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        byte[] bytes = write("trades.yml", "trades: [\n");
        config.loadState(trades, true);
        assertTrue(trades.snapshotTrades().isEmpty());
        assertTrue(config.getLoadIssues(trades).get(0).startsWith("trades.yml: invalid YAML at line "));
        trades.writeMissingDefault();
        assertFalse(trades.commitTrades(trades.snapshotTrades()));
        assertArrayEquals(bytes, Files.readAllBytes(directory.resolve("trades.yml")));
    }

    private ConfigManager configManager() {
        return new ConfigManager(directory.toFile(), name -> getClass().getResourceAsStream("/" + name),
                Logger.getAnonymousLogger());
    }

    private TradeDataManager tradeManager() {
        return new TradeDataManager(directory.resolve("trades.yml").toFile(), Logger.getAnonymousLogger());
    }

    private byte[] write(String filename, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        Files.write(directory.resolve(filename), bytes);
        return bytes;
    }
}
