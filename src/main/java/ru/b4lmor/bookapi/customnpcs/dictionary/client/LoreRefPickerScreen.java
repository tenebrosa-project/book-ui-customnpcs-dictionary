package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import noppes.npcs.controllers.DialogController;
import noppes.npcs.controllers.QuestController;
import noppes.npcs.controllers.data.Dialog;
import noppes.npcs.controllers.data.DialogCategory;
import noppes.npcs.controllers.data.Quest;
import noppes.npcs.controllers.data.QuestCategory;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.ConditionType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Picker for an existing CustomNPCs quest or dialog, laid out like the mod's own selection menu:
 * categories on the left, entries of the chosen category on the right, double click (or the X button
 * with a selection) confirms. Data comes from the controllers CustomNPCs already syncs to every client.
 * <p>
 * The mod's own {@code GuiQuestSelection}/{@code GuiDialogSelection} cannot be reused here: they only work when
 * their parent is another CustomNPCs GUI (with any other parent {@code close()} recurses forever).
 */
public final class LoreRefPickerScreen extends Screen {
    public enum Kind { QUEST, DIALOG }

    private record Item(int id, String title) {
    }

    private record Category(String title, List<Item> items) {
    }

    private static final ResourceLocation BG =
            ResourceLocation.fromNamespaceAndPath("customnpcs", "textures/gui/menubg.png");
    private static final int W = 366;
    private static final int H = 226;
    private static final int LIST_W = 170;
    private static final int LIST_H = 200;
    private static final int ROW_H = 12;
    private static final int NONE = -1;
    private static final long DOUBLE_CLICK_MS = 300L;

    private final Screen parent;
    private final Kind kind;
    private final IntConsumer onPick;
    private final List<Category> categories;

    private int selectedCategory = NONE;
    private int selectedId = NONE;
    private int categoryScroll;
    private int itemScroll;
    private long lastClickAt;
    private int lastClickedId = NONE;

    public LoreRefPickerScreen(Screen parent, Kind kind, int currentId, IntConsumer onPick) {
        super(Component.empty());
        this.parent = parent;
        this.kind = kind;
        this.onPick = onPick;
        this.categories = load(kind);

        for (int c = 0; c < categories.size(); c++) {
            for (Item item : categories.get(c).items()) {
                if (item.id() == currentId) {
                    selectedCategory = c;
                    selectedId = currentId;
                }
            }
        }
    }

    // ------------------------------------------------------------------ data (client copies of the server controllers)

    /** Which picker (if any) a condition type needs. Types with no reference use a plain text field. */
    public static Kind kindOf(ConditionType type) {
        return switch (type) {
            case DIALOG_READ -> Kind.DIALOG;
            case QUEST_ACTIVE, QUEST_FINISHED -> Kind.QUEST;
            default -> null;
        };
    }

    /** @return title of the quest/dialog with this id, or null if it does not exist (any more). */
    public static String titleOf(Kind kind, int id) {
        if (kind == Kind.QUEST) {
            Quest quest = QuestController.instance.quests.get(id);
            return quest == null ? null : quest.title;
        }
        Dialog dialog = DialogController.instance.dialogs.get(id);
        return dialog == null ? null : dialog.title;
    }

    private static List<Category> load(Kind kind) {
        List<Category> out = new ArrayList<>();
        if (kind == Kind.QUEST) {
            for (QuestCategory category : new ArrayList<>(QuestController.instance.categories.values())) {
                List<Item> items = new ArrayList<>();
                for (Quest quest : category.quests.values()) {
                    items.add(new Item(quest.id, quest.title));
                }
                out.add(new Category(category.title, sorted(items)));
            }
        } else {
            for (DialogCategory category : new ArrayList<>(DialogController.instance.categories.values())) {
                List<Item> items = new ArrayList<>();
                for (Dialog dialog : category.dialogs.values()) {
                    items.add(new Item(dialog.id, dialog.title));
                }
                out.add(new Category(category.title, sorted(items)));
            }
        }
        out.sort(Comparator.comparing(Category::title, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    private static List<Item> sorted(List<Item> items) {
        items.sort(Comparator.comparing(Item::title, String.CASE_INSENSITIVE_ORDER));
        return items;
    }

    private List<Item> currentItems() {
        return selectedCategory >= 0 && selectedCategory < categories.size()
                ? categories.get(selectedCategory).items() : List.of();
    }

    // ------------------------------------------------------------------ layout

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private int categoriesX() {
        return left() + 4;
    }

    private int itemsX() {
        return left() + 175;
    }

    private int listY() {
        return top() + 14;
    }

    private int visibleRows() {
        return LIST_H / ROW_H;
    }

    @Override
    protected void init() {
        // Same as the mod: X confirms the selection if there is one, otherwise just closes.
        // Placed above the panel so it doesn't overlap the quest/dialog list area.
        int bx = left() + W - 22;
        int by = top() - 22;
        if (by < 2) {
            by = top() + 2;
            bx = left() + W + 2;
        }
        addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                    if (selectedId != NONE) {
                        pick();
                    } else {
                        onClose();
                    }
                })
                .bounds(bx, by, 20, 20).build());
    }

