package ru.b4lmor.bookapi.customnpcs.dictionary.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** Server-side settings. The tab list is authoritative and is sent to clients on login. */
public final class DictionaryConfig {
    private static final int[] DEFAULT = {1, 2, 3};

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> TABS;
    public static final ModConfigSpec.IntValue EDIT_PERMISSION_LEVEL;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        TABS = b.comment(
                "Clone tabs (1-9) shown in the bestiary.",
                "The same tabs must be allowed by customnpcssavednpcsync-server.toml (allowedTabs).")
                .defineList("tabs", List.of(1, 2, 3),
                        o -> o instanceof Integer tab && tab >= 1 && tab <= 9);
        EDIT_PERMISSION_LEVEL = b.comment(
                "Permission level required to edit the info (location, description, lore) of an entry.",
                "2 = operators (gamemasters).")
                .defineInRange("editPermissionLevel", 2, 0, 4);
        SPEC = b.build();
    }

    private DictionaryConfig() {
    }

    public static int editPermissionLevel() {
        return SPEC.isLoaded() ? EDIT_PERMISSION_LEVEL.get() : 2;
    }

    public static int[] tabs() {
        // During login on an integrated server the server config can still be unloaded. The
        // config-load event below sends the real values once they are available.
        if (!SPEC.isLoaded()) {
            return DEFAULT.clone();
        }
        List<? extends Integer> configured = TABS.get();
        List<Integer> unique = new ArrayList<>();
        for (Integer tab : configured) {
            if (tab != null && tab >= 1 && tab <= 9 && !unique.contains(tab)) {
                unique.add(tab);
            }
        }
        int[] out = new int[unique.size()];
        for (int i = 0; i < unique.size(); i++) {
            out[i] = unique.get(i);
        }
        return out;
    }
}
