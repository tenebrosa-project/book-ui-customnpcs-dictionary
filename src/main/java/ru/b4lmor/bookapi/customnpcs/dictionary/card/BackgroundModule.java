package ru.b4lmor.bookapi.customnpcs.dictionary.card;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * Card background. Data: mode (NONE / COLOR / TEXTURE), color (ARGB int), texture (resource location),
 * tile (px; 0 = stretch the texture over the card). Everyone sees the same, so no per-player filtering.
 */
public final class BackgroundModule implements CardModule {
    public static final String ID = "background";
    public static final String NONE = "NONE";
    public static final String COLOR = "COLOR";
    public static final String TEXTURE = "TEXTURE";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public CompoundTag sanitize(CompoundTag data) {
        String mode = data.getString("mode");
        if (!COLOR.equals(mode) && !TEXTURE.equals(mode)) {
            mode = NONE;
        }
        String texture = data.getString("texture").trim();
        if (texture.length() > 128 || ResourceLocation.tryParse(texture) == null) {
            texture = "";
        }
        CompoundTag out = new CompoundTag();
        out.putString("mode", mode);
        out.putInt("color", data.getInt("color"));
        out.putString("texture", texture);
        out.putInt("tile", Math.max(0, Math.min(256, data.getInt("tile"))));
        return out;
    }

    @Override
    public boolean isEmpty(CompoundTag data) {
        String mode = data.getString("mode");
        return !COLOR.equals(mode) && !TEXTURE.equals(mode);
    }
}
