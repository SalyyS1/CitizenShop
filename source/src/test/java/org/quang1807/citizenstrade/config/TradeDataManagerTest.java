package org.quang1807.citizenstrade.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.quang1807.citizenstrade.models.TradeData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class TradeDataManagerTest {
    @TempDir Path directory;

    @Test
    void replacesThePreviousFileWithReadableYaml() throws IOException {
        Path file = directory.resolve("trades.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("trades.58.1.requiredMoney", 1200);
        TradeDataManager.replaceFile(file, yaml);
        yaml.set("trades.58.2.requiredPoints", 8);
        TradeDataManager.replaceFile(file, yaml);
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file.toFile());
        assertEquals(1200, loaded.getInt("trades.58.1.requiredMoney"));
        assertEquals(8, loaded.getInt("trades.58.2.requiredPoints"));
        assertSingleEntry();
    }

    @Test
    void leavesExistingContentAndCleansTemporaryFileOnFailure() throws IOException {
        Path existing = Files.createDirectory(directory.resolve("trades.yml"));
        Path kept = Files.createFile(existing.resolve("existing.yml"));
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("trades.58.1.requiredMoney", 1200);

        assertThrows(IOException.class, () -> TradeDataManager.replaceFile(existing, yaml));
        assertTrue(Files.isRegularFile(kept));
        assertSingleEntry();
    }

    @Test
    void refusesToWriteBeforeAnySuccessfulLoad() throws IOException {
        Path file = directory.resolve("trades.yml");
        byte[] existing = write(file, "trades:\n  58:\n    1: {requiredMoney: 2, rewardPoints: 3}\n");
        TradeDataManager manager = manager(file);

        manager.saveTrades();

        assertEquals(0, manager.getRevision());
        assertArrayEquals(existing, Files.readAllBytes(file));
    }

    @Test
    void commitsDetachedMapsAndKeepsUnchangedTradeIdentity() throws IOException {
        Path file = directory.resolve("trades.yml");
        write(file, "trades:\n  58:\n    1: {requiredMoney: 2, rewardPoints: 3}\n");
        TradeDataManager manager = manager(file);
        manager.loadTrades();
        long revision = manager.getRevision();
        Map<String, Map<String, TradeData>> snapshot = manager.snapshotTrades();
        TradeData original = snapshot.get("58").get("1");
        assertEquals(0, original.getRequiredPoints());
        assertTrue(original.getRewardItems().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> original.setRequiredMoney(99));
        assertThrows(UnsupportedOperationException.class, () -> original.getRewardItems().add(new ItemStack(Material.STONE)));

        TradeData draft = new TradeData();
        draft.setRequiredMoney(5);
        draft.setRewardPoints(3);
        snapshot.get("58").put("2", draft);
        assertFalse(manager.snapshotTrades().get("58").containsKey("2"));
        assertTrue(manager.commitTrades(snapshot));
        assertEquals(revision + 1, manager.getRevision());
        assertSame(original, manager.snapshotTrades().get("58").get("1"));
        TradeData published = manager.snapshotTrades().get("58").get("2");
        assertNotSame(draft, published);
        assertThrows(UnsupportedOperationException.class, () -> published.setRewardPoints(9));
        draft.setRewardPoints(9);
        snapshot.get("58").clear();
        snapshot.clear();
        assertEquals(2, manager.snapshotTrades().get("58").size());
        assertEquals(3, manager.snapshotTrades().get("58").get("2").getRewardPoints());
        assertEquals(3, StrictYaml.parse(file.toString(), Files.readAllBytes(file))
                .getInt("trades.58.2.rewardPoints"));
    }

    @Test
    void frozenRecipeDoesNotShareMutableItemListsOrStacks() {
        ItemStack input = new ItemStack(Material.DIAMOND, 2);
        ItemStack reward = new ItemStack(Material.EMERALD, 3);
        List<ItemStack> draftInputs = new ArrayList<>();
        draftInputs.add(input);
        TradeData draft = new TradeData();
        draft.setRequiredItems(draftInputs);
        draft.getRewardItems().add(reward);
        TradeData published = draft.frozenCopy();

        input.setAmount(17);
        reward.setAmount(19);
        draftInputs.clear();
        published.getRequiredItems().get(0).setAmount(21);
        published.getRewardItems().get(0).setAmount(23);

        assertEquals(2, published.getRequiredItems().get(0).getAmount());
        assertEquals(3, published.getRewardItems().get(0).getAmount());
        assertThrows(UnsupportedOperationException.class, () -> published.setRequiredItems(draftInputs));
        assertThrows(UnsupportedOperationException.class, () -> published.getRewardItems().clear());
        assertSame(published, published.frozenCopy());
    }

    @Test
    void invalidCommitPreservesFileCatalogAndRevision() throws IOException {
        Path file = directory.resolve("trades.yml");
        byte[] existing = write(file, "trades:\n  58:\n    1: {requiredMoney: 2, rewardPoints: 3}\n");
        TradeDataManager manager = manager(file);
        manager.loadTrades();
        long revision = manager.getRevision();
        TradeData original = manager.snapshotTrades().get("58").get("1");

        TradeData rejected = new TradeData();
        assertFalse(manager.saveTrade("58", "1", rejected));
        rejected.setRequiredMoney(42);
        rejected.setRewardPoints(42);

        assertArrayEquals(existing, Files.readAllBytes(file));
        assertEquals(revision, manager.getRevision());
        assertSame(original, manager.snapshotTrades().get("58").get("1"));
        assertEquals(2.0, original.getRequiredMoney());
    }

    @Test
    void rejectsAirAndEmptyItemStacksBeforeWriting() throws IOException {
        Path file = directory.resolve("trades.yml");
        byte[] existing = write(file, "{}");
        TradeDataManager manager = manager(file);
        manager.loadTrades();
        long revision = manager.getRevision();
        for (ItemStack invalid : new ItemStack[]{new ItemStack(Material.CAVE_AIR), new ItemStack(Material.STONE, 0)}) {
            TradeData candidate = new TradeData();
            candidate.setRequiredMoney(1);
            candidate.setRewardPoints(1);
            candidate.getRequiredItems().add(invalid);
            assertFalse(manager.saveTrade("58", "1", candidate));
        }
        assertArrayEquals(existing, Files.readAllBytes(file));
        assertEquals(revision, manager.getRevision());
        assertTrue(manager.snapshotTrades().isEmpty());
    }

    @Test
    void rejectsInvalidFieldsAndDoesNotOverwriteTheRejectedInput() throws IOException {
        Path file = directory.resolve("trades.yml");
        write(file, "trades:\n  58:\n    1: {requiredMoney: 2, rewardPoints: 3}\n");
        TradeDataManager manager = manager(file);
        manager.loadTrades();
        long revision = manager.getRevision();
        TradeData original = manager.snapshotTrades().get("58").get("1");

        for (String trade : new String[]{"[", "true", "{requiredMoney: 1}", "{rewardPoints: 3}",
                "{requiredMoney: '2', rewardPoints: 3}", "{requiredMoney: .inf, rewardPoints: 3}",
                "{requiredMoney: 2, rewardPoints: 3.1}", "{requiredMoney: 2, rewardPoints: 2147483648}",
                "{requiredMoney: -1, requiredPoints: 2, rewardPoints: 3}",
                "{requiredMoney: 2, rewardPoints: 3, requiredItems: false}",
                "{requiredMoney: 2, rewardPoints: 3, requiredItems: [DIAMOND]}",
                "{requiredMoney: 2, rewardPoints: 3, requiredItems: null}",
                "{requiredMoney: 2, rewardPoints: 3, rewardPoints: 4}"}) {
            byte[] invalid = write(file, "trades:\n  58:\n    1: " + trade + "\n");
            assertThrows(IOException.class, () -> manager.prepareLoad(false), trade);
            assertFalse(manager.commitTrades(manager.snapshotTrades()), trade);
            assertArrayEquals(invalid, Files.readAllBytes(file), trade);
            assertEquals(revision, manager.getRevision(), trade);
            assertSame(original, manager.snapshotTrades().get("58").get("1"), trade);
        }
    }

    @Test
    void rejectsUnknownFieldInOtherwiseValidMixedRecipe() throws IOException {
        Path file = directory.resolve("trades.yml");
        String recipe = "catalog: {owner: 'admin'}\ntrades:\n  58:\n    1:\n"
                + "      requiredMoney: 2.5\n      requiredPoints: 3\n      rewardMoney: 1\n      rewardPoints: 8\n";
        write(file, recipe);
        TradeDataManager manager = manager(file);
        manager.loadTrades();
        TradeData original = manager.snapshotTrades().get("58").get("1");
        assertEquals(2.5, original.getRequiredMoney());
        assertEquals(3, original.getRequiredPoints());
        assertTrue(manager.commitTrades(manager.snapshotTrades()));
        assertEquals("admin", StrictYaml.parse(file.toString(), Files.readAllBytes(file)).getString("catalog.owner"));
        long revision = manager.getRevision();

        byte[] invalid = write(file, recipe + "      requirdItems: []\n");
        IOException error = assertThrows(IOException.class, () -> manager.prepareLoad(false));

        assertTrue(error.getMessage().contains("trades.58.1.requirdItems"));
        assertSame(original, manager.snapshotTrades().get("58").get("1"));
        assertEquals(revision, manager.getRevision());
        assertArrayEquals(invalid, Files.readAllBytes(file));
    }

    @Test
    void explicitEmptyFileReplacesTheCatalog() throws IOException {
        Path file = directory.resolve("trades.yml");
        write(file, "trades:\n  58:\n    1: {requiredMoney: 2, rewardPoints: 3}\n");
        TradeDataManager manager = manager(file);
        manager.loadTrades();
        long revision = manager.getRevision();
        write(file, "# intentionally empty\n");

        manager.loadTrades();

        assertTrue(manager.snapshotTrades().isEmpty());
        assertEquals(revision + 1, manager.getRevision());
    }

    private TradeDataManager manager(Path file) {
        Logger log = Logger.getAnonymousLogger();
        log.setLevel(Level.OFF);
        return new TradeDataManager(file.toFile(), log);
    }

    private static byte[] write(Path file, String content) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        Files.write(file, bytes);
        return bytes;
    }

    private void assertSingleEntry() throws IOException {
        try (Stream<Path> paths = Files.list(directory)) { assertEquals(1, paths.count()); }
    }
}
