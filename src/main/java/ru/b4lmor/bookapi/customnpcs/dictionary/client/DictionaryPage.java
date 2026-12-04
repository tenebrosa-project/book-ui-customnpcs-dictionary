package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ru.b4lmor.bookapi.api.client.InventoryPage;
import ru.b4lmor.bookapi.api.client.PageIcon;
import ru.b4lmor.bookapi.api.client.PageKind;
import ru.b4lmor.bookapi.api.client.PagePanel;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

public final class DictionaryPage implements InventoryPage {
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(BookUICustomNPCsDictionary.MODID, "dictionary");

    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            BookUICustomNPCsDictionary.MODID, "textures/gui/pages/dictionary.png");
    private static final ResourceLocation ICON_HOVERED = ResourceLocation.fromNamespaceAndPath(
            BookUICustomNPCsDictionary.MODID, "textures/gui/pages/dictionary_hovered.png");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return Component.translatable("bookuicustomnpcsdictionary.page.dictionary");
    }

    @Override
    public PageIcon icon() {
        return PageIcon.texture(ICON, ICON_HOVERED);
    }

    @Override
    public PageKind kind() {
        return PageKind.PANEL;
    }

    @Override
    public boolean supports(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
        return screen instanceof InventoryScreen;
    }

    @Override
    public PagePanel createPanel(ru.b4lmor.bookapi.api.client.PageContext ctx) {
        return new DictionaryPanel();
    }

    @Override
    public int priority() {
        return 100;
    }
}
