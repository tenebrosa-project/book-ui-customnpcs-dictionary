package ru.b4lmor.bookapi.customnpcs.dictionary.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

public final class DictionaryItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(BookUICustomNPCsDictionary.MODID);

    public static final DeferredItem<DictionaryNoteItem> DICTIONARY_NOTE = ITEMS.register("dictionary_note",
            () -> new DictionaryNoteItem(new Item.Properties()));

    private DictionaryItems() {
    }
}
