package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import ru.b4lmor.bookapi.customnpcs.dictionary.card.CardModule;
import ru.b4lmor.bookapi.customnpcs.dictionary.card.CardModules;
import ru.b4lmor.bookapi.customnpcs.dictionary.config.DictionaryConfig;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardEditDataPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardEntryPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardRequestPayload;
import ru.b4lmor.bookapi.customnpcs.dictionary.network.CardSavePayload;

/**
 * Server side of the card customizations. The framework part: permissions, key validation, storage, and fan-out.
 * What the data means is decided by the {@link CardModule}s.
 */
public final class CardService {
    private CardService() {
    }

    public static boolean canEdit(ServerPlayer player) {
        return player.hasPermissions(DictionaryConfig.editPermissionLevel());
    }

    /** Only keys of real saved clones from the configured tabs are accepted from clients. */
    private static boolean validKey(String key) {
        return key != null && DictionaryCloneIndex.findByKey(key) != null;
    }

    public static void onRequest(ServerPlayer player, CardRequestPayload request) {
        String key = request.key();
        if (!validKey(key)) {
            return;
        }
        if (request.forEdit()) {
            if (!canEdit(player)) {
                message(player, "bookuicustomnpcsdictionary.message.lore_denied", ChatFormatting.RED);
                return;
            }
            CompoundTag stored = CardStore.get(key);
            PacketDistributor.sendToPlayer(player, new CardEditDataPayload(key, stored == null ? new CompoundTag() : stored.copy()));
            return;
        }
        sendEntry(player, key);
    }

    public static void onSave(ServerPlayer player, CardSavePayload payload) {
        if (!canEdit(player)) {
            message(player, "bookuicustomnpcsdictionary.message.lore_denied", ChatFormatting.RED);
            return;
        }
        String key = payload.key();
        CardModule module = CardModules.find(payload.module());
        if (module == null || !validKey(key)) {
            message(player, "bookuicustomnpcsdictionary.message.lore_unknown", ChatFormatting.RED);
            return;
        }
        CompoundTag data = module.sanitize(payload.data());
        CardStore.putModule(key, module.id(), data, module.isEmpty(data));
        message(player, "bookuicustomnpcsdictionary.message.lore_saved", ChatFormatting.GRAY);
        module.afterSave(player, data);

        // Everyone who has the entry open (or opens it later) must see the change.
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            sendEntry(other, key);
        }
    }

    /** Sends what {@code player} is allowed to see of the entry: one view tag per module that has stored data. */
    public static void sendEntry(ServerPlayer player, String key) {
        boolean admin = canEdit(player);
        boolean known = player.getData(DictionaryAttachments.DISCOVERED.get()).containsKey(key);
        CompoundTag views = new CompoundTag();

        CompoundTag stored = CardStore.get(key);
        if (stored != null && (known || admin)) {
            for (CardModule module : CardModules.all()) {
                if (!stored.contains(module.id(), Tag.TAG_COMPOUND)) {
                    continue;
                }
                CompoundTag view = module.view(player, key, stored.getCompound(module.id()), admin);
                if (view != null) {
                    views.put(module.id(), view);
                }
            }
        }
        PacketDistributor.sendToPlayer(player, new CardEntryPayload(key, admin, views));
    }

    // ------------------------------------------------------------------ chat helpers (also used by modules)

    public static void warn(ServerPlayer player, String key, Object arg) {
        player.sendSystemMessage(prefix().append(Component.translatable(key, arg).withStyle(ChatFormatting.GOLD)));
    }

    private static void message(ServerPlayer player, String key, ChatFormatting color) {
        player.sendSystemMessage(prefix().append(Component.translatable(key).withStyle(color)));
    }

    private static MutableComponent prefix() {
        return Component.translatable("bookuicustomnpcsdictionary.message.prefix")
                .withStyle(ChatFormatting.GOLD)
                .append(" ");
    }
}
