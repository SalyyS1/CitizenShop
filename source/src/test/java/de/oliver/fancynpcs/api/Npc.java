package de.oliver.fancynpcs.api;

/** Test double: FancyNpcs declares Npc as an abstract class with getData(). */
public abstract class Npc {
    private final NpcData data;

    protected Npc(NpcData data) {
        this.data = data;
    }

    public NpcData getData() {
        return data;
    }
}
