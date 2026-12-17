package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * All categories of the world, in display order: {@code <world>/bookuicustomnpcsdictionary/categories.json}
 * ({@code {"categories":[ {def}, ... ]}}). {@link CategoryDef}s are mutable: change one, then call {@link #save()}.
 */
public final class CategoryStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static List<CategoryDef> data;
    private static Path file;

    private CategoryStore() {
    }

    public static synchronized List<CategoryDef> all() {
        ensureLoaded();
        return new ArrayList<>(data);
    }

    public static synchronized CategoryDef find(String id) {
        ensureLoaded();
        for (CategoryDef d : data) {
            if (d.id().equals(id)) {
                return d;
            }
        }
        return null;
    }

    public static synchronized void add(CategoryDef def) {
        ensureLoaded();
        data.add(def);
        save();
    }

    public static synchronized void remove(String id) {
        ensureLoaded();
        data.removeIf(d -> d.id().equals(id));
        save();
    }

    /** Writes the file; call after changing a {@link CategoryDef} obtained from {@link #find}. */
    public static synchronized void save() {
        if (file == null || data == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("categories.json.tmp");
            ListTag list = new ListTag();
            for (CategoryDef d : data) {
                list.add(d.toTag());
            }
            CompoundTag root = new CompoundTag();
            root.put("categories", list);
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(new Dynamic<Tag>(NbtOps.INSTANCE, root).convert(JsonOps.INSTANCE).getValue(), writer);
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

    /** Must be called when the server stops, otherwise a second world would see the first one's categories. */
    public static synchronized void reset() {
        data = null;
        file = null;
    }

    private static void ensureLoaded() {
        if (data != null) {
            return;
        }
        data = new ArrayList<>();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        file = server.getWorldPath(LevelResource.ROOT)
                .resolve(BookUICustomNPCsDictionary.MODID).resolve("categories.json");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            Tag parsed = new Dynamic<JsonElement>(JsonOps.INSTANCE, root).convert(NbtOps.INSTANCE).getValue();
            if (parsed instanceof CompoundTag compound) {
                for (Tag t : compound.getList("categories", Tag.TAG_COMPOUND)) {
                    CategoryDef def = CategoryDef.fromTag((CompoundTag) t);
                    if (!def.id().isEmpty()) {
                        data.add(def);
                    }
                }
            }
        } catch (Exception ex) {
            // Never overwrite a file we could not read: move it away first.
            BookUICustomNPCsDictionary.LOGGER.error("Could not read {}, keeping a backup", file, ex);
            try {
                Files.move(file, file.resolveSibling("categories.json.broken-" + System.currentTimeMillis()));
            } catch (IOException ignored) {
                // nothing else to do
            }
            data = new ArrayList<>();
        }
    }
}
