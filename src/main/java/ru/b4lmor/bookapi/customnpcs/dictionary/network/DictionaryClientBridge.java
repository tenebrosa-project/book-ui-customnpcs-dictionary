package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

/**
 * Keeps the common dictionary code free of hard client references. The method body is only executed
 * on the physical client when a sync payload arrives.
 */
public final class DictionaryClientBridge {
    private DictionaryClientBridge() {
    }

    public static void apply(Map<String, List<ResourceLocation>> data) {
        ru.b4lmor.bookapi.customnpcs.dictionary.client.DictionaryClientData.set(data);
    }
}
