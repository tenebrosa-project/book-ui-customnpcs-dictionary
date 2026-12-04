package ru.b4lmor.bookapi.customnpcs.dictionary;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.api.event.NpcEvent;
import noppes.npcs.api.item.IItemStack;
import noppes.npcs.entity.EntityNPCInterface;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-side dictionary logic. A record becomes visible only after a player kills a matching
 * saved clone; each drop becomes visible only when that item is in the NPC's real drop roll.
 */
public final class DictionaryService {
    private DictionaryService() {
    }

    static void onNpcDied(NpcEvent.DiedEvent event) {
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

        boolean newNpc = false;
        Set<Item> newDrops = new LinkedHashSet<>();
        for (String key : keys) {
            newNpc |= markNpc(killer, key);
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
                if (markDrop(killer, key, stack.getItem())) {
                    newDrops.add(stack.getItem());
                }
            }
        }

        if (newNpc) {
            killer.sendSystemMessage(Component.empty()
                    .append(prefix())
                    .append(Component.translatable("bookuicustomnpcsdictionary.message.npc_unlocked", name)
                            .withStyle(ChatFormatting.GRAY)));
        }
        for (Item item : newDrops) {
            String itemName = new ItemStack(item).getDisplayName().getString();
            killer.sendSystemMessage(Component.empty()
                    .append(prefix())
                    .append(Component.translatable("bookuicustomnpcsdictionary.message.drop_unlocked",
                            name, itemName).withStyle(ChatFormatting.GRAY)));
        }

        if (newNpc || !newDrops.isEmpty()) {
            sync(killer);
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

    private static boolean markNpc(ServerPlayer player, String key) {
        return player.getData(DictionaryAttachments.DISCOVERED.get())
                .putIfAbsent(key, new HashSet<>()) == null;
    }

    private static boolean markDrop(ServerPlayer player, String key, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return player.getData(DictionaryAttachments.DISCOVERED.get())
                .computeIfAbsent(key, ignored -> new HashSet<>())
                .add(id);
    }

    public static void syncTabs(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new DictionaryTabsPayload(DictionaryConfig.tabs()));
    }

    public static void sync(ServerPlayer player) {
        Map<String, List<ResourceLocation>> copy = new HashMap<>();
        player.getData(DictionaryAttachments.DISCOVERED.get())
                .forEach((key, items) -> copy.put(key, new ArrayList<>(items)));
        PacketDistributor.sendToPlayer(player, new DictionarySyncPayload(copy));
    }
}
