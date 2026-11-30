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
    void failedStartupDoesNotGenerateFilesOrTouchExistingTradeData() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        byte[] bytes = write("trades.yml", "trades:\n  58:\n    1: {requiredMoney: 12, rewardPoints: 2}\n");
        write("gui.yml", "npc-shop: [\n");

        assertThrows(IOException.class, () -> config.loadState(trades, true));

        assertNull(config.getConfig());
        assertEquals(0, trades.getRevision());
        assertFalse(Files.exists(directory.resolve("config.yml")));
        assertFalse(Files.exists(directory.resolve("trade-settings.yml")));
        assertArrayEquals(bytes, Files.readAllBytes(directory.resolve("trades.yml")));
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

        write("trades.yml", "trades:\n  58:\n    1: {requiredMoney: 5, rewardPoints: 3}\n");
        config.loadState(trades, false);
        assertEquals("new", config.getMessage("trade-completed"));
        assertEquals("new", config.getGuiConfig().getString("npc-shop.title"));
        assertTrue(config.isNBTDebugEnabled());
        assertEquals(128, config.getTradeConfig().getInt("trade.extra-storage.max-trades-per-click"));
        assertEquals(5.0, trades.snapshotTrades().get("58").get("1").getRequiredMoney());
        assertEquals(revision + 1, trades.getRevision());
    }

    @Test
    void invalidPresentValuesDoNotFallBackToBundledDefaults() throws IOException {
        ConfigManager config = configManager();
        TradeDataManager trades = tradeManager();
        String[] files = {"config.yml", "gui.yml", "gui.yml", "trade-settings.yml"};
        String[] contents = {"messages: {trade-completed: false}", "npc-shop: {remember-last-page: 'false'}",
                "npc-shop: {trade-rows: [{required: [2, '3'], arrow: 4, reward: 5}]}",
                "trade: {extra-storage: {max-trades-per-click: '128'}}"};
        for (int test = 0; test < files.length; test++) {
            String filename = files[test];
            write(filename, contents[test]);
            IOException failure = assertThrows(IOException.class, () -> config.loadState(trades, true));
            assertTrue(failure.getMessage().contains(filename));
            assertEquals(0, trades.getRevision());
            Files.delete(directory.resolve(filename));
        }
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
