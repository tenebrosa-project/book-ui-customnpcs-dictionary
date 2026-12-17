package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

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
                        DictionaryTabsPayload::handle)
                .playToServer(
                        CardRequestPayload.TYPE,
                        CardRequestPayload.CODEC,
                        CardRequestPayload::handle)
                .playToServer(
                        CardSavePayload.TYPE,
                        CardSavePayload.CODEC,
                        CardSavePayload::handle)
                .playToClient(
                        CardEntryPayload.TYPE,
                        CardEntryPayload.CODEC,
                        CardEntryPayload::handle)
                .playToClient(
                        CardEditDataPayload.TYPE,
                        CardEditDataPayload.CODEC,
                        CardEditDataPayload::handle)
                .playToClient(
                        CategoriesPayload.TYPE,
                        CategoriesPayload.CODEC,
                        CategoriesPayload::handle)
                .playToServer(
                        CategoryActionPayload.TYPE,
                        CategoryActionPayload.CODEC,
                        CategoryActionPayload::handle);
    }
}
