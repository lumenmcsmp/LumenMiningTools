package dev.lumenmc.miningtools.logic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.util.LinkedHashMap;
import java.util.Map;

/** Per-player hammer state (on/off and radius), saved as JSON next to the world. No Minecraft types, so it is unit-tested. */
public final class PlayerSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Entry {
        public boolean active;
        public int radius;

        public Entry() {
        }

        public Entry(boolean active, int radius) {
            this.active = active;
            this.radius = radius;
        }
    }

    private Map<String, Entry> players = new LinkedHashMap<>();

    /** The player's entry; a new one starts with the given defaults. */
    public Entry get(String uuid, boolean defaultActive, int defaultRadius) {
        return players.computeIfAbsent(uuid, k -> new Entry(defaultActive, defaultRadius));
    }

    /** Keeps every saved radius within 0..maxRadius (after the config lowered the maximum). */
    public void clampRadii(int maxRadius) {
        for (Entry e : players.values()) e.radius = Math.max(0, Math.min(maxRadius, e.radius));
    }

    public String toJson() {
        return GSON.toJson(players);
    }

    /** Parses JSON; blank gives an empty store. Throws on malformed JSON. */
    public static PlayerSettings fromJson(String json) {
        PlayerSettings s = new PlayerSettings();
        if (json == null || json.isBlank()) return s;
        Map<String, Entry> read = GSON.fromJson(json, new TypeToken<LinkedHashMap<String, Entry>>() { }.getType());
        if (read != null) s.players = read;
        return s;
    }
}
