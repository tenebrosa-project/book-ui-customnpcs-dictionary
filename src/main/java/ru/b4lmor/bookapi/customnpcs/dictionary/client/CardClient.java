package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.InfoView;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardEditDataPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardEntryPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardRequestPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardSavePayload;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client cache of the card customizations of dictionary entries. Everything here is what the SERVER decided this
 * player may see (e.g. locked Info fields arrive without text).
 */
public final class CardClient {
    private static final long MIN_REQUEST_INTERVAL_MS = 1_000L;

    /** @param views module id -> the view tag the server sent for that module */
    public record Entry(boolean canEdit, CompoundTag views) {
    }

    private static final Map<String, Entry> ENTRIES = new HashMap<>();
    private static final Map<String, Long> REQUESTED = new HashMap<>();

    private CardClient() {
    }

    /** @return the last received data of the entry, or null if nothing arrived yet. */
    public static Entry get(String key) {
        return ENTRIES.get(key);
    }

    /** @return the view of one module, or null if the entry has not arrived or the module has no data. */
    public static CompoundTag view(String key, String moduleId) {
        Entry entry = ENTRIES.get(key);
        if (entry == null || !entry.views().contains(moduleId, Tag.TAG_COMPOUND)) {
            return null;
        }
        return entry.views().getCompound(moduleId);
    }

    /** @return the Info fields the player may read; null while nothing has arrived, empty if none are set. */
    public static List<InfoView.View> infoViews(String key) {
        if (!ENTRIES.containsKey(key)) {
            return null;
        }
        CompoundTag view = view(key, InfoView.MODULE_ID);
        return view == null ? List.of() : InfoView.decode(view);
    }

    // ------------------------------------------------------------------ requests

    /** Asks the server for the current view of an entry (throttled). Info conditions are re-evaluated on every call. */
    public static void request(String key) {
        long now = System.currentTimeMillis();
        Long last = REQUESTED.get(key);
        if (last != null && now - last < MIN_REQUEST_INTERVAL_MS) {
            return;
        }
        REQUESTED.put(key, now);
        PacketDistributor.sendToServer(new CardRequestPayload(key, false));
    }

    /** Admin only: ask for the raw data of all modules; the server answers by opening the settings menu. */
    public static void requestEdit(String key) {
        PacketDistributor.sendToServer(new CardRequestPayload(key, true));
    }

    public static void save(String key, String moduleId, CompoundTag data) {
        PacketDistributor.sendToServer(new CardSavePayload(key, moduleId, data));
    }

    // ------------------------------------------------------------------ packets

    public static void onEntry(CardEntryPayload payload) {
        ENTRIES.put(payload.key(), new Entry(payload.canEdit(), payload.views()));
    }

    public static void onEditData(CardEditDataPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        DictionaryEntries.Entry entry = DictionaryEntries.find(DictionaryEntries.all(), payload.key());
        String name = entry == null ? payload.key() : entry.summary().name();
        mc.setScreen(new CardSettingsScreen(mc.screen, payload.key(), name, payload.modules()));
    }

    // ------------------------------------------------------------------ hooks used by the card renderer

    /** Applies every module's name format, in module order. */
    public static Component formatName(String key, Component name) {
        for (CardClientModule module : CardClientModules.all()) {
            CompoundTag view = view(key, module.id());
            if (view != null) {
                name = module.formatName(name, view);
            }
        }
        return name;
    }

    /** Lets every module paint behind the card content. */
    public static void renderBackground(String key, GuiGraphics g, int x, int y, int w, int h) {
        for (CardClientModule module : CardClientModules.all()) {
            CompoundTag view = view(key, module.id());
            if (view != null) {
                module.renderBackground(g, x, y, w, h, view);
            }
        }
    }

    public static void clear() {
        ENTRIES.clear();
        REQUESTED.clear();
        BackgroundClientModule.clearCache();
    }
}
