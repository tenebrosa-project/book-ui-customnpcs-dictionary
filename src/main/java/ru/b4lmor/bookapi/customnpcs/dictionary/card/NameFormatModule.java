package ru.b4lmor.bookapi.customnpcs.dictionary.card;

import net.minecraft.nbt.CompoundTag;

import java.util.Locale;

/**
 * How the mob name looks on its card. Data: color (RRGGBB or empty), bold / italic / underlined flags,
 * prefix and suffix text (for example a star before the name or a "[Boss]" after it).
 */
public final class NameFormatModule implements CardModule {
    public static final String ID = "name_format";
    private static final int MAX_AFFIX = 24;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public CompoundTag sanitize(CompoundTag data) {
        String color = data.getString("color").trim();
        if (color.startsWith("#")) {
            color = color.substring(1);
        }
        color = color.matches("[0-9a-fA-F]{6}") ? color.toUpperCase(Locale.ROOT) : "";

        CompoundTag out = new CompoundTag();
        out.putString("color", color);
        out.putBoolean("bold", data.getBoolean("bold"));
        out.putBoolean("italic", data.getBoolean("italic"));
        out.putBoolean("underlined", data.getBoolean("underlined"));
        out.putString("prefix", CardModules.clean(data.getString("prefix"), MAX_AFFIX));
        out.putString("suffix", CardModules.clean(data.getString("suffix"), MAX_AFFIX));
        return out;
    }

    @Override
    public boolean isEmpty(CompoundTag data) {
        return data.getString("color").isEmpty()
                && !data.getBoolean("bold") && !data.getBoolean("italic") && !data.getBoolean("underlined")
                && data.getString("prefix").isEmpty() && data.getString("suffix").isEmpty();
    }
}
