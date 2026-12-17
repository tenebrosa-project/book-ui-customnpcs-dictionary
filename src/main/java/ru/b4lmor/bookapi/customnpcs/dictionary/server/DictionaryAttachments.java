package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Per-player dictionary progress.
 * <p>
 * Key is {@code tab:cloneId}. A key being present means that the NPC itself is discovered. The set
 * contains only the drop items that have actually dropped for this player. Keeping the entry even
 * with an empty set is intentional: it separates "NPC known, no drops seen yet" from "NPC unknown".
 */
public final class DictionaryAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, BookUICustomNPCsDictionary.MODID);

    public static final Supplier<AttachmentType<Map<String, Set<ResourceLocation>>>> DISCOVERED =
            ATTACHMENTS.register("dictionary_discovered", () ->
                    AttachmentType.<Map<String, Set<ResourceLocation>>>builder(() -> new HashMap<>())
                            .serialize(mapCodec(setCodec(ResourceLocation.CODEC)))
                            .copyOnDeath()
                            .build());

    /** Per-player kill counter of every dictionary entry (key {@code tab:cloneId}); feeds the KILLS lore condition. */
    public static final Supplier<AttachmentType<Map<String, Integer>>> KILLS =
            ATTACHMENTS.register("dictionary_kills", () ->
                    AttachmentType.<Map<String, Integer>>builder(() -> new HashMap<>())
                            .serialize(mapCodec(Codec.INT))
                            .copyOnDeath()
                            .build());

    private DictionaryAttachments() {
    }

    private static <T> Codec<Set<T>> setCodec(Codec<T> element) {
        return element.listOf().xmap(HashSet::new, ArrayList::new);
    }

    private static <V> Codec<Map<String, V>> mapCodec(Codec<V> value) {
        return Codec.unboundedMap(Codec.STRING, value).xmap(HashMap::new, map -> map);
    }
}
