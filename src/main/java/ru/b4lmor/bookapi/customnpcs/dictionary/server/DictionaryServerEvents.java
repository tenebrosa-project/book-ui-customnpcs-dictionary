package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID)
public final class DictionaryServerEvents {
    private DictionaryServerEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DictionaryService.syncTabs(player);
            DictionaryService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DictionaryService.sync(player);
        }
    }
}