    // ------------------------------------------------------------------ rendering

    /** Dimming and the menu background are drawn in render(); no vanilla blur over the book screen. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int l = left();
        int t = top();
        g.fill(0, 0, width, height, 0xA0000000);
        // menubg.png is 256 wide, the menu is wider: same two-part blit as the mod's GuiBasic
        g.blit(BG, l, t, 0, 0, 250, H);
        g.blit(BG, l + 250, t, 256 - (W - 250), 0, W - 250, H);

        super.render(g, mouseX, mouseY, partialTick);

        g.drawString(font, Component.translatable("gui.categories"), l + 8, t + 4, 0x404040, false);
        g.drawString(font, Component.translatable(kind == Kind.QUEST ? "quest.quests" : "dialog.dialogs"),
                l + 175, t + 4, 0x404040, false);

        List<String> categoryNames = new ArrayList<>(categories.size());
        for (Category c : categories) {
            categoryNames.add(c.title());
        }
        categoryScroll = clampScroll(categoryScroll, categoryNames.size());
        drawList(g, categoriesX(), mouseX, mouseY, categoryNames, categoryScroll, selectedCategory, null);

        List<Item> items = currentItems();
        List<String> itemNames = new ArrayList<>(items.size());
        List<String> ids = new ArrayList<>(items.size());
        int selectedIndex = NONE;
        for (int i = 0; i < items.size(); i++) {
            itemNames.add(items.get(i).title());
            ids.add("#" + items.get(i).id());
            if (items.get(i).id() == selectedId) {
                selectedIndex = i;
            }
        }
        itemScroll = clampScroll(itemScroll, itemNames.size());
        drawList(g, itemsX(), mouseX, mouseY, itemNames, itemScroll, selectedIndex, ids);
    }

    private int clampScroll(int scroll, int size) {
        return Math.max(0, Math.min(scroll, Math.max(0, size - visibleRows())));
    }

    private void drawList(GuiGraphics g, int x, int mouseX, int mouseY, List<String> names,
                          int scroll, int selectedIndex, List<String> rightLabels) {
        int y = listY();
        g.fill(x - 1, y - 1, x + LIST_W + 1, y + LIST_H + 1, 0xFF000000);
        g.fill(x, y, x + LIST_W, y + LIST_H, 0xFF303030);
        for (int row = 0; row < visibleRows(); row++) {
            int index = scroll + row;
            if (index >= names.size()) {
                break;
            }
            int ry = y + row * ROW_H;
            boolean hover = mouseX >= x && mouseX < x + LIST_W && mouseY >= ry && mouseY < ry + ROW_H;
            if (index == selectedIndex) {
                g.fill(x, ry, x + LIST_W, ry + ROW_H, 0xFF4A5C8C);
            } else if (hover) {
                g.fill(x, ry, x + LIST_W, ry + ROW_H, 0x40FFFFFF);
            }
            int reserved = rightLabels == null ? 8 : 36;
            g.drawString(font, font.plainSubstrByWidth(names.get(index), LIST_W - reserved), x + 3, ry + 2, 0xFFFFFF, false);
            if (rightLabels != null) {
                String label = rightLabels.get(index);
                g.drawString(font, label, x + LIST_W - 3 - font.width(label), ry + 2, 0x909090, false);
            }
        }
    }

    // ------------------------------------------------------------------ input

    private int rowAt(double mouseX, double mouseY, int listX) {
        if (mouseX < listX || mouseX >= listX + LIST_W || mouseY < listY() || mouseY >= listY() + LIST_H) {
            return NONE;
        }
        return (int) ((mouseY - listY()) / ROW_H);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY, categoriesX());
            if (row != NONE && categoryScroll + row < categories.size()) {
                int index = categoryScroll + row;
                if (index != selectedCategory) {
                    selectedCategory = index;
                    selectedId = NONE;
                    itemScroll = 0;
                }
                return true;
            }
            row = rowAt(mouseX, mouseY, itemsX());
            List<Item> items = currentItems();
            if (row != NONE && itemScroll + row < items.size()) {
                int id = items.get(itemScroll + row).id();
                long now = System.currentTimeMillis();
                boolean doubleClick = id == lastClickedId && now - lastClickAt < DOUBLE_CLICK_MS;
                selectedId = id;
                lastClickedId = id;
                lastClickAt = now;
                if (doubleClick) {
                    pick();
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int dir = (int) -Math.signum(scrollY);
        if (rowAt(mouseX, mouseY, categoriesX()) != NONE) {
            categoryScroll += dir;
        } else if (rowAt(mouseX, mouseY, itemsX()) != NONE) {
            itemScroll += dir;
        }
        return true;
    }

    private void pick() {
        onPick.accept(selectedId);
        minecraft.setScreen(parent);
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
