package org.quang1807.citizenstrade.config;

import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.gui.GuiManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ConfigManager {
    private final Logger logger;
    private final Function<String, InputStream> resources;
    private final File configFile;
    private final File guiConfigFile;
    private final File tradeConfigFile;
    private LoadedConfigs current;
    private String reloadIssue;

    public ConfigManager(CitizenShop plugin) {
        this(plugin.getDataFolder(), plugin::getResource, plugin.getLogger());
    }

    ConfigManager(File folder, Function<String, InputStream> resources, Logger logger) {
        this.logger = logger;
        this.resources = resources;
        configFile = new File(folder, "config.yml");
        guiConfigFile = new File(folder, "gui.yml");
        tradeConfigFile = new File(folder, "trade-settings.yml");
    }

    private static final class LoadedConfigs {
        private final FileConfiguration config;
        private final FileConfiguration gui;
        private final FileConfiguration trade;
        private final List<String> issues;

        private LoadedConfigs(FileConfiguration config, FileConfiguration gui, FileConfiguration trade, List<String> issues) {
            this.config = config;
            this.gui = gui;
            this.trade = trade;
            this.issues = Collections.unmodifiableList(new ArrayList<>(issues));
        }
    }

    public void loadConfigs() {
        try {
            current = prepareLoad(false);
            reloadIssue = null;
        } catch (IOException e) {
            reloadIssue = e.getMessage();
            logger.log(Level.SEVERE, "Configuration load failed; keeping the current configuration", e);
        }
    }

    /** Stages all four files. Startup may recover in memory; a reload must validate them all. */
    public void loadState(TradeDataManager trades, boolean startup) throws IOException {
        try {
            LoadedConfigs configs = prepareLoad(startup);
            TradeDataManager.LoadedTrades catalog = trades.prepareLoad(startup);
            current = configs;
            trades.publish(catalog);
            reloadIssue = null;
        } catch (IOException e) {
            if (!startup) reloadIssue = e.getMessage();
            throw e;
        }
    }

    public List<String> getLoadIssues(TradeDataManager trades) {
        // A strict reload reports the first current blocker; old startup errors may already be fixed on disk.
        if (reloadIssue != null) return Collections.singletonList(reloadIssue);
        Set<String> issues = new LinkedHashSet<>();
        if (current != null) issues.addAll(current.issues);
        issues.addAll(trades.getLoadIssues());
        return Collections.unmodifiableList(new ArrayList<>(issues));
    }

    private LoadedConfigs prepareLoad(boolean startup) throws IOException {
        List<String> issues = new ArrayList<>();
        return new LoadedConfigs(readConfig(configFile, startup, issues), readConfig(guiConfigFile, startup, issues),
                readConfig(tradeConfigFile, startup, issues), issues);
    }

    private FileConfiguration readConfig(File file, boolean startup, List<String> issues) throws IOException {
        String name = file.getName();
        YamlConfiguration defaults;
        try (InputStream in = openResource(name)) {
            defaults = StrictYaml.parse(name + " (bundled)", readResource(in));
        }
        if (file.equals(guiConfigFile)) GuiManager.validateLayouts(defaults);
        try {
            byte[] bytes = StrictYaml.readIfPresent(file);
            if (bytes == null) {
                if (startup) return defaults;
                throw new NoSuchFileException(file.toString());
            }
            YamlConfiguration loaded = StrictYaml.parse(name, bytes);
            validateSection(loaded, defaults, name);
            if (file.equals(configFile)) {
                ConfigurationSection messages = loaded.getConfigurationSection("messages");
                if (messages != null) {
                    for (Map.Entry<String, Object> message : messages.getValues(false).entrySet()) {
                        requireType(message.getValue(), "", name + ": messages." + message.getKey());
                    }
                }
            }
            loaded.setDefaults(defaults);
            if (file.equals(guiConfigFile)) {
                try {
                    GuiManager.validateLayouts(loaded);
                } catch (IllegalArgumentException e) {
                    throw new IOException(name + ": " + e.getMessage(), e);
                }
            }
            return loaded;
        } catch (IOException | RuntimeException e) {
            String issue = StrictYaml.describeFailure(name, e);
            if (!startup) throw new IOException(issue, e);
            issues.add(issue);
            logger.log(Level.WARNING, "Using in-memory defaults only: " + issue, e);
            if (file.equals(tradeConfigFile)) {
                // A broken settings file must not enable storage changes the operator may have disabled.
                defaults.set("trade.extra-storage.withdraw", false);
                defaults.set("trade.extra-storage.deposit", false);
            }
            return defaults;
        }
    }

    private InputStream openResource(String name) throws IOException {
        InputStream in = resources.apply(name);
        if (in == null) throw new IOException("Missing bundled " + name);
        return in;
    }

    private static byte[] readResource(InputStream in) throws IOException {
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = in.read(buffer)) != -1) result.write(buffer, 0, count);
        return result.toByteArray();
    }

    private static void validateSection(ConfigurationSection actual, ConfigurationSection template, String path)
            throws IOException {
        for (Map.Entry<String, Object> entry : actual.getValues(false).entrySet()) {
            Object expected = template.get(entry.getKey());
            if (expected != null) requireType(entry.getValue(), expected, path + "." + entry.getKey());
        }
    }

    private static void requireType(Object actual, Object expected, String path) throws IOException {
        if (expected instanceof ConfigurationSection && actual instanceof ConfigurationSection) {
            validateSection((ConfigurationSection) actual, (ConfigurationSection) expected, path);
        } else if (expected instanceof List && actual instanceof List) {
            List<?> example = (List<?>) expected;
            List<?> given = (List<?>) actual;
            if (!example.isEmpty()) {
                for (int i = 0; i < given.size(); i++) requireType(given.get(i), example.get(0), path + "[" + i + "]");
            }
        } else if (expected instanceof Map && actual instanceof Map) {
            Map<?, ?> example = (Map<?, ?>) expected;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) actual).entrySet()) {
                Object value = example.get(entry.getKey());
                if (value != null) requireType(entry.getValue(), value, path + "." + entry.getKey());
            }
        } else if (actual == null || actual.getClass() != expected.getClass()
                || expected instanceof Map || expected instanceof List || expected instanceof ConfigurationSection) {
            throw new IOException(path + ": expected " + typeName(expected));
        }
    }

    private static String typeName(Object example) {
        if (example instanceof Map || example instanceof ConfigurationSection) return "a mapping";
        if (example instanceof List) return "a list";
        return example.getClass().getSimpleName();
    }

    /** Installs defaults only after successful bootstrap. Never replaces an existing file. */
    public void writeMissingDefaults() {
        for (File file : new File[]{configFile, guiConfigFile, tradeConfigFile}) {
            if (Files.exists(file.toPath())) continue;
            try (InputStream in = openResource(file.getName())) {
                Files.createDirectories(file.toPath().toAbsolutePath().getParent());
                Files.copy(in, file.toPath());
            } catch (FileAlreadyExistsException ignored) {
                // Another writer created it; only a subsequent reload can use that file.
            } catch (IOException | RuntimeException e) {
                logger.log(Level.WARNING, "Could not install default " + file.getName(), e);
            }
        }
    }

    public void saveConfigs() {
        if (current == null) return;
        if (!current.issues.isEmpty() || reloadIssue != null) {
            logger.warning("Configuration changes were not saved: repair the YAML files and run /ct reload first.");
            return;
        }
        try {
            current.config.save(configFile);
            current.gui.save(guiConfigFile);
            current.trade.save(tradeConfigFile);
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "Error saving configuration files", e);
        }
    }

    public String getMessage(String key) {
        return translateColors(readMessage(getConfig(), key));
    }

    static String readMessage(FileConfiguration config, String key) {
        String message = config == null ? null : config.getString("messages." + key);
        return message != null ? message : "&cMessage not found: " + key;
    }

    public String translateColors(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public FileConfiguration getConfig() {
        return current == null ? null : current.config;
    }

    public FileConfiguration getGuiConfig() {
        return current == null ? null : current.gui;
    }

    public FileConfiguration getTradeConfig() {
        return current == null ? null : current.trade;
    }

    public File getConfigFile() {
        return configFile;
    }

    public File getGuiConfigFile() {
        return guiConfigFile;
    }

    public File getTradeConfigFile() {
        return tradeConfigFile;
    }

    public boolean isNBTDebugEnabled() {
        return current != null && current.trade.getBoolean("trade.debug-nbt-matching");
    }
}
