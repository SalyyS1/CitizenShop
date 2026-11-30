package org.quang1807.citizenstrade.managers;

import org.quang1807.citizenstrade.CitizenShop;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.PlayerPointsAPI;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.logging.Level;

public class EconomyManager {
    private final CitizenShop plugin;
    private Economy economy;
    private PlayerPointsAPI playerPointsAPI;

    public EconomyManager(CitizenShop plugin) {
        this.plugin = plugin;
    }

    public boolean setupEconomy() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }

        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }

        economy = rsp.getProvider();
        return economy != null;
    }

    public boolean setupPlayerPoints() {
        if (plugin.getServer().getPluginManager().getPlugin("PlayerPoints") == null) {
            return false;
        }

        try {
            playerPointsAPI = PlayerPoints.getInstance().getAPI();
            return playerPointsAPI != null;
        } catch (Exception e) {
            plugin.getLogger().warning("Error setting up PlayerPoints: " + e.getMessage());
            return false;
        }
    }


    public boolean hasEnoughMoney(Player player, double amount) {
        return economy != null && economy.has(player, amount);
    }

    /** @return true only if the economy confirms the withdrawal */
    public boolean takeMoney(Player player, double amount) {
        try {
            return withdrawMoney(player, amount);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().warning("Vault withdrawal unconfirmed for " + player.getUniqueId() + ": " + e.getClass().getSimpleName());
            return false;
        }
    }

    // Settlement must distinguish a rejection from an exception after an external write.
    boolean withdrawMoney(Player player, double amount) {
        return economy != null && confirmedMoney(economy.withdrawPlayer(player, amount), amount);
    }

    boolean depositMoney(Player player, double amount) {
        return economy != null && confirmedMoney(economy.depositPlayer(player, amount), amount);
    }

    static boolean confirmedMoney(EconomyResponse response, double amount) {
        boolean success = response.transactionSuccess();
        if (response.amount != (success ? amount : 0.0)) {
            throw new UnverifiedChange("Vault reported an unexpected change: " + response.amount);
        }
        return success;
    }

    public void giveMoney(Player player, double amount) {
        try {
            if (depositMoney(player, amount)) return;
            plugin.getLogger().warning("Vault credit declined for " + player.getUniqueId() + ": " + amount);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "Vault credit failed for " + player.getUniqueId() + ": " + amount, e);
        }
    }

    boolean supportsMoneyPrecision(double debit, double credit) {
        if (debit == 0 && credit == 0) return true;
        if (economy == null) return false;
        int digits = economy.fractionalDigits();
        return digits < 0 || (decimalPlaces(debit) <= digits && decimalPlaces(credit) <= digits);
    }

    private static int decimalPlaces(double amount) {
        return BigDecimal.valueOf(amount).stripTrailingZeros().scale();
    }

    public double getBalance(Player player) {
        return economy != null ? economy.getBalance(player) : 0.0;
    }


    public boolean hasEnoughPoints(Player player, int amount) {
        return playerPointsAPI != null && playerPointsAPI.look(player.getUniqueId()) >= amount;
    }

    /** @return true only if PlayerPoints confirms the points were taken */
    public boolean takePoints(Player player, int amount) {
        return playerPointsAPI != null && playerPointsAPI.take(player.getUniqueId(), amount);
    }

    boolean withdrawPoints(Player player, int amount) {
        return changePoints(player, -amount);
    }

    boolean depositPoints(Player player, int amount) {
        return changePoints(player, amount);
    }

    private boolean changePoints(Player player, int delta) {
        if (playerPointsAPI == null) return false;
        UUID id = player.getUniqueId();
        int before = playerPointsAPI.look(id);
        long expected = (long) before + delta;
        if (expected < Integer.MIN_VALUE || expected > Integer.MAX_VALUE) return false;
        // PlayerPointsChangeEvent can alter the signed delta even when the API returns true.
        boolean accepted = delta < 0 ? playerPointsAPI.take(id, -delta) : playerPointsAPI.give(id, delta);
        return confirmedPoints(accepted, delta, before, playerPointsAPI.look(id));
    }

    static boolean confirmedPoints(boolean accepted, int delta, int before, int after) {
        long actual = (long) after - before;
        if (actual != (accepted ? delta : 0)) {
            throw new UnverifiedChange("PlayerPoints reported an unexpected change: " + actual);
        }
        return accepted;
    }

    static final class UnverifiedChange extends IllegalStateException {
        UnverifiedChange(String detail) { super(detail); }
    }

    public void givePoints(Player player, int amount) {
        try {
            if (depositPoints(player, amount)) return;
            plugin.getLogger().warning("PlayerPoints credit declined for " + player.getUniqueId() + ": " + amount);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "PlayerPoints credit failed for " + player.getUniqueId() + ": " + amount, e);
        }
    }

    public int getPoints(Player player) {
        return playerPointsAPI != null ? playerPointsAPI.look(player.getUniqueId()) : 0;
    }


    public Economy getEconomy() {
        return economy;
    }

    public PlayerPointsAPI getPlayerPointsAPI() {
        return playerPointsAPI;
    }

    public boolean isEconomyEnabled() {
        return economy != null;
    }

    public boolean isPlayerPointsEnabled() {
        return playerPointsAPI != null;
    }
}