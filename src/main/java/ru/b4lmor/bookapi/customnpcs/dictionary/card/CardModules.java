package ru.b4lmor.bookapi.customnpcs.dictionary.card;

import java.util.List;

/** Registry of server-side card modules. Add new ones to {@link #ALL}. */
public final class CardModules {
    private static final List<CardModule> ALL = List.of(
            new InfoModule(),
            new BackgroundModule(),
            new NameFormatModule()
    );

    private CardModules() {
    }

    public static List<CardModule> all() {
        return ALL;
    }

    public static CardModule find(String id) {
        for (CardModule m : ALL) {
            if (m.id().equals(id)) {
                return m;
            }
        }
        return null;
    }

    /** Strips control characters and cuts to {@code max} chars; for free text received from clients. */
    public static String clean(String raw, int max) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), max));
        for (int i = 0; i < raw.length() && sb.length() < max; i++) {
            char c = raw.charAt(i);
            if (c >= 32 && c != 127) {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
