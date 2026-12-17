package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import java.util.List;

/** Registry of client-side card modules, in the order they appear in the menu. Add new ones to {@link #ALL}. */
public final class CardClientModules {
    private static final List<CardClientModule> ALL = List.of(
            new InfoClientModule(),
            new CategoryClientModule(),
            new BackgroundClientModule(),
            new NameFormatClientModule()
    );

    private CardClientModules() {
    }

    public static List<CardClientModule> all() {
        return ALL;
    }
}
