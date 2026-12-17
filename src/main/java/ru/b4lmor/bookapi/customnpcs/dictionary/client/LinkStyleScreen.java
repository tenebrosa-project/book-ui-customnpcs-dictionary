package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.util.function.Consumer;

/** Editor of the thread between cards: color, width, dashes, wave height / length / speed, with a live preview. */
final class LinkStyleScreen extends PanelScreen {
    // order = order of the boxes: left column top to bottom, then right column
    private static final String[] FIELDS = {"color", "width", "dash", "gap", "amp", "len", "speed"};

    private final String[] values = new String[FIELDS.length];
    private final EditBox[] boxes = new EditBox[FIELDS.length];
    private final Consumer<CompoundTag> onSave;

    LinkStyleScreen(Screen parent, CompoundTag current, Consumer<CompoundTag> onSave) {
        super(parent, Component.translatable(LANG + "link.title"), 320, 246);
        this.onSave = onSave;
        load(CategoryDef.sanitizeLinks(current));
    }

    private void load(CompoundTag style) {
        values[0] = String.format("%08X", style.getInt("color"));
        for (int i = 1; i < FIELDS.length; i++) {
            values[i] = Integer.toString(style.getInt(FIELDS[i]));
        }
    }

    @Override
    protected void init() {
        int l = left();
        int t = top();
        for (int i = 0; i < FIELDS.length; i++) {
            boolean right = i >= 4;
            int row = right ? i - 4 : i;
            int x = right ? l + 170 : l + 10;
            EditBox box = addRenderableWidget(new EditBox(font, x, t + 34 + row * 34, 140, 18, Component.empty()));
            box.setMaxLength(i == 0 ? 8 : 3);
            box.setFilter(i == 0 ? s -> s.matches("[0-9a-fA-F]*") : s -> s.matches("[0-9]*"));
            box.setValue(values[i]);
            boxes[i] = box;
        }
        addRenderableWidget(Button.builder(Component.translatable(LANG + "link.reset"), b -> {
            load(CategoryDef.defaultLinks());
            rebuildWidgets();
        }).bounds(l + 170, t + 34 + 3 * 34, 140, 18).build());

        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.save"), b -> {
            onClose();
            onSave.accept(build());
        }).bounds(l + 10, t + panelH - 26, 100, 18).build());
        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cancel"), b -> onClose())
                .bounds(l + panelW - 110, t + panelH - 26, 100, 18).build());
    }

    private void capture() {
        for (int i = 0; i < FIELDS.length; i++) {
            if (boxes[i] != null) {
                values[i] = boxes[i].getValue();
            }
        }
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        capture();
        super.resize(minecraft, width, height);
    }

    /** Parsed and clamped by the same rules the server applies. */
    private CompoundTag build() {
        capture();
        CompoundTag tag = new CompoundTag();
        int color = 0xFF000000;
        try {
            if (!values[0].isBlank()) {
                color = (int) Long.parseLong(values[0], 16);
            }
        } catch (NumberFormatException ignored) {
            // keep black
        }
        tag.putInt("color", color);
        for (int i = 1; i < FIELDS.length; i++) {
            try {
                tag.putInt(FIELDS[i], values[i].isBlank() ? 0 : Integer.parseInt(values[i]));
            } catch (NumberFormatException ignored) {
                // leave out: the default is used
            }
        }
        return CategoryDef.sanitizeLinks(tag);
    }

    @Override
    protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int l = left();
        int t = top();
        String[] labels = {"color", "width", "dash", "gap", "amp", "len", "speed"};
        for (int i = 0; i < labels.length; i++) {
            boolean right = i >= 4;
            int row = right ? i - 4 : i;
            g.drawString(font, Component.translatable(LANG + "link." + labels[i]),
                    right ? l + 170 : l + 10, t + 24 + row * 34, 0xB0B0B0);
        }
        // live preview on a light "page" like the real panel
        int px = l + 10;
        int py = t + 178;
        int pw = panelW - 20;
        int ph = 36;
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, 0xFF555555);
        g.fill(px, py, px + pw, py + ph, 0xFF8B8B8B);
        g.enableScissor(px, py, px + pw, py + ph);
        LinkRenderer.draw(g, px + 14, py + ph / 2f, px + pw - 14, py + ph / 2f, build(), (Util.getMillis() % 100_000L) / 1000f);
        g.disableScissor();
        g.fill(px + 8, py + ph / 2 - 6, px + 14, py + ph / 2 + 6, 0xFF373737);
        g.fill(px + pw - 14, py + ph / 2 - 6, px + pw - 8, py + ph / 2 + 6, 0xFF373737);
    }
}
