package org.quang1807.citizenstrade.hooks;

import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Bound through the vendor classloader, without shipping or requiring the vendor jar to build. */
final class ExtraStorageApi {
    private static final String PACKAGE = "me.hsgamer.extrastorage.";
    private static final String PLUGIN_CLASS = PACKAGE + "ExtraStorage";
    private final Plugin plugin;
    private final Method instance, user, storage, getItems, getItem, status, space, used, canStore, add, subtract;
    private final Method key, loaded, stack, quantity, component, blacklistedWorld, blacklist, whitelist, limitWhitelist, onlyWhenFull, pickupToStorage;
    private final Class<?> cacheType, settingsType;

    ExtraStorageApi(Plugin plugin) throws ReflectiveOperationException {
        this.plugin = plugin;
        String version = plugin.getDescription().getVersion();
        if (!supportsBuild(version, plugin.getClass().getName())) {
            throw new IllegalArgumentException("unsupported ExtraStorage build " + version + "; expected 3.16.1 or 3.16.2");
        }
        Class<?> api = load("api.StorageAPI");
        instance = api.getMethod("getInstance");
        user = api.getMethod("getUser", UUID.class);
        storage = load("api.user.User").getMethod("getStorage");
        Class<?> storageType = load("api.storage.Storage");
        getItems = storageType.getMethod("getItems");
        getItem = storageType.getMethod("getItem", Object.class);
        status = storageType.getMethod("getStatus");
        space = storageType.getMethod("getSpace");
        used = storageType.getMethod("getUsedSpace");
        canStore = storageType.getMethod("canStore", Object.class);
        add = storageType.getMethod("add", Object.class, long.class);
        subtract = storageType.getMethod("subtract", Object.class, long.class);
        Class<?> itemType = load("api.item.Item");
        key = itemType.getMethod("getKey");
        loaded = itemType.getMethod("isLoaded");
        stack = itemType.getMethod("getItem");
        quantity = itemType.getMethod("getQuantity");
        component = plugin.getClass().getMethod("get", Class.class);
        cacheType = load("manager.CacheManager");
        settingsType = load("config.SettingConfig");
        blacklistedWorld = cacheType.getMethod("isBlacklistedWorld", World.class);
        blacklist = cacheType.getMethod("getBlacklist");
        whitelist = cacheType.getMethod("getWhitelist");
        limitWhitelist = settingsType.getMethod("limitWhitelist");
        onlyWhenFull = settingsType.getMethod("onlyStoreWhenInvFull");
        pickupToStorage = settingsType.getMethod("pickupToStorage");
    }

    static boolean supportsBuild(String version, String pluginClass) {
        return PLUGIN_CLASS.equals(pluginClass) && ("3.16.1".equals(version) || "3.16.2".equals(version));
    }

    boolean enabled() { return plugin.isEnabled(); }
    Object storage(UUID owner) { return call(storage, call(user, call(instance, null), owner)); }
    @SuppressWarnings("unchecked")
    Map<String, ?> items(Object value) { return (Map<String, ?>) call(getItems, value); }
    Optional<?> item(Object value, Object identity) { return (Optional<?>) call(getItem, value, identity); }
    boolean status(Object value) { return (Boolean) call(status, value); }
    long space(Object value) { return (Long) call(space, value); }
    long used(Object value) { return (Long) call(used, value); }
    boolean canStore(Object value, ItemStack item) { return (Boolean) call(canStore, value, item); }
    void add(Object value, String identity, long amount) { call(add, value, identity, amount); }
    void subtract(Object value, String identity, long amount) { call(subtract, value, identity, amount); }
    String key(Object entry) { return (String) call(key, entry); }
    boolean loaded(Object entry) { return (Boolean) call(loaded, entry); }
    ItemStack stack(Object entry) { return (ItemStack) call(stack, entry); }
    long quantity(Object entry) { return (Long) call(quantity, entry); }
    boolean pickupToStorage() { return (Boolean) call(pickupToStorage, call(component, plugin, settingsType)); }
    boolean onlyWhenFull() { return (Boolean) call(onlyWhenFull, call(component, plugin, settingsType)); }
    boolean blacklistedWorld(World world) { return (Boolean) call(blacklistedWorld, call(component, plugin, cacheType), world); }

    boolean accepts(String identity) {
        Object cache = call(component, plugin, cacheType);
        Object settings = call(component, plugin, settingsType);
        return !((Collection<?>) call(blacklist, cache)).contains(identity)
                && (!(Boolean) call(limitWhitelist, settings) || ((Collection<?>) call(whitelist, cache)).contains(identity));
    }

    private Class<?> load(String name) throws ClassNotFoundException {
        return Class.forName(PACKAGE + name, false, plugin.getClass().getClassLoader());
    }

    private static Object call(Method method, Object instance, Object... args) {
        try {
            return method.invoke(instance, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException(method.getName() + " failed", cause);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(method.getName() + " is not accessible", e);
        }
    }
}
