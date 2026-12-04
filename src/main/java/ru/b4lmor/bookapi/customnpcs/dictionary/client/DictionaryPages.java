package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import ru.b4lmor.bookapi.api.client.RegisterInventoryPagesEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID, value = Dist.CLIENT)
public final class DictionaryPages {
    private DictionaryPages() {
    }

    @SubscribeEvent
    static void onRegisterPages(RegisterInventoryPagesEvent event) {
        event.register(new DictionaryPage());
    }
}
