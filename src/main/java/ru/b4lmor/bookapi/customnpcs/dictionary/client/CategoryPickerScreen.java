package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import ru.b4lmor.bookapi.api.client.widgets.ScrollArea;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Opened from the gear menu of a mob card: put the mob into an existing category, create a new one for it,
 * or take it out of its category. The change is sent to the server immediately.
 */
final class CategoryPickerScreen extends PanelScreen {
    private static final int ROW_H = 24;
    private static final int ROWS = 5;

    private final String mobKey;
    private ScrollArea scroll;
    private int scrollStartY;

    CategoryPickerScreen(Screen parent, String mobKey, String mobName) {
        super(parent, Component.translatable(LANG + "cat.pick_title", mobName), 260, 230);
        this.mobKey = mobKey;
    }

    @Override
    protected void init() {
        int l = left();
        int t = top();
        scrollStartY = t + 40;
        scroll = new ScrollArea(l + 10, scrollStartY, panelW - 20, ROWS * ROW_H);
        addRenderableWidget(Button.builder(Component.translatable(LANG + "cat.none"), b -> assign(""))
                .bounds(l + 10, t + 176, panelW - 20, 18).build());
        addRenderableWidget(Button.builder(Component.translatable(LANG + "card.close"), b -> onClose())
                .bounds(l + 10, t + 200, panelW - 20, 18).build());
    }

    private void assign(String categoryId) {
        CompoundTag args = new CompoundTag();
        args.putString("mob", mobKey);
        args.putString("id", categoryId);
        CategoryClient.send("assign", args);
        minecraft.setScreen(parent);
    }

    @Override
    protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int l = left();
        CategoryDef current = CategoryClient.categoryOf(mobKey);
        Component currentName = current == null ? Component.translatable(LANG + "cat.current.none") : Component.literal(current.name());
        g.drawString(font, Component.translatable(LANG + "cat.current", currentName), l + 10, top() + 24, 0xB0B0B0);

        List<CategoryDef> categories = CategoryClient.all();
        Map<String, DictionaryEntries.Entry> byKey = new HashMap<>();
        for (DictionaryEntries.Entry e : DictionaryEntries.all()) {
            byKey.put(e.key(), e);
        }
        int x = scroll.x();
        int listW = scroll.viewportWidth();
        int yStart = scroll.y() - scroll.offset();
        g.fill(x - 1, scroll.y() - 1, x + listW + ScrollArea.BAR_WIDTH + 2, scroll.y() + ROWS * ROW_H + 1, 0xFF000000);
        g.fill(x, scroll.y(), x + listW, scroll.y() + ROWS * ROW_H, 0xFF303030);

        scroll.begin(g);
        int y = yStart;
        for (CategoryDef cat : categories) {
            int ry = y;
            boolean hovered = mouseX >= x && mouseX < x + listW && mouseY >= Math.max(ry, scroll.y())
                    && mouseY < Math.min(ry + ROW_H, scroll.y() + ROWS * ROW_H);
            if (current != null && current.id().equals(cat.id())) {
                g.fill(x, ry, x + listW, ry + ROW_H, 0xFF4A5C8C);
            } else if (hovered) {
                g.fill(x, ry, x + listW, ry + ROW_H, 0x40FFFFFF);
            }
            CategoryIcons.avatar(g, cat.icon(), byKey, x + 2, ry + 2, 20);
            g.drawString(font, font.plainSubstrByWidth(cat.name(), listW - 30), x + 28, ry + 8, 0xFFFFFF, false);
            y += ROW_H;
        }
        scroll.setContentHeight(categories.size() * ROW_H);
        scroll.end(g);

        if (categories.isEmpty()) {
            g.drawString(font, Component.translatable(LANG + "category.empty"), x + 4, scroll.y() + 6, 0x909090, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (scroll != null && scroll.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        List<CategoryDef> categories = CategoryClient.all();
        int x = scroll.x();
        int listW = scroll.viewportWidth();
        if (button == 0 && mouseX >= x && mouseX < x + listW
                && mouseY >= scroll.y() && mouseY < scroll.y() + ROWS * ROW_H) {
            int index = (int) ((mouseY - (scroll.y() - scroll.offset())) / ROW_H);
            if (index >= 0 && index < categories.size()) {
                assign(categories.get(index).id());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (scroll != null && scroll.mouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (scroll != null && scroll.mouseReleased(button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scroll != null && scroll.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
