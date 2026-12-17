package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

@EventBusSubscriber(modid = BookUICustomNPCsDictionary.MODID, value = Dist.CLIENT)
public final class DictionaryClientEvents {
    private DictionaryClientEvents() {
    }

    /**
     * {@link AbstractContainerScreen#mouseDragged} handles slot dragging and returns true for every drag, so a
     * panel hosted in an inventory screen never sees {@code mouseDragged}. Forward the event to the open panel
     * first and consume it when the panel used it (card drag in the layout mode, scrollbars, text selection).
     */
    @SubscribeEvent
    static void onMouseDragged(ScreenEvent.MouseDragged.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?>)) {
            return; // other screens forward drags to their children themselves
        }
        DictionaryPanel panel = DictionaryPanel.activeOn(event.getScreen());
        if (panel != null && panel.mouseDragged(event.getMouseX(), event.getMouseY(), event.getMouseButton(),
                event.getDragX(), event.getDragY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DictionaryPanel.clearActive();
        DictionaryClientData.clear();
        DictionaryClientTabs.clear();
        DictionaryMobLooks.clear();
        CardClient.clear();
        CategoryClient.clear();
    }
}
