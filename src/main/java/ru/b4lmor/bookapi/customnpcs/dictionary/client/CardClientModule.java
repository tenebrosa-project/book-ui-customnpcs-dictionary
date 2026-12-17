package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * One customization of a mob card, client side: its editor screen plus optional rendering hooks.
 * The data it works with is whatever the matching server-side {@code CardModule} stores.
 * <p>
 * To add a customization: implement this interface, add the instance to {@link CardClientModules}, add the lang key
 * {@code bookuicustomnpcsdictionary.module.<id>}, and write the server class. The hub menu lists it automatically.
 */
public interface CardClientModule {
    /** Same id as the server-side module. */
    String id();

    /** Label of the button in the card settings menu. */
    Component title();

    /**
     * Creates the editor shown when the admin picks this module in the menu.
     *
     * @param parent    the menu; close the editor by returning to it ({@code minecraft.setScreen(parent)})
     * @param key       key of the mob entry ({@code tab:cloneId})
     * @param entryName name of the mob, for titles and previews
     * @param current   the data stored on the server (empty compound when nothing is stored yet)
     * @param save      call it with the new data to store it; the server sanitizes and broadcasts it
     */
    Screen createEditor(Screen parent, String key, String entryName, CompoundTag current, Consumer<CompoundTag> save);

    /** Hook: changes how the mob name is shown on the card. {@code view} is what the server sent for this module. */
    default Component formatName(Component name, CompoundTag view) {
        return name;
    }

    /** Hook: drawn behind everything on the card, inside the rectangle given. */
    default void renderBackground(GuiGraphics g, int x, int y, int w, int h, CompoundTag view) {
    }
}
