package ru.b4lmor.bookapi.customnpcs.dictionary.lore;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * What one player may read of the Info block (location, description, lore): the "view" the server sends.
 * Locked fields carry no text, only the admin-written hint, so hidden lore never reaches the client.
 */
public final class InfoView {
    /** Id of the Info card module (server and client side agree on it through this constant). */
    public static final String MODULE_ID = "info";

    /** Field has no text at all: not shown. */
    public static final byte STATE_EMPTY = 0;
    /** Conditions pass: {@code text} is readable. */
    public static final byte STATE_UNLOCKED = 1;
    /** Conditions fail: only {@code hint} is sent. */
    public static final byte STATE_LOCKED = 2;
    /** Admin view: text is sent although conditions fail for a regular player. */
    public static final byte STATE_PREVIEW = 3;

    public record View(byte state, String text, String hint) {
        public static final View EMPTY = new View(STATE_EMPTY, "", "");
    }

    private InfoView() {
    }

    public static CompoundTag encode(List<View> views) {
        ListTag list = new ListTag();
        for (View v : views) {
            CompoundTag t = new CompoundTag();
            t.putByte("state", v.state());
            t.putString("text", v.text());
            t.putString("hint", v.hint());
            list.add(t);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("views", list);
        return tag;
    }

    public static List<View> decode(CompoundTag tag) {
        List<View> out = new ArrayList<>(LoreDef.COUNT);
        for (Tag t : tag.getList("views", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.add(new View(c.getByte("state"), c.getString("text"), c.getString("hint")));
        }
        return out;
    }
}
