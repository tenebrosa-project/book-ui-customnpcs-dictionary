package ru.b4lmor.bookapi.customnpcs.dictionary.lore;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/** Admin-authored data of one dictionary entry: location, description, lore (in this order). */
public record LoreDef(List<LoreField> fields) {
    public static final int LOCATION = 0;
    public static final int DESCRIPTION = 1;
    public static final int LORE = 2;
    public static final int COUNT = 3;

    public static final int[] MAX_TEXT = {120, 1500, 4000};
    public static final int MAX_HINT = 200;
    public static final int MAX_ARG = 64;
    /** Kept small on purpose: the editor shows all rows without scrolling. */
    public static final int MAX_CONDITIONS = 5;

    public static LoreDef empty() {
        return new LoreDef(List.of(LoreField.EMPTY, LoreField.EMPTY, LoreField.EMPTY));
    }

    public LoreField field(int i) {
        return i >= 0 && i < fields.size() ? fields.get(i) : LoreField.EMPTY;
    }

    /** True when there is nothing worth storing (no text in any field). */
    public boolean isEmpty() {
        for (LoreField f : fields) {
            if (!f.text().isBlank()) {
                return false;
            }
        }
        return true;
    }

    /** Clamps lengths, strips control characters. Always run on data received from a client. */
    public LoreDef sanitized() {
        List<LoreField> out = new ArrayList<>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            LoreField f = field(i);
            String text = clean(f.text(), MAX_TEXT[i], i != LOCATION);
            String hint = clean(f.hint(), MAX_HINT, false);
            List<LoreCondition> conditions = new ArrayList<>();
            for (LoreCondition c : f.conditions()) {
                if (c == null || c.type() == null || conditions.size() >= MAX_CONDITIONS) {
                    continue;
                }
                conditions.add(new LoreCondition(c.type(), Math.max(0, c.value()),
                        clean(c.text() == null ? "" : c.text(), MAX_ARG, false)));
            }
            out.add(new LoreField(text, hint, List.copyOf(conditions)));
        }
        return new LoreDef(List.copyOf(out));
    }

    private static String clean(String raw, int max, boolean allowNewlines) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), max));
        for (int i = 0; i < raw.length() && sb.length() < max; i++) {
            char c = raw.charAt(i);
            if (c == '\r') {
                continue;
            }
            if (c == '\n') {
                sb.append(allowNewlines ? '\n' : ' ');
            } else if (c >= 32 && c != 127) {
                sb.append(c);
            }
        }
        return sb.toString().stripTrailing();
    }

    // ------------------------------------------------------------------ nbt (stored inside card module data)

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        String[] names = {"location", "description", "lore"};
        for (int i = 0; i < COUNT; i++) {
            LoreField f = field(i);
            CompoundTag ft = new CompoundTag();
            ft.putString("text", f.text());
            ft.putString("hint", f.hint());
            ListTag list = new ListTag();
            for (LoreCondition c : f.conditions()) {
                CompoundTag ct = new CompoundTag();
                ct.putString("type", c.type().name());
                ct.putInt("value", c.value());
                ct.putString("text", c.text());
                list.add(ct);
            }
            ft.put("conditions", list);
            tag.put(names[i], ft);
        }
        return tag;
    }

    public static LoreDef fromTag(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return empty();
        }
        String[] names = {"location", "description", "lore"};
        List<LoreField> fields = new ArrayList<>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            CompoundTag ft = tag.contains(names[i], Tag.TAG_COMPOUND) ? tag.getCompound(names[i]) : new CompoundTag();
            String text = ft.getString("text");
            String hint = ft.getString("hint");
            List<LoreCondition> conditions = new ArrayList<>();
            ListTag list = ft.getList("conditions", Tag.TAG_COMPOUND);
            for (int j = 0; j < list.size() && j < MAX_CONDITIONS; j++) {
                CompoundTag ct = list.getCompound(j);
                try {
                    ConditionType type = ConditionType.valueOf(ct.getString("type"));
                    conditions.add(new LoreCondition(type, Math.max(0, ct.getInt("value")), ct.getString("text")));
                } catch (IllegalArgumentException ignored) {
                    // unknown type
                }
            }
            fields.add(new LoreField(text, hint, List.copyOf(conditions)));
        }
        return new LoreDef(List.copyOf(fields));
    }

    // ------------------------------------------------------------------ wire format

    public void write(FriendlyByteBuf buf) {
        for (int i = 0; i < COUNT; i++) {
            LoreField f = field(i);
            buf.writeUtf(f.text(), MAX_TEXT[i]);
            buf.writeUtf(f.hint(), MAX_HINT);
            buf.writeVarInt(f.conditions().size());
            for (LoreCondition c : f.conditions()) {
                buf.writeEnum(c.type());
                buf.writeVarInt(c.value());
                buf.writeUtf(c.text(), MAX_ARG);
            }
        }
    }

    public static LoreDef read(FriendlyByteBuf buf) {
        List<LoreField> fields = new ArrayList<>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            String text = buf.readUtf(MAX_TEXT[i]);
            String hint = buf.readUtf(MAX_HINT);
            int n = buf.readVarInt();
            if (n < 0 || n > MAX_CONDITIONS) {
                throw new io.netty.handler.codec.DecoderException("Too many lore conditions: " + n);
            }
            List<LoreCondition> conditions = new ArrayList<>(n);
            for (int j = 0; j < n; j++) {
                ConditionType type = buf.readEnum(ConditionType.class);
                int value = buf.readVarInt();
                conditions.add(new LoreCondition(type, value, buf.readUtf(MAX_ARG)));
            }
            fields.add(new LoreField(text, hint, List.copyOf(conditions)));
        }
        return new LoreDef(List.copyOf(fields));
    }
}
