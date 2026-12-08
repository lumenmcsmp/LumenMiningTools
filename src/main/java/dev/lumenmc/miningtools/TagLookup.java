package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.IdList;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/** Turns the #tags of a config list into TagKeys. A malformed tag id is logged and ignored instead of crashing. */
final class TagLookup<T> {
    private final Map<String, TagKey<T>> tags = new HashMap<>();

    TagLookup(IdList list, ResourceKey<? extends Registry<T>> registry) {
        for (String t : list.tagIds()) {
            Identifier id = Identifier.tryParse(t);
            if (id == null) LumenMiningTools.LOGGER.warn("Ignoring invalid tag id '#{}' in the config", t);
            else tags.put(t, TagKey.create(registry, id));
        }
    }

    /** True when the tag id is valid and {@code test} accepts its TagKey. */
    Predicate<String> in(Predicate<TagKey<T>> test) {
        return t -> {
            TagKey<T> key = tags.get(t);
            return key != null && test.test(key);
        };
    }
}
