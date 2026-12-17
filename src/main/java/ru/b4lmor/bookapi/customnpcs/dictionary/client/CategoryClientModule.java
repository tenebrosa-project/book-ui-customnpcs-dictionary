package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * "Category" entry of the card settings menu (gear on a mob card). Unlike the other modules it has no server-side
 * {@code CardModule}: membership is stored in the category itself, and the picker talks to the server directly
 * ({@link CategoryClient#send}), so the {@code save} callback is not used.
 */
public final class CategoryClientModule implements CardClientModule {
    public static final String ID = "category";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Component title() {
        return Component.translatable("bookuicustomnpcsdictionary.module.category");
    }

    @Override
    public Screen createEditor(Screen parent, String key, String entryName, CompoundTag current, Consumer<CompoundTag> save) {
        return new CategoryPickerScreen(parent, key, entryName);
    }
}
