package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.api.event.NpcEvent;
import noppes.npcs.api.item.IItemStack;
import noppes.npcs.controllers.ServerCloneController;
import noppes.npcs.entity.EntityNPCInterface;
import ru.b4lmor.bookapi.customnpcs.dictionary.api.DictionaryDropUnlockedEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.config.DictionaryConfig;
import ru.b4lmor.bookapi.customnpcs.dictionary.item.DictionaryNoteItem;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.DictionarySyncPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.DictionaryTabsPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Server-side dictionary logic. A record becomes visible only after a player kills a matching
 * saved clone; each drop becomes visible only when that item is in the NPC's real drop roll.
 */
public final class DictionaryService {
    private DictionaryService() {
    }

    public static void onNpcDied(NpcEvent.DiedEvent event) {
        if (event.npc == null) {
            return;
        }
        Entity raw = event.npc.getMCEntity();
        if (!(raw instanceof EntityNPCInterface npc) || npc.level().isClientSide()) {
            return;
        }

        ServerPlayer killer = findKiller(event);
        if (killer == null) {
            return;
        }

        String name = npc.display.getName();
        if (name == null || name.isBlank()) {
            name = npc.getName().getString();
        }
        String title = npc.display.getTitle();
        float maxHealth = npc.stats.getMaxHealth();

        List<String> keys = DictionaryCloneIndex.resolve(name, title, maxHealth);
        if (keys.isEmpty()) {
            return;
        }

        boolean changed = false;
        boolean anyNewNpc = false;
        List<DictionaryDropUnlockedEvent> events = new ArrayList<>();
        for (String key : keys) {
            CategoryDef category = CategoryService.categoryOf(key);
            boolean categoryDoneBefore = category != null && CategoryService.isCategoryCompleted(killer, category);

            boolean mobWasKnown = isNpcKnown(killer, key);
            boolean mobFirstUnlock = markNpc(killer, key);
            addKill(killer, key);
            changed |= mobFirstUnlock;
            anyNewNpc |= mobFirstUnlock;

            if (mobFirstUnlock) {
                killer.sendSystemMessage(Component.empty()
                        .append(prefix())
                        .append(Component.translatable("bookuicustomnpcsdictionary.message.npc_unlocked", name)
                                .withStyle(ChatFormatting.GRAY)));
            }

            IItemStack[] dropped = event.droppedItems;
            if (dropped == null) {
                continue;
            }
            for (IItemStack drop : dropped) {
                if (drop == null || drop.isEmpty()) {
                    continue;
                }
                ItemStack stack = drop.getMCItemStack();
                if (stack.isEmpty()) {
                    continue;
                }
                if (!markDrop(killer, key, stack.getItem())) {
                    continue;
                }
                changed = true;

                boolean categoryCompleted = category != null && !categoryDoneBefore
                        && CategoryService.isCategoryCompleted(killer, category);
                float chance = dropChance(killer, key, stack);
                events.add(new DictionaryDropUnlockedEvent(killer, key, tabOf(key), cloneIdOf(key), name, title,
                        stack, chance, mobFirstUnlock && !mobWasKnown, categoryCompleted, category));
                killer.sendSystemMessage(Component.empty()
                        .append(prefix())
                        .append(Component.translatable("bookuicustomnpcsdictionary.message.drop_unlocked",
                                name, stack.getDisplayName().getString()).withStyle(ChatFormatting.GRAY)));
            }
        }

        if (changed) {
            sync(killer);
        }
        for (DictionaryDropUnlockedEvent dropEvent : events) {
            NeoForge.EVENT_BUS.post(dropEvent);
        }
    }

    private static Component prefix() {
        return Component.translatable("bookuicustomnpcsdictionary.message.prefix")
                .withStyle(ChatFormatting.GOLD)
                .append(" ");
    }

    private static ServerPlayer findKiller(NpcEvent.DiedEvent event) {
        DamageSource source = event.damageSource == null ? null : event.damageSource.getMCDamageSource();
        if (source != null) {
            Entity responsible = source.getEntity();
            if (responsible instanceof ServerPlayer player) {
                return player;
            }
            Entity direct = source.getDirectEntity();
            if (direct instanceof ServerPlayer player) {
                return player;
            }
        }

        if (event.damageSource != null) {
            IEntity trueSource = event.damageSource.getTrueSource();
            if (trueSource != null && trueSource.getMCEntity() instanceof ServerPlayer player) {
                return player;
            }
        }

        if (event.source != null && event.source.getMCEntity() instanceof ServerPlayer player) {
            return player;
        }
        return null;
    }

    private static boolean isNpcKnown(ServerPlayer player, String key) {
        return player.getData(DictionaryAttachments.DISCOVERED.get()).containsKey(key);
    }

    private static boolean markNpc(ServerPlayer player, String key) {
        return player.getData(DictionaryAttachments.DISCOVERED.get())
                .putIfAbsent(key, new HashSet<>()) == null;
    }

    private static void addKill(ServerPlayer player, String key) {
        player.getData(DictionaryAttachments.KILLS.get()).merge(key, 1, Integer::sum);
    }

    private static boolean markDrop(ServerPlayer player, String key, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return player.getData(DictionaryAttachments.DISCOVERED.get())
                .computeIfAbsent(key, ignored -> new HashSet<>())
                .add(id);
    }

