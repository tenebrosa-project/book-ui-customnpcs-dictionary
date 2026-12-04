package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Client-side mirror of the player's dictionary progress, kept in sync by the server payload.
 */
public final class DictionaryClientData {
    private static volatile Map<String, Set<ResourceLocation>> discovered = Map.of();

    private DictionaryClientData() {
    }

    public static void set(Map<String, List<ResourceLocation>> data) {
        Map<String, Set<ResourceLocation>> copy = new HashMap<>();
        data.forEach((key, items) -> copy.put(key, Set.copyOf(items)));
        discovered = Map.copyOf(copy);
    }

    public static void clear() {
        discovered = Map.of();
    }

    public static boolean isNpcKnown(String key) {
        return discovered.containsKey(key);
    }

    public static boolean isDropKnown(String key, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return discovered.getOrDefault(key, Set.of())
                .contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}
