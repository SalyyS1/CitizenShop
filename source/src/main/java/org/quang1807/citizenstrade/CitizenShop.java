package org.quang1807.citizenstrade;

import org.quang1807.citizenstrade.commands.CommandManager;
import org.quang1807.citizenstrade.config.ConfigManager;
import org.quang1807.citizenstrade.config.TradeDataManager;
import org.quang1807.citizenstrade.gui.GuiItemTags;
import org.quang1807.citizenstrade.gui.GuiManager;
import org.quang1807.citizenstrade.gui.TradeEditor;
import org.quang1807.citizenstrade.listeners.ChatListener;
import org.quang1807.citizenstrade.listeners.InventoryListener;
import org.quang1807.citizenstrade.listeners.NPCClickListener;
import org.quang1807.citizenstrade.managers.EconomyManager;
import org.quang1807.citizenstrade.managers.TradeManager;
import org.quang1807.citizenstrade.models.TradeData;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class CitizenShop extends JavaPlugin {

    private static CitizenShop instance;


    private ConfigManager configManager;
    private TradeDataManager tradeDataManager;
    private EconomyManager economyManager;
    private TradeManager tradeManager;
    private GuiManager guiManager;
    private TradeEditor tradeEditor;
    private boolean ready;


    private Map<UUID, String> editingNpc = new HashMap<>();
    private Map<UUID, String> editingTradeId = new HashMap<>();
    private Map<UUID, String> chatInput = new java.util.concurrent.ConcurrentHashMap<>();
    private Map<UUID, String> currentTradeNpc = new HashMap<>();
    private Map<UUID, String> currentTradeId = new HashMap<>();
    private Map<UUID, Integer> playerCurrentPage = new HashMap<>();
    private Map<UUID, Integer> playerShopPage = new HashMap<>();
    private Map<UUID, Map<Integer, String>> playerTradeSlots = new HashMap<>();


    private Map<String, Location> npcLocations = new HashMap<>();

    @Override
    public void onEnable() {
        instance = this;
        economyManager = new EconomyManager(this);
        if (!setupDependencies()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        PluginCommand ctCommand = getCommand("ct");
        if (ctCommand == null) {
            getLogger().severe("Missing /ct command in plugin.yml; plugin disabled.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        configManager = new ConfigManager(this);
        tradeDataManager = new TradeDataManager(this);
        if (!loadState(true)) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        tradeManager = new TradeManager(this);
        GuiItemTags.init(this);
        org.quang1807.citizenstrade.gui.ShopPagePreference.init(this);
        org.quang1807.citizenstrade.hooks.MMOItemsHook.init(getLogger());
        org.quang1807.citizenstrade.hooks.MMOItemsHook.listenForReload(this);
        guiManager = new GuiManager(this);
        tradeEditor = new TradeEditor(this);

        getServer().getPluginManager().registerEvents(tradeEditor, this);
        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new NPCClickListener(this), this);
        getServer().getPluginManager().registerEvents(new org.quang1807.citizenstrade.gui.MMOItemsBrowser(this), this);


        CommandManager commandManager = new CommandManager(this);
        getServer().getPluginManager().registerEvents(commandManager, this);
        ctCommand.setExecutor(commandManager);
        ctCommand.setTabCompleter(commandManager);


        new BukkitRunnable() {
            @Override
            public void run() {
                cacheNpcLocations();
            }
        }.runTaskLater(this, 40L);

        getLogger().info("░█████╗░██╗████████╗██╗███████╗███████╗███╗░░██╗       ░██████╗██╗░░██╗░█████╗░██████╗░");
        getLogger().info("██╔══██╗██║╚══██╔══╝██║╚════██║██╔════╝████╗░██║       ██╔════╝██║░░██║██╔══██╗██╔══██╗");
        getLogger().info("██║░░╚═╝██║░░░██║░░░██║░░███╔═╝█████╗░░██╔██╗██║       ╚█████╗░███████║██║░░██║██████╔╝");
        getLogger().info("██║░░██╗██║░░░██║░░░██║██╔══╝░░██╔══╝░░██║╚████║       ░╚═══██╗██╔══██║██║░░██║██╔═══╝░");
        getLogger().info("╚█████╔╝██║░░░██║░░░██║███████╗███████╗██║░╚███║       ██████╔╝██║░░██║╚█████╔╝██║░░░░░");
        getLogger().info("░╚════╝░╚═╝░░░╚═╝░░░╚═╝╚══════╝╚══════╝╚═╝░░╚══╝       ╚═════╝░╚═╝░░╚═╝░╚════╝░╚═╝░░░░░");
        getLogger().info("");
        getLogger().info("=============================");
        getLogger().info("Made by Fin12n");
        getLogger().info("Discord: quang18807");
        getLogger().info("Bio: fin12n.github.io");
        getLogger().info("=============================");
        getLogger().info("");
        // Do not touch the data directory until dependencies, all files, and runtime setup passed.
        ready = true;
        configManager.writeMissingDefaults();
        tradeDataManager.writeMissingDefault();
        getLogger().info("CitizenShop has been enabled!");
    }

    @Override
    public void onDisable() {
        ready = false;
        if (tradeEditor != null) tradeEditor.cancelAll();
        if (guiManager != null) guiManager.closeManagedViews();
        chatInput.clear();
        getLogger().info("CitizenShop has been disabled!");
    }

    private boolean setupDependencies() {
        if (!getServer().getPluginManager().isPluginEnabled("Vault")) {
            getLogger().severe("Vault is not enabled! Plugin disabled.");
            return false;
        }

        if (!getServer().getPluginManager().isPluginEnabled("Citizens")) {
            getLogger().severe("Citizens is not enabled! Plugin disabled.");
            return false;
        }


        if (!economyManager.setupEconomy()) {
            getLogger().severe("Economy system not found! Plugin disabled.");
            return false;
        }

        if (!economyManager.setupPlayerPoints()) {
            getLogger().warning("PlayerPoints not found! Point trading will be disabled.");
        }

        return true;
    }

    public void cacheNpcLocations() {
        npcLocations.clear();
        try {
            NPCRegistry registry = CitizensAPI.getNPCRegistry();
            if (registry != null) {
                for (NPC npc : registry) {
                    if (npc != null && npc.isSpawned() && npc.getEntity() != null) {
                        String npcId = String.valueOf(npc.getId());
                        npcLocations.put(npcId, npc.getEntity().getLocation());
                    }
                }
                getLogger().info("Cached " + npcLocations.size() + " NPC locations");
            }
        } catch (Exception e) {
            getLogger().warning("Could not cache NPC locations: " + e.getMessage());
        }
    }

    public void reload() {
        reloadSafely();
    }

    /** Reloads the complete runtime configuration on the Bukkit server thread. */
    public boolean reloadSafely() {
        if (!ready || !getServer().isPrimaryThread()) {
            getLogger().warning("CitizenShop reload requires a running plugin on the server thread.");
            return false;
        }
        if (!loadState(false)) return false;

        // The new trade revision invalidates old clicks before close events can run.
        tradeEditor.cancelAll();
        chatInput.clear();
        guiManager.closeManagedViews();
        org.quang1807.citizenstrade.hooks.MMOItemsHook.invalidateLegacyIndex();
        cacheNpcLocations();
        return true;
    }

    private boolean loadState(boolean startup) {
        try {
            configManager.loadState(tradeDataManager, startup);
            return true;
        } catch (IOException | RuntimeException e) {
            getLogger().log(Level.SEVERE, startup ? "Could not load CitizenShop data; plugin disabled"
                    : "Could not reload CitizenShop data; keeping the current state", e);
            return false;
        }
    }


    public static CitizenShop getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public TradeDataManager getTradeDataManager() {
        return tradeDataManager;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    public TradeManager getTradeManager() {
        return tradeManager;
    }

    public TradeEditor getTradeEditor() {
        return tradeEditor;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }


    public Map<UUID, String> getEditingNpc() {
        return editingNpc;
    }

    public Map<UUID, String> getEditingTradeId() {
        return editingTradeId;
    }

    public Map<UUID, String> getChatInput() {
        return chatInput;
    }

    public Map<UUID, String> getCurrentTradeNpc() {
        return currentTradeNpc;
    }

    public Map<UUID, String> getCurrentTradeId() {
        return currentTradeId;
    }

    public Map<UUID, Integer> getPlayerCurrentPage() {
        return playerCurrentPage;
    }

    public Map<UUID, Integer> getPlayerShopPage() {
        return playerShopPage;
    }

    public Map<UUID, Map<Integer, String>> getPlayerTradeSlots() {
        return playerTradeSlots;
    }

    public Map<String, Location> getNpcLocations() {
        return npcLocations;
    }

    /** Returns detached, editable maps containing read-only published recipes. */
    public Map<String, Map<String, TradeData>> getNpcTrades() {
        return tradeDataManager == null ? new HashMap<>() : tradeDataManager.snapshotTrades();
    }


    private Map<UUID, Integer> playerTradeManagementPage = new HashMap<>();


    public Map<UUID, Integer> getPlayerTradeManagementPage() {
        return playerTradeManagementPage;
    }
}
