package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID)
public final class DictionaryNetwork {
    private DictionaryNetwork() {
    }

    @SubscribeEvent
    static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(
                        DictionarySyncPayload.TYPE,
                        DictionarySyncPayload.CODEC,
                        DictionarySyncPayload::handle)
                .playToClient(
                        DictionaryTabsPayload.TYPE,
                        DictionaryTabsPayload.CODEC,
                        DictionaryTabsPayload::handle);
    }
}
