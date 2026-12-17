package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.b4lmor.bookapi.api.client.widgets.ScrollArea;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Admin picker: every saved mob (names are visible to admins), filtered by a search box. */
final class MobPickerScreen extends PanelScreen {
    private static final int ROW_H = 12;
    private static final int ROWS = 12;

    private final Set<String> excluded;
    private final Consumer<String> onPick;
    private EditBox search;
    private List<DictionaryEntries.Entry> items = List.of();
    private String lastQuery = null;
    private int lastTotal = -1;
    private ScrollArea scroll;

    MobPickerScreen(Screen parent, Set<String> excluded, Consumer<String> onPick) {
        super(parent, Component.translatable(LANG + "mob.pick.title"), 280, 222);
        this.excluded = excluded;
        this.onPick = onPick;
    }

    @Override
    protected void init() {
        int l = left();
        int t = top();
        search = addRenderableWidget(new EditBox(font, l + 10, t + 22, panelW - 20, 16, Component.empty()));
        search.setHint(Component.translatable(LANG + "mob.pick.search"));
        search.setMaxLength(40);
        setInitialFocus(search);
        scroll = new ScrollArea(l + 10, t + 44, panelW - 20, ROWS * ROW_H);
        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cancel"), b -> onClose())
                .bounds(l + 10, t + panelH - 26, 100, 18).build());
        lastQuery = null;
    }

    private void refresh() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<DictionaryEntries.Entry> all = DictionaryEntries.all();
        if (q.equals(lastQuery) && all.size() == lastTotal) {
            return;
        }
        lastQuery = q;
        lastTotal = all.size();
        List<DictionaryEntries.Entry> out = new ArrayList<>();
        for (DictionaryEntries.Entry e : all) {
            if (!excluded.contains(e.key()) && (q.isEmpty() || e.summary().name().toLowerCase(Locale.ROOT).contains(q))) {
                out.add(e);
            }
        }
        items = out;
        if (scroll != null) {
            scroll.setOffset(0);
        }
    }

    @Override
    protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        refresh();
        int x = scroll.x();
        int listW = scroll.viewportWidth();
        int yStart = scroll.y() - scroll.offset();
        g.fill(x - 1, scroll.y() - 1, x + listW + ScrollArea.BAR_WIDTH + 2, scroll.y() + ROWS * ROW_H + 1, 0xFF000000);
        g.fill(x, scroll.y(), x + listW, scroll.y() + ROWS * ROW_H, 0xFF303030);

        DictionaryEntries.Entry hoveredEntry = null;
        CategoryDef hoveredCategory = null;
        scroll.begin(g);
        int y = yStart;
        for (DictionaryEntries.Entry e : items) {
            int ry = y;
            boolean hovered = mouseX >= x && mouseX < x + listW && mouseY >= Math.max(ry, scroll.y())
                    && mouseY < Math.min(ry + ROW_H, scroll.y() + ROWS * ROW_H);
            CategoryDef other = CategoryClient.categoryOf(e.key());
            if (hovered) {
                g.fill(x, ry, x + listW, ry + ROW_H, 0x40FFFFFF);
                hoveredEntry = e;
                hoveredCategory = other;
            }
            int nameColor = other != null ? 0xFFE0C060 : 0xFFFFFF;
            g.drawString(font, font.plainSubstrByWidth(e.summary().name(), listW - 8), x + 4, ry + 2, nameColor, false);
            y += ROW_H;
        }
        scroll.setContentHeight(items.size() * ROW_H);
        scroll.end(g);

        if (items.isEmpty()) {
            g.drawString(font, Component.translatable(LANG + "mob.pick.empty"), x + 4, scroll.y() + 4, 0x909090, false);
        }

        if (hoveredEntry != null && hoveredCategory != null) {
            g.renderTooltip(font, List.of(
                    Component.translatable(LANG + "mob.pick.in_category", hoveredCategory.name())
                            .withStyle(ChatFormatting.GOLD),
                    Component.translatable(LANG + "mob.pick.in_category.hint")
                            .withStyle(ChatFormatting.GRAY)
            ), java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (scroll != null && scroll.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int x = scroll.x();
        int listW = scroll.viewportWidth();
        if (button == 0 && mouseX >= x && mouseX < x + listW
                && mouseY >= scroll.y() && mouseY < scroll.y() + ROWS * ROW_H) {
            int index = (int) ((mouseY - (scroll.y() - scroll.offset())) / ROW_H);
            if (index >= 0 && index < items.size()) {
                String key = items.get(index).key();
                // Pick first, then return: the parent's init() reads the new value (e.g. the icon preview).
                onPick.accept(key);
                minecraft.setScreen(parent);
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
