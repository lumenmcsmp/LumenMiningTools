package dev.lumenmc.miningtools.logic;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** A config list of ids ("minecraft:obsidian") and tags ("#minecraft:logs"). No Minecraft types, so it is unit-tested. */
public final class IdList {
    private final Set<String> ids = new HashSet<>();
    private final Set<String> tags = new HashSet<>();

    public IdList(List<String> entries) {
        if (entries == null) return;
        for (String raw : entries) {
            if (raw == null) continue;
            String e = raw.trim();
            if (e.isEmpty()) continue;
            if (e.startsWith("#")) tags.add(withNamespace(e.substring(1)));
            else ids.add(withNamespace(e));
        }
    }

    private static String withNamespace(String id) {
        return id.indexOf(':') >= 0 ? id : "minecraft:" + id;
    }

    /** @param id full id of the block or item; @param inTag true when it belongs to the given tag id */
    public boolean matches(String id, Predicate<String> inTag) {
        if (ids.contains(id)) return true;
        for (String t : tags) if (inTag.test(t)) return true;
        return false;
    }

    public boolean isEmpty() {
        return ids.isEmpty() && tags.isEmpty();
    }

    public Set<String> tagIds() {
        return tags;
    }
}
