package org.quang1807.citizenstrade;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class ShopPermissionsTest {
    @Test
    void descriptorKeepsLegacyGrantsAndDoesNotGateTheWholeCommand() throws Exception {
        YamlConfiguration descriptor = new YamlConfiguration();
        descriptor.options().pathSeparator('/'); // Permission names contain literal dots.
        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/plugin.yml")), StandardCharsets.UTF_8)) {
            descriptor.load(reader);
        }
        assertFalse(descriptor.contains("commands/ct/permission"));
        assertEquals("1.20", descriptor.getString("api-version"));
        assertEquals("op", descriptor.getString("permissions/citizenshop.admin/default"));
        assertEquals("op", descriptor.getString("permissions/citizentrade.admin/default"));
        assertEquals("op", descriptor.getString("permissions/citizenshop.reload/default"));
        assertTrue(descriptor.getBoolean("permissions/citizentrade.admin/children/citizenshop.admin"));
        assertTrue(descriptor.getBoolean("permissions/citizentrade.reload/children/citizenshop.reload"));
        assertTrue(descriptor.getBoolean("permissions/citizenshop.use/default"));
        assertTrue(descriptor.getBoolean("permissions/citizentrade.use/default"));
    }

    @Test
    void reloadStandsAloneAndEitherUseNodeCanDeny() {
        Map<String, Boolean> permissions = new HashMap<>();
        permissions.put("citizenshop.reload", true);
        permissions.put("citizenshop.use", true);
        permissions.put("citizentrade.use", true);
        Player player = Player.class.cast(Proxy.newProxyInstance(Player.class.getClassLoader(),
                new Class<?>[]{Player.class}, (object, method, args) -> {
                    if (method.getName().equals("hasPermission")) return permissions.getOrDefault((String) args[0], false);
                    throw new AssertionError(method.getName());
                }));
        assertTrue(ShopPermissions.canReload(player));
        assertFalse(ShopPermissions.canManage(player));
        assertTrue(ShopPermissions.canUse(player));
        permissions.put("citizentrade.use", false);
        assertFalse(ShopPermissions.canUse(player));
        permissions.put("citizentrade.use", true);
        permissions.put("citizenshop.use", false);
        assertFalse(ShopPermissions.canUse(player));
        permissions.put("citizenshop.admin", true);
        permissions.put("citizenshop.reload", false);
        assertTrue(ShopPermissions.canManage(player));
        assertFalse(ShopPermissions.canReload(player));
    }
}
