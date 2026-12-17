package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.InfoView;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreDef;

import java.util.function.Consumer;

/** Info block (location / description / lore with visibility conditions). Display is the "Info" tab of the card. */
public final class InfoClientModule implements CardClientModule {
    @Override
    public String id() {
        return InfoView.MODULE_ID;
    }

    @Override
    public Component title() {
        return Component.translatable("bookuicustomnpcsdictionary.module.info");
    }

    @Override
    public Screen createEditor(Screen parent, String key, String entryName, CompoundTag current, Consumer<CompoundTag> save) {
        return new LoreEditScreen(parent, entryName, LoreDef.fromTag(current),
                def -> save.accept(def.sanitized().toTag()));
    }
}
