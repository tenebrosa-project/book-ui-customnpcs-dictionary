package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID, value = Dist.CLIENT)
public final class DictionaryClientEvents {
    private DictionaryClientEvents() {
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DictionaryClientData.clear();
        DictionaryClientTabs.clear();
        DictionaryMobLooks.clear();
    }
}
