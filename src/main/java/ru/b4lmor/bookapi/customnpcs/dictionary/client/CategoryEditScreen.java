package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Create / edit a category: name, avatar (a mob or an item), visibility and parallax.
 * The result is a partial "update"/"create" argument tag; the caller adds the id (or the mob to assign).
 * The screen closes itself first and calls {@code onSave} afterwards, so {@code onSave} may open another screen.
 */
final class CategoryEditScreen extends PanelScreen {
    private String name;
    private String iconType;
    private String iconValue;
    private String visibility;
    private boolean parallax;

    private EditBox nameBox;
    private EditBox itemBox;
    private final Consumer<CompoundTag> onSave;

    /** @param existing the category to edit, or null to create a new one */
    CategoryEditScreen(Screen parent, CategoryDef existing, Consumer<CompoundTag> onSave) {
        super(parent, Component.translatable(LANG + "edit.cat.title"), 300, 214);
        this.onSave = onSave;
        if (existing == null) {
            name = "";
            iconType = CategoryDef.ICON_ITEM;
            iconValue = "minecraft:book";
            visibility = CategoryDef.ALWAYS;
            parallax = true;
        } else {
            name = existing.name();
            iconType = existing.icon().type();
            iconValue = existing.icon().value();
            visibility = existing.visibility();
            parallax = existing.parallax();
        }
    }

    @Override
    protected void init() {
        int l = left();
        int t = top();
        nameBox = addRenderableWidget(new EditBox(font, l + 10, t + 32, panelW - 20, 18, Component.empty()));
        nameBox.setMaxLength(CategoryDef.MAX_NAME);
        nameBox.setHint(Component.translatable(LANG + "edit.cat.name"));
        nameBox.setValue(name);
        itemBox = null;

        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cat.icon." + iconType), b -> {
            capture();
            boolean toMob = CategoryDef.ICON_ITEM.equals(iconType);
            iconType = toMob ? CategoryDef.ICON_MOB : CategoryDef.ICON_ITEM;
            iconValue = toMob ? "" : "minecraft:book";
            rebuildWidgets();
        }).bounds(l + 10, t + 64, 130, 18).build());

        if (CategoryDef.ICON_MOB.equals(iconType)) {
            DictionaryEntries.Entry chosen = DictionaryEntries.find(DictionaryEntries.all(), iconValue);
            Component label = chosen == null ? Component.translatable(LANG + "edit.cat.pick_mob")
                    : Component.literal(chosen.summary().name());
            addRenderableWidget(Button.builder(label, b -> {
                capture();
                minecraft.setScreen(new MobPickerScreen(this, Set.of(), key -> iconValue = key));
            }).bounds(l + 146, t + 64, panelW - 156, 18).build());
        } else {
            itemBox = addRenderableWidget(new EditBox(font, l + 146, t + 64, panelW - 156, 18, Component.empty()));
            itemBox.setMaxLength(128);
            itemBox.setHint(Component.translatable(LANG + "edit.cat.item.hint"));
            itemBox.setValue(iconValue);
            addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cat.from_hand"), b -> {
                ItemStack held = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
                if (!held.isEmpty()) {
                    iconValue = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
                    itemBox.setValue(iconValue);
                }
            }).bounds(l + 146, t + 86, 100, 16).build());
        }

        addRenderableWidget(Button.builder(
                Component.translatable(LANG + "edit.cat.vis." + visibility), b -> {
                    capture();
                    visibility = CategoryDef.ALWAYS.equals(visibility) ? CategoryDef.AFTER_KILL : CategoryDef.ALWAYS;
                    rebuildWidgets();
                }).bounds(l + 10, t + 126, panelW - 20, 18).build());
        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cat.parallax",
                Component.translatable(LANG + (parallax ? "nf.on" : "nf.off"))), b -> {
            capture();
            parallax = !parallax;
            rebuildWidgets();
        }).bounds(l + 10, t + 150, panelW - 20, 18).build());

        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.save"), b -> save())
                .bounds(l + 10, t + panelH - 26, 100, 18).build());
        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cancel"), b -> onClose())
                .bounds(l + panelW - 110, t + panelH - 26, 100, 18).build());
    }

    private void capture() {
        name = nameBox.getValue();
        if (itemBox != null) {
            iconValue = itemBox.getValue().trim();
        }
    }

    @Override
    public void resize(net.minecraft.client.Minecraft minecraft, int width, int height) {
        capture();
        super.resize(minecraft, width, height);
    }

    private void save() {
        capture();
        CompoundTag icon = new CompoundTag();
        icon.putString("type", iconType);
        icon.putString("value", iconValue);
        CompoundTag args = new CompoundTag();
        args.putString("name", name);
        args.put("icon", icon);
        args.putString("visibility", visibility);
        args.putBoolean("parallax", parallax);
        onClose();
        onSave.accept(args);
    }

    @Override
    protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int l = left();
        int t = top();
        g.drawString(font, Component.translatable(LANG + "edit.cat.name"), l + 10, t + 22, 0xB0B0B0);
        g.drawString(font, Component.translatable(LANG + "edit.cat.icon"), l + 10, t + 54, 0xB0B0B0);
        g.drawString(font, Component.translatable(LANG + "edit.cat.visibility"), l + 10, t + 115, 0xB0B0B0);

        // avatar preview
        Map<String, DictionaryEntries.Entry> byKey = new HashMap<>();
        for (DictionaryEntries.Entry e : DictionaryEntries.all()) {
            byKey.put(e.key(), e);
        }
        int px = l + 10;
        int py = t + 86;
        g.fill(px - 1, py - 1, px + 25, py + 25, 0xFF555555);
        g.fill(px, py, px + 24, py + 24, 0xFF000000);
        CategoryIcons.avatar(g, new CategoryDef.Icon(iconType, iconValue), byKey, px, py, 24);
    }
}
