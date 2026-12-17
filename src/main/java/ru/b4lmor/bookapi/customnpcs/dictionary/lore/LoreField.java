package ru.b4lmor.bookapi.customnpcs.dictionary.lore;

import java.util.List;

/**
 * One text block of an entry.
 *
 * @param text       what players see once all conditions pass
 * @param hint       what players see while it is hidden (written by the admin, may be empty)
 * @param conditions all of them must hold (AND); empty list = always visible
 */
public record LoreField(String text, String hint, List<LoreCondition> conditions) {
    public static final LoreField EMPTY = new LoreField("", "", List.of());
}