    private static int tabOf(String key) {
        int sep = key.indexOf(':');
        if (sep <= 0) {
            return 0;
        }
        try {
            return Integer.parseInt(key.substring(0, sep));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String cloneIdOf(String key) {
        int sep = key.indexOf(':');
        return sep >= 0 && sep + 1 < key.length() ? key.substring(sep + 1) : key;
    }

    private static float dropChance(ServerPlayer player, String key, ItemStack stack) {
        List<DropDef> defs = configuredDrops(player, tabOf(key), cloneIdOf(key));
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (DropDef def : defs) {
            if (def.id().equals(id)) {
                return def.chance();
            }
        }
        return -1f;
    }

    public static void syncTabs(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new DictionaryTabsPayload(DictionaryConfig.tabs()));
    }

    public static void sync(ServerPlayer player) {
        Map<String, List<ResourceLocation>> copy = new HashMap<>();
        player.getData(DictionaryAttachments.DISCOVERED.get())
                .forEach((key, items) -> copy.put(key, new ArrayList<>(items)));
        PacketDistributor.sendToPlayer(player, new DictionarySyncPayload(copy));
        // Categories depend on what the player has discovered ("visible after a kill"), so they travel with it.
        CategoryService.sendTo(player);
    }

    /** Binds a dictionary note to the saved clone matching the targeted NPC (creative OP only). */
    public static boolean bindNote(ServerPlayer player, EntityNPCInterface npc, ItemStack stack) {
        String name = npc.display.getName();
        if (name == null || name.isBlank()) {
            name = npc.getName().getString();
        }
        String title = npc.display.getTitle();
        float maxHealth = npc.stats.getMaxHealth();

        List<DictionaryCloneIndex.Ref> refs = DictionaryCloneIndex.resolveRefs(name, title, maxHealth);
        if (refs.isEmpty()) {
            player.sendSystemMessage(Component.empty()
                    .append(prefix())
                    .append(Component.translatable("bookuicustomnpcsdictionary.message.note_not_found", name)
                            .withStyle(ChatFormatting.RED)));
            return false;
        }
        DictionaryCloneIndex.Ref ref = refs.get(0);
        CompoundTag renderTag = renderTag(ref.tab(), ref.id());
        DictionaryNoteItem.write(stack, ref.tab(), ref.id(), ref.name(), ref.title(), renderTag);
        player.sendSystemMessage(Component.empty()
                .append(prefix())
                .append(Component.translatable("bookuicustomnpcsdictionary.message.note_bound", ref.name())
                        .withStyle(ChatFormatting.GRAY)));
        return true;
    }

    /** Unlocks an NPC and all of its configured drops from a bound note. */
    public static void unlockFromNote(ServerPlayer player, int tab, String cloneId, String fallbackName) {
        String key = tab + ":" + cloneId;
        DictionaryCloneIndex.Ref ref = DictionaryCloneIndex.findByKey(key);
        String name = ref != null ? ref.name() : (fallbackName == null || fallbackName.isBlank() ? cloneId : fallbackName);

        boolean changed = markNpc(player, key);
        for (ResourceLocation dropId : configuredDropIds(player, tab, cloneId)) {
            if (player.getData(DictionaryAttachments.DISCOVERED.get())
                    .computeIfAbsent(key, ignored -> new HashSet<>())
                    .add(dropId)) {
                changed = true;
            }
        }

        if (changed) {
            sync(player);
        }
        player.sendSystemMessage(Component.empty()
                .append(prefix())
                .append(Component.translatable("bookuicustomnpcsdictionary.message.note_unlocked", name)
                        .withStyle(ChatFormatting.GRAY)));
    }

    /** Clone NBT without scripts/loot, enough to recreate the entity for the note tooltip. */
    private static CompoundTag renderTag(int tab, String cloneId) {
        ServerCloneController controller = ServerCloneController.Instance;
        if (controller == null) {
            return null;
        }
        CompoundTag tag = controller.getCloneData(null, cloneId, tab);
        if (tag == null) {
            return null;
        }
        CompoundTag copy = tag.copy();
        for (String key : new ArrayList<>(copy.getAllKeys())) {
            if (key.contains("Script")) {
                copy.remove(key);
            }
        }
        copy.remove("NpcInv");
        copy.remove("DropChance");
        return copy;
    }

    static List<ResourceLocation> configuredDropIds(ServerPlayer player, String key) {
        return configuredDropIds(player, tabOf(key), cloneIdOf(key));
    }

    private static List<ResourceLocation> configuredDropIds(ServerPlayer player, int tab, String cloneId) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (DropDef drop : configuredDrops(player, tab, cloneId)) {
            if (!ids.contains(drop.id())) {
                ids.add(drop.id());
            }
        }
        return ids;
    }

    private record DropDef(ResourceLocation id, float chance) {
    }

    private static List<DropDef> configuredDrops(ServerPlayer player, int tab, String cloneId) {
        ServerCloneController controller = ServerCloneController.Instance;
        if (controller == null) {
            return List.of();
        }
        CompoundTag tag = controller.getCloneData(null, cloneId, tab);
        if (tag == null) {
            return List.of();
        }
        Map<Integer, Float> chances = new HashMap<>();
        for (Tag entry : tag.getList("DropChance", Tag.TAG_COMPOUND)) {
            CompoundTag chanceTag = (CompoundTag) entry;
            chances.put(chanceTag.getInt("Slot"), chanceTag.getFloat("Integer"));
        }
        List<DropDef> drops = new ArrayList<>();
        for (Tag entry : tag.getList("NpcInv", Tag.TAG_COMPOUND)) {
            CompoundTag itemTag = (CompoundTag) entry;
            ItemStack stack = ItemStack.parseOptional(player.registryAccess(), itemTag);
            if (stack.isEmpty()) {
                continue;
            }
            int slot = itemTag.contains("Slot", Tag.TAG_BYTE) ? (itemTag.getByte("Slot") & 0xFF) : itemTag.getInt("Slot");
            float chance = Math.max(0f, Math.min(100f, chances.getOrDefault(slot, 100f)));
            drops.add(new DropDef(BuiltInRegistries.ITEM.getKey(stack.getItem()), chance));
        }
        return drops;
    }
}
