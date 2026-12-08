package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import ru.b4lmor.bookapi.customnpcs.dictionary.config.DictionaryConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import noppes.npcs.controllers.ServerCloneController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Resolves a live CustomNPCs NPC to the saved clone key ({@code tab:id}) used by the dictionary.
 * <p>
 * Spawned clones do not keep the source tab/file in their NBT, so the only reliable way is to match
 * the live display data (name, title, max health) against the clone files. The result is cached and
 * refreshed when the clone controller reports a save or after a short TTL.
 */
public final class DictionaryCloneIndex {
    private static final long TTL_MS = 30_000L;

    public record Ref(int tab, String id, String name, String title, int maxHealth) {
        public String key() {
            return tab + ":" + id;
        }
    }

    private static List<Ref> cache = List.of();
    private static long cacheStamp = Long.MIN_VALUE;
    private static long cacheAt;

    private DictionaryCloneIndex() {
    }

    public static synchronized List<String> resolve(String name, String title, float maxHealth) {
        List<String> keys = new ArrayList<>();
        for (Ref ref : resolveRefs(name, title, maxHealth)) {
            keys.add(ref.key());
        }
        return keys;
    }

    public static synchronized List<Ref> resolveRefs(String name, String title, float maxHealth) {
        refresh();
        String wantedName = normalize(name);
        if (wantedName.isEmpty()) {
            return List.of();
        }

        List<Ref> byName = new ArrayList<>();
        for (Ref ref : cache) {
            if (normalize(ref.name()).equals(wantedName)) {
                byName.add(ref);
            }
        }
        if (byName.isEmpty()) {
            return List.of();
        }

        String wantedTitle = normalize(title);
        int wantedHealth = Math.round(maxHealth);
        List<Ref> exact = new ArrayList<>();
        for (Ref ref : byName) {
            boolean titleMatches = wantedTitle.isEmpty() || normalize(ref.title()).equals(wantedTitle);
            boolean healthMatches = ref.maxHealth() <= 0 || ref.maxHealth() == wantedHealth;
            if (titleMatches && healthMatches) {
                exact.add(ref);
            }
        }

        return List.copyOf(exact.isEmpty() ? byName : exact);
    }

    public static synchronized Ref findByKey(String key) {
        refresh();
        for (Ref ref : cache) {
            if (ref.key().equals(key)) {
                return ref;
            }
        }
        return null;
    }

    private static void refresh() {
        ServerCloneController controller = ServerCloneController.Instance;
        if (controller == null) {
            cache = List.of();
            return;
        }

        long now = System.currentTimeMillis();
        int[] tabs = DictionaryConfig.tabs();
        long stamp = controller.lastLoaded * 31L + Arrays.hashCode(tabs);
        if (stamp == cacheStamp && now - cacheAt < TTL_MS) {
            return;
        }

        List<Ref> refs = new ArrayList<>();
        for (int tab : tabs) {
            for (String id : controller.getClones(tab)) {
                CompoundTag tag = controller.getCloneData(null, id, tab);
                if (tag == null) {
                    continue;
                }
                String name = tag.contains("Name", Tag.TAG_STRING) ? tag.getString("Name") : id;
                String title = tag.contains("Title", Tag.TAG_STRING) ? tag.getString("Title") : "";
                int maxHealth = tag.getInt("MaxHealth");
                refs.add(new Ref(tab, id, name, title, maxHealth));
            }
        }

        cache = List.copyOf(refs);
        cacheStamp = stamp;
        cacheAt = now;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
