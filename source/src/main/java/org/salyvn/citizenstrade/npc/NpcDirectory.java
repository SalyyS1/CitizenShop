package org.salyvn.citizenstrade.npc;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

/** Looks NPCs up across every enabled NPC plugin; one failing plugin does not hide the others. */
public final class NpcDirectory {
    private final List<NpcSource> sources;
    private final Logger logger;

    public NpcDirectory(List<NpcSource> sources, Logger logger) {
        this.sources = Collections.unmodifiableList(new ArrayList<>(sources));
        this.logger = logger;
    }

    public boolean isEmpty() {
        return sources.isEmpty();
    }

    public List<String> sourceNames() {
        List<String> names = new ArrayList<>();
        for (NpcSource source : sources) names.add(source.name());
        return names;
    }

    public ShopNpc find(String key) {
        if (key == null) return null;
        for (NpcSource source : sources) {
            if (!source.owns(key)) continue;
            try {
                return source.find(key);
            } catch (RuntimeException | LinkageError e) {
                warn(source, e);
                return null;
            }
        }
        return null;
    }

    /** Sources in registration order, each in its own display order. */
    public List<ShopNpc> all() {
        List<ShopNpc> result = new ArrayList<>();
        for (NpcSource source : sources) {
            try {
                result.addAll(source.all());
            } catch (RuntimeException | LinkageError e) {
                warn(source, e);
            }
        }
        return result;
    }

    private void warn(NpcSource source, Throwable error) {
        logger.warning("Could not read NPCs from " + source.name() + ": " + error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : " (" + error.getMessage() + ")"));
    }
}
