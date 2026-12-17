package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID)
public final class LoreServerEvents {
    private LoreServerEvents() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CardStore.reset();
        CategoryStore.reset();
    }
}
