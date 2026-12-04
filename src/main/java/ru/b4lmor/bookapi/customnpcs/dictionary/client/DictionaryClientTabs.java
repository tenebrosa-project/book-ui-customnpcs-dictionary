package ru.b4lmor.bookapi.customnpcs.dictionary.client;

/** Client mirror of the server-side tab list. Falls back to 1-3 until the server sync arrives. */
public final class DictionaryClientTabs {
    private static final int[] DEFAULT = {1, 2, 3};
    private static volatile int[] tabs = DEFAULT.clone();

    private DictionaryClientTabs() {
    }

    public static void set(int[] received) {
        tabs = received == null || received.length == 0
                ? new int[0]
                : received.clone();
    }

    public static int[] get() {
        return tabs.clone();
    }

    public static void clear() {
        tabs = DEFAULT.clone();
    }
}
