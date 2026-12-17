package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CategoriesPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CategoryActionPayload;

import java.util.ArrayList;
import java.util.List;

/** Client cache of the categories THIS player may see, plus the admin edit actions. */
public final class CategoryClient {
    private static List<CategoryDef> categories = List.of();
    private static boolean admin;
    private static boolean serverHasNone = true;
    private static boolean loaded;

    /** Id of the category whose layout (card positions and links) is being edited in the panel, or null. */
    public static String layoutEdit;

    private CategoryClient() {
    }

    public static void onCategories(CategoriesPayload payload) {
        List<CategoryDef> list = new ArrayList<>();
        for (Tag t : payload.data().getList("list", Tag.TAG_COMPOUND)) {
            list.add(CategoryDef.fromTag((CompoundTag) t));
        }
        categories = List.copyOf(list);
        admin = payload.admin();
        serverHasNone = payload.empty();
        loaded = true;
        if (layoutEdit != null && find(layoutEdit) == null) {
            layoutEdit = null;
        }
    }

    public static List<CategoryDef> all() {
        return categories;
    }

    public static boolean admin() {
        return admin;
    }

    /** True until the server has any category (or before the first packet): the panel then shows the plain mob list. */
    public static boolean legacyGrid() {
        return serverHasNone;
    }

    public static boolean loaded() {
        return loaded;
    }

    public static CategoryDef find(String id) {
        if (id == null) {
            return null;
        }
        for (CategoryDef def : categories) {
            if (def.id().equals(id)) {
                return def;
            }
        }
        return null;
    }

    /** @return the (visible) category the mob belongs to, or null. */
    public static CategoryDef categoryOf(String mobKey) {
        for (CategoryDef def : categories) {
            if (def.hasNode(mobKey)) {
                return def;
            }
        }
        return null;
    }

    /** Sends an admin edit (create / update / delete / assign / move / link); the server answers with fresh data. */
    public static void send(String action, CompoundTag args) {
        PacketDistributor.sendToServer(new CategoryActionPayload(action, args));
    }

    public static void clear() {
        categories = List.of();
        admin = false;
        serverHasNone = true;
        loaded = false;
        layoutEdit = null;
    }
}
