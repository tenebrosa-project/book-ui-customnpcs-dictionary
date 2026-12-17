package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CategoriesPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CategoryActionPayload;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of the bestiary categories: sends each player the categories they may see and applies admin edits.
 * Every edit is re-validated here; clients only ask.
 */
public final class CategoryService {
    private CategoryService() {
    }

    // ------------------------------------------------------------------ sending

    /** Sends the categories this player may see. Called from {@code DictionaryService.sync}. */
    public static void sendTo(ServerPlayer player) {
        boolean admin = CardService.canEdit(player);
        var discovered = player.getData(DictionaryAttachments.DISCOVERED.get());
        var all = CategoryStore.all();

        ListTag visible = new ListTag();
        for (CategoryDef def : all) {
            boolean show = admin || CategoryDef.ALWAYS.equals(def.visibility());
            if (!show) {
                // "after kill": visible once any mob of the category is in the player's dictionary
                for (CategoryDef.Node node : def.nodes()) {
                    if (discovered.containsKey(node.key())) {
                        show = true;
                        break;
                    }
                }
            }
            if (show) {
                visible.add(def.toTag());
            }
        }
        CompoundTag data = new CompoundTag();
        data.put("list", visible);
        PacketDistributor.sendToPlayer(player, new CategoriesPayload(admin, all.isEmpty(), data));
    }

    private static void broadcast(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            sendTo(p);
        }
    }

    /** The category that contains this mob, or null. */
    public static synchronized CategoryDef categoryOf(String mobKey) {
        for (CategoryDef cat : CategoryStore.all()) {
            if (cat.hasNode(mobKey)) {
                return cat;
            }
        }
        return null;
    }

    /**
     * True when the category has at least one mob and the player has fully unlocked every mob and every
     * configured drop in that category.
     */
    public static boolean isCategoryCompleted(ServerPlayer player, CategoryDef category) {
        List<CategoryDef.Node> nodes = category.nodes();
        if (nodes.isEmpty()) {
            return false;
        }
        var discovered = player.getData(DictionaryAttachments.DISCOVERED.get());
        for (CategoryDef.Node node : nodes) {
            Set<ResourceLocation> drops = discovered.get(node.key());
            if (drops == null) {
                return false;
            }
            List<ResourceLocation> configured = DictionaryService.configuredDropIds(player, node.key());
            if (!drops.containsAll(configured)) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ admin actions

    public static void onAction(ServerPlayer player, CategoryActionPayload payload) {
        if (!CardService.canEdit(player)) {
            message(player, "bookuicustomnpcsdictionary.message.lore_denied", ChatFormatting.RED);
            return;
        }
        CompoundTag a = payload.args();
        boolean changed = switch (payload.action()) {
            case "create" -> create(a);
            case "update" -> update(a);
            case "delete" -> delete(a.getString("id"));
            case "assign" -> assign(a.getString("mob"), a.getString("id"));
            case "move" -> {
                CategoryDef def = CategoryStore.find(a.getString("id"));
                yield def != null && def.moveNode(a.getString("mob"), a.getInt("x"), a.getInt("y"));
            }
            case "link" -> {
                CategoryDef def = CategoryStore.find(a.getString("id"));
                if (def == null) {
                    yield false;
                }
                def.toggleEdge(a.getString("a"), a.getString("b"));
                yield true;
            }
            default -> false;
        };
        // Even a rejected edit is answered with the real state, so the client drops its local guess.
        if (changed) {
            CategoryStore.save();
        }
        broadcast(player.server);
    }

    private static boolean validMob(String key) {
        return key != null && !key.isEmpty() && DictionaryCloneIndex.findByKey(key) != null;
    }

    private static boolean create(CompoundTag a) {
        String id = UUID.randomUUID().toString().substring(0, 8);
        CategoryDef def = CategoryDef.create(id, CategoryDef.cleanName(a.getString("name")));
        applySettings(def, a);
        CategoryStore.add(def);
        String mob = a.getString("mob");
        if (validMob(mob)) {
            assign(mob, id);
        }
        return true;
    }

    private static boolean update(CompoundTag a) {
        CategoryDef def = CategoryStore.find(a.getString("id"));
        if (def == null) {
            return false;
        }
        applySettings(def, a);
        return true;
    }

    /** Applies only the settings present in {@code a}; everything is sanitized. */
    private static void applySettings(CategoryDef def, CompoundTag a) {
        if (a.contains("name")) {
            def.setName(a.getString("name"));
        }
        if (a.contains("icon")) {
            CompoundTag icon = a.getCompound("icon");
            String type = icon.getString("type");
            String value = icon.getString("value");
            if (CategoryDef.ICON_MOB.equals(type) && validMob(value)) {
                def.setIcon(CategoryDef.ICON_MOB, value);
            } else if (CategoryDef.ICON_ITEM.equals(type) && CategoryDef.validItemId(value)
                    && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(value))) {
                def.setIcon(CategoryDef.ICON_ITEM, value);
            }
        }
        if (a.contains("visibility")) {
            def.setVisibility(a.getString("visibility"));
        }
        if (a.contains("parallax")) {
            def.setParallax(a.getBoolean("parallax"));
        }
        if (a.contains("background")) {
            def.setBackground(a.getCompound("background"));
        }
        if (a.contains("links")) {
            def.setLinks(a.getCompound("links"));
        }
    }

    private static boolean delete(String id) {
        if (CategoryStore.find(id) == null) {
            return false;
        }
        CategoryStore.remove(id);
        return true;
    }

    /** Moves a mob into a category (blank id = out of every category). A new card lands in the free top-left spot. */
    private static boolean assign(String mob, String categoryId) {
        if (!validMob(mob)) {
            return false;
        }
        CategoryDef target = categoryId.isEmpty() ? null : CategoryStore.find(categoryId);
        if (target != null && target.hasNode(mob)) {
            // Already there: keep its position and links, picking the current category must not reset them.
            return true;
        }
        if (target == null && categoryId.isEmpty()) {
            boolean anywhere = false;
            for (CategoryDef def : CategoryStore.all()) {
                if (def.hasNode(mob)) {
                    anywhere = true;
                    break;
                }
            }
            if (!anywhere) {
                return true;
            }
        } else if (target == null) {
            return false; // unknown category id: nothing to assign, and do not silently unassign
        }
        for (CategoryDef def : CategoryStore.all()) {
            def.removeNode(mob);
        }
        if (target != null) {
            target.addNode(mob);
        }
        return true;
    }

    private static void message(ServerPlayer player, String key, ChatFormatting color) {
        player.sendSystemMessage(Component.translatable("bookuicustomnpcsdictionary.message.prefix")
                .withStyle(ChatFormatting.GOLD).append(" ")
                .append(Component.translatable(key).withStyle(color)));
    }
}
