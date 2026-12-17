package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.function.Consumer;

/** Name format on the card: color, bold / italic / underlined, and text before / after the name. */
public final class NameFormatClientModule implements CardClientModule {
    public static final String ID = "name_format";
    private static final String LANG = "bookuicustomnpcsdictionary.";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Component title() {
        return Component.translatable(LANG + "module.name_format");
    }

    @Override
    public Screen createEditor(Screen parent, String key, String entryName, CompoundTag current, Consumer<CompoundTag> save) {
        return new Editor(parent, entryName, current, save);
    }

    @Override
    public Component formatName(Component name, CompoundTag view) {
        return apply(name, view);
    }

    /** Builds the formatted name from the stored data; also used by the editor preview. */
    static Component apply(Component name, CompoundTag t) {
        MutableComponent out = Component.empty();
        String prefix = t.getString("prefix");
        String suffix = t.getString("suffix");
        if (!prefix.isEmpty()) {
            out.append(Component.literal(prefix));
        }
        out.append(name.copy());
        if (!suffix.isEmpty()) {
            out.append(Component.literal(suffix));
        }
        Style style = Style.EMPTY;
        String color = t.getString("color");
        if (color.length() == 6) {
            try {
                style = style.withColor(TextColor.fromRgb(Integer.parseInt(color, 16)));
            } catch (NumberFormatException ignored) {
                // invalid color: keep the default one
            }
        }
        if (t.getBoolean("bold")) {
            style = style.withBold(true);
        }
        if (t.getBoolean("italic")) {
            style = style.withItalic(true);
        }
        if (t.getBoolean("underlined")) {
            style = style.withUnderlined(true);
        }
        return out.withStyle(style);
    }

    // ------------------------------------------------------------------ editor

    private static final class Editor extends Screen {
        private static final int W = 300;
        private static final int H = 206;

        private final Screen parent;
        private final String entryName;
        private final Consumer<CompoundTag> save;
        private String color;
        private boolean bold;
        private boolean italic;
        private boolean underlined;
        private String prefix;
        private String suffix;

        private EditBox colorBox;
        private EditBox prefixBox;
        private EditBox suffixBox;

        Editor(Screen parent, String entryName, CompoundTag current, Consumer<CompoundTag> save) {
            super(Component.translatable(LANG + "module.name_format"));
            this.parent = parent;
            this.entryName = entryName;
            this.save = save;
            color = current.getString("color");
            bold = current.getBoolean("bold");
            italic = current.getBoolean("italic");
            underlined = current.getBoolean("underlined");
            prefix = current.getString("prefix");
            suffix = current.getString("suffix");
        }

        private int left() {
            return (width - W) / 2;
        }

        private int top() {
            return (height - H) / 2;
        }

        @Override
        protected void init() {
            int l = left();
            int t = top();

            colorBox = addRenderableWidget(new EditBox(font, l + 10, t + 32, 100, 18, Component.empty()));
            colorBox.setMaxLength(7);
            colorBox.setHint(Component.literal("RRGGBB"));
            colorBox.setValue(color);

            addRenderableWidget(toggle(l + 10, t + 58, "nf.bold", () -> bold, v -> bold = v));
            addRenderableWidget(toggle(l + 105, t + 58, "nf.italic", () -> italic, v -> italic = v));
            addRenderableWidget(toggle(l + 200, t + 58, "nf.underlined", () -> underlined, v -> underlined = v));

            prefixBox = addRenderableWidget(new EditBox(font, l + 10, t + 96, 135, 18, Component.empty()));
            prefixBox.setMaxLength(24);
            prefixBox.setValue(prefix);
            suffixBox = addRenderableWidget(new EditBox(font, l + 155, t + 96, 135, 18, Component.empty()));
            suffixBox.setMaxLength(24);
            suffixBox.setValue(suffix);

            addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.save"), b -> {
                capture();
                save.accept(buildTag());
                onClose();
            }).bounds(l + 10, t + H - 26, 100, 18).build());
            addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cancel"), b -> onClose())
                    .bounds(l + W - 110, t + H - 26, 100, 18).build());
        }

        private Button toggle(int x, int y, String key, java.util.function.BooleanSupplier get,
                              java.util.function.Consumer<Boolean> set) {
            return Button.builder(toggleLabel(key, get.getAsBoolean()), b -> {
                set.accept(!get.getAsBoolean());
                b.setMessage(toggleLabel(key, get.getAsBoolean()));
            }).bounds(x, y, 90, 18).build();
        }

        private static Component toggleLabel(String key, boolean on) {
            return Component.translatable(LANG + key, Component.translatable(LANG + (on ? "nf.on" : "nf.off")));
        }

        private void capture() {
            color = colorBox.getValue();
            prefix = prefixBox.getValue();
            suffix = suffixBox.getValue();
        }

        @Override
        public void resize(Minecraft minecraft, int width, int height) {
            capture();
            super.resize(minecraft, width, height);
        }

        private CompoundTag buildTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("color", color.trim());
            tag.putBoolean("bold", bold);
            tag.putBoolean("italic", italic);
            tag.putBoolean("underlined", underlined);
            tag.putString("prefix", prefix);
            tag.putString("suffix", suffix);
            return tag;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int l = left();
            int t = top();
            g.fill(0, 0, width, height, 0xA0000000);
            g.fill(l - 1, t - 1, l + W + 1, t + H + 1, 0xFF555555);
            g.fill(l, t, l + W, t + H, 0xFF1E1E1E);

            // Draw borders before widgets so the fill does not cover EditBox text.
            drawInputBg(g, l + 10, t + 32, 100, 18, true);
            drawInputBg(g, l + 10, t + 96, 135, 18, true);
            drawInputBg(g, l + 155, t + 96, 135, 18, true);

            super.render(g, mouseX, mouseY, partialTick);

            g.drawString(font, title, l + 10, t + 8, 0xFFFFFF);
            g.drawString(font, Component.translatable(LANG + "nf.color"), l + 10, t + 22, 0xD8D8D8);
            g.drawString(font, Component.translatable(LANG + "nf.prefix"), l + 10, t + 86, 0xD8D8D8);
            g.drawString(font, Component.translatable(LANG + "nf.suffix"), l + 155, t + 86, 0xD8D8D8);

            // live preview on a card-like background
            capture();
            g.drawString(font, Component.translatable(LANG + "nf.preview"), l + 10, t + 126, 0xB0B0B0);
            g.fill(l + 10, t + 138, l + W - 10, t + 162, 0xFF000000);
            g.drawString(font, apply(Component.literal(entryName), buildTag()), l + 16, t + 146, 0xFFFFFF, false);
        }

        private static void drawInputBg(GuiGraphics g, int x, int y, int w, int h, boolean editable) {
            // Keep the input background dark/default; mark availability only with the border.
            int border = editable ? 0xFFB0B0B0 : 0xFF8A3A3A;
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
            g.fill(x, y, x + w, y + h, 0xFF000000);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }
}
