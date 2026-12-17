package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import ru.b4lmor.customnpcs.npcsync.client.ClientCloneCache;
import ru.b4lmor.customnpcs.npcsync.data.CloneSummary;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Loads the saved clones of the server-configured tabs from the sync addon and exposes them as
 * dictionary entries.
 */
public final class DictionaryEntries {

    public record Entry(int tab, CloneSummary summary) {
        public String key() {
            return tab + ":" + summary.id();
        }

        public boolean known() {
            return DictionaryClientData.isNpcKnown(key());
        }
    }

    private static long lastRequestAt;
    private static long firstRequestAt;

    private DictionaryEntries() {
    }

    /**
     * Checksum sync is cheap and returns the full batch (summaries + render models). A small guard
     * keeps panel resize/reinit from sending several requests at once.
     */
    public static void requestIfStale() {
        long now = System.currentTimeMillis();
        if (firstRequestAt == 0L) {
            firstRequestAt = now;
        }
        if (now - lastRequestAt < 2_000L) {
            return;
        }
        lastRequestAt = now;
        for (int tab : DictionaryClientTabs.get()) {
            ClientCloneCache.requestSync(tab);
        }
    }

    public static boolean isLoading() {
        // Tabs can be disabled in the sync addon's server config. That keeps list(tab) null forever,
        // so stop claiming "loading" after a short grace period and show the empty state instead.
        for (int tab : DictionaryClientTabs.get()) {
            if (ClientCloneCache.list(tab) != null) {
                return false;
            }
        }
        return firstRequestAt != 0L && System.currentTimeMillis() - firstRequestAt < 8_000L;
    }

    public static List<Entry> all() {
        List<Entry> entries = new ArrayList<>();
        for (int tab : DictionaryClientTabs.get()) {
            List<CloneSummary> clones = ClientCloneCache.list(tab);
            if (clones == null) {
                continue;
            }
            for (CloneSummary summary : clones) {
                entries.add(new Entry(tab, summary));
            }
        }
        entries.sort(Comparator.comparing((Entry entry) -> !entry.known())
                .thenComparingInt(Entry::tab)
                .thenComparing(entry -> entry.summary().name(), String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    public static List<Entry> filter(List<Entry> entries, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.isEmpty()) {
            return entries;
        }
        List<Entry> result = new ArrayList<>();
        for (Entry entry : entries) {
            // Unknown entries are never matched by text: their names must stay hidden.
            if (entry.known() && entry.summary().name().toLowerCase(java.util.Locale.ROOT).contains(q)) {
                result.add(entry);
            }
        }
        return result;
    }

    public static Entry find(List<Entry> entries, String key) {
        for (Entry entry : entries) {
            if (Objects.equals(entry.key(), key)) {
                return entry;
            }
        }
        return null;
    }

    public static int knownCount(List<Entry> entries) {
        int known = 0;
        for (Entry entry : entries) {
            if (entry.known()) {
                known++;
            }
        }
        return known;
    }

    /** Distinct configured drop items for the entry. */
    public static List<ItemStack> configuredDrops(Entry entry) {
        List<ItemStack> drops = new ArrayList<>();
        Set<ResourceLocation> seen = new LinkedHashSet<>();
        for (CloneSummary.Drop drop : entry.summary().drops()) {
            ItemStack stack = drop.stack();
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (seen.add(id)) {
                drops.add(stack);
            }
        }
        return drops;
    }

    public static int totalDropCount(Entry entry) {
        return configuredDrops(entry).size();
    }

    public static int knownDropCount(Entry entry) {
        int known = 0;
        for (ItemStack stack : configuredDrops(entry)) {
            if (DictionaryClientData.isDropKnown(entry.key(), stack)) {
                known++;
            }
        }
        return known;
    }
}
