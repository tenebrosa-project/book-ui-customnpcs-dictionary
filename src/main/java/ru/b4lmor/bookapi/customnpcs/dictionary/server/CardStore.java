package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.card.InfoModule;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.ConditionType;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreCondition;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreField;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Persistent card customizations of all entries, one JSON file per world:
 * {@code <world>/bookuicustomnpcsdictionary/lore.json}.
 * <pre>
 * { "1:zombie_boss": { "info": {...}, "background": {...}, "name_format": {...} } }
 * </pre>
 * Key = {@code tab:cloneId}, inner key = module id, value = that module's NBT written as JSON.
 * Readable and hand-editable while the server is stopped. A file in the first (Info-only) format is converted on load.
 */
public final class CardStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String[] LEGACY_FIELDS = {"location", "description", "lore"};

    private static Map<String, CompoundTag> data;
    private static Path file;

    private CardStore() {
    }

    /** @return module id -> module data of the entry, or null if nothing is stored. Do not modify the result. */
    public static synchronized CompoundTag get(String key) {
        ensureLoaded();
        return data.get(key);
    }

    /** Stores one module's data (or removes it when {@code empty}) and writes the file. */
    public static synchronized void putModule(String key, String moduleId, CompoundTag moduleData, boolean empty) {
        ensureLoaded();
        CompoundTag entry = data.computeIfAbsent(key, k -> new CompoundTag());
        if (empty) {
            entry.remove(moduleId);
        } else {
            entry.put(moduleId, moduleData);
        }
        if (entry.isEmpty()) {
            data.remove(key);
        }
        save();
    }

    /** Must be called when the server stops, otherwise a second world would see the first one's data. */
    public static synchronized void reset() {
        data = null;
        file = null;
    }

    // ------------------------------------------------------------------ io

    private static void ensureLoaded() {
        if (data != null) {
            return;
        }
        data = new HashMap<>();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        file = server.getWorldPath(LevelResource.ROOT)
                .resolve(BookUICustomNPCsDictionary.MODID).resolve("lore.json");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                if (e.getValue().isJsonObject()) {
                    data.put(e.getKey(), readEntry(e.getValue().getAsJsonObject()));
                }
            }
        } catch (Exception ex) {
            // Never overwrite a file we could not read: move it away first.
            BookUICustomNPCsDictionary.LOGGER.error("Could not read {}, keeping a backup", file, ex);
            try {
                Files.move(file, file.resolveSibling("lore.json.broken-" + System.currentTimeMillis()));
            } catch (IOException ignored) {
                // nothing else to do
            }
            data = new HashMap<>();
        }
    }

    private static void save() {
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("lore.json.tmp");
            JsonObject root = new JsonObject();
            for (Map.Entry<String, CompoundTag> e : new TreeMap<>(data).entrySet()) {
                root.add(e.getKey(), toJson(e.getValue()));
            }
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            BookUICustomNPCsDictionary.LOGGER.error("Could not save {}", file, ex);
        }
    }

    // ------------------------------------------------------------------ nbt <-> json

    private static JsonElement toJson(CompoundTag tag) {
        return new Dynamic<Tag>(NbtOps.INSTANCE, tag).convert(JsonOps.INSTANCE).getValue();
    }

    private static CompoundTag fromJson(JsonElement json) {
        Tag tag = new Dynamic<JsonElement>(JsonOps.INSTANCE, json).convert(NbtOps.INSTANCE).getValue();
        return tag instanceof CompoundTag compound ? compound : new CompoundTag();
    }

    private static CompoundTag readEntry(JsonObject obj) {
        boolean legacy = !obj.has(InfoModule.ID)
                && (obj.has(LEGACY_FIELDS[0]) || obj.has(LEGACY_FIELDS[1]) || obj.has(LEGACY_FIELDS[2]));
        if (!legacy) {
            return fromJson(obj);
        }
        CompoundTag entry = new CompoundTag();
        entry.put(InfoModule.ID, readLegacyInfo(obj).sanitized().toTag());
        return entry;
    }

    /** First version of the file: location / description / lore objects directly inside the entry. */
    private static LoreDef readLegacyInfo(JsonObject obj) {
        java.util.List<LoreField> fields = new java.util.ArrayList<>();
        for (String name : LEGACY_FIELDS) {
            JsonObject o = obj.has(name) && obj.get(name).isJsonObject() ? obj.getAsJsonObject(name) : new JsonObject();
            java.util.List<LoreCondition> conditions = new java.util.ArrayList<>();
            if (o.has("conditions") && o.get("conditions").isJsonArray()) {
                for (JsonElement el : o.getAsJsonArray("conditions")) {
                    if (!el.isJsonObject()) {
                        continue;
                    }
                    JsonObject co = el.getAsJsonObject();
                    try {
                        conditions.add(new LoreCondition(ConditionType.valueOf(string(co, "type")),
                                co.has("value") ? co.get("value").getAsInt() : 0, string(co, "text")));
                    } catch (IllegalArgumentException | UnsupportedOperationException ignored) {
                        // unknown condition type: skip it
                    }
                }
            }
            fields.add(new LoreField(string(o, "text"), string(o, "hint"), conditions));
        }
        return new LoreDef(fields);
    }

    private static String string(JsonObject o, String name) {
        return o.has(name) && o.get(name).isJsonPrimitive() ? o.get(name).getAsString() : "";
    }
}
