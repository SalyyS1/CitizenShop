package org.salyvn.citizenstrade.npc;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;

/**
 * FancyNpcs API bound through the vendor class loader, so CitizenShop builds and runs without the FancyNpcs jar.
 * Method names follow FancyNpcs 2.12.1 (de.oliver.fancynpcs.api).
 */
final class FancyNpcsApi {
    private static final String PACKAGE = "de.oliver.fancynpcs.api.";

    private final Object plugin;
    private final Method npcManager, npcById, allNpcs, npcData, dataId, dataName, dataLocation;
    private final Method eventNpc, eventPlayer, eventTrigger;
    private final Class<? extends Event> interactEvent;

    FancyNpcsApi(Object plugin) throws ReflectiveOperationException {
        this.plugin = plugin;
        ClassLoader loader = plugin.getClass().getClassLoader();
        Class<?> api = load(loader, "FancyNpcsPlugin");
        if (!api.isInstance(plugin)) throw new ClassCastException("FancyNpcs plugin does not implement " + api.getName());
        npcManager = api.getMethod("getNpcManager");
        Class<?> manager = load(loader, "NpcManager");
        npcById = manager.getMethod("getNpcById", String.class);
        allNpcs = manager.getMethod("getAllNpcs");
        npcData = load(loader, "Npc").getMethod("getData");
        Class<?> data = load(loader, "NpcData");
        dataId = data.getMethod("getId");
        dataName = data.getMethod("getName");
        dataLocation = data.getMethod("getLocation");
        Class<?> event = load(loader, "events.NpcInteractEvent");
        if (!Event.class.isAssignableFrom(event) || !Cancellable.class.isAssignableFrom(event)) {
            throw new ClassCastException(event.getName() + " is not a cancellable Bukkit event");
        }
        interactEvent = event.asSubclass(Event.class);
        eventNpc = event.getMethod("getNpc");
        eventPlayer = event.getMethod("getPlayer");
        eventTrigger = event.getMethod("getInteractionType");
    }

    Class<? extends Event> interactEvent() {
        return interactEvent;
    }

    Object npcById(String id) {
        return call(npcById, manager(), id);
    }

    Collection<?> allNpcs() {
        Object npcs = call(allNpcs, manager());
        return npcs instanceof Collection ? (Collection<?>) npcs : java.util.Collections.emptyList();
    }

    String id(Object npc) {
        return (String) call(dataId, data(npc));
    }

    String name(Object npc) {
        return (String) call(dataName, data(npc));
    }

    Location location(Object npc) {
        return (Location) call(dataLocation, data(npc));
    }

    Object eventNpc(Event event) {
        return call(eventNpc, event);
    }

    Player eventPlayer(Event event) {
        return (Player) call(eventPlayer, event);
    }

    /** LEFT_CLICK, RIGHT_CLICK, ANY_CLICK or CUSTOM. */
    String trigger(Event event) {
        Object trigger = call(eventTrigger, event);
        return trigger instanceof Enum ? ((Enum<?>) trigger).name() : String.valueOf(trigger);
    }

    private Object manager() {
        return call(npcManager, plugin);
    }

    private Object data(Object npc) {
        return call(npcData, npc);
    }

    private static Class<?> load(ClassLoader loader, String name) throws ClassNotFoundException {
        return Class.forName(PACKAGE + name, false, loader);
    }

    private static Object call(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("FancyNpcs API is not accessible: " + method.getName(), e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException("FancyNpcs call failed: " + method.getName(), cause);
        }
    }
}
