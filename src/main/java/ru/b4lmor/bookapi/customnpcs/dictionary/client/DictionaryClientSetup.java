package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.item.DictionaryNoteItem.DictionaryNoteTooltipComponent;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID, value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class DictionaryClientSetup {
    private DictionaryClientSetup() {
    }

    @SubscribeEvent
    static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(DictionaryNoteTooltipComponent.class, DictionaryNoteClientTooltip::new);
    }
}
