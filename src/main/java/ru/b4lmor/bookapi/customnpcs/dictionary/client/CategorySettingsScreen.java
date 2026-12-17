package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.util.HashSet;
import java.util.Set;

/**
 * The menu behind the gear in a category: name / icon / visibility, background, thread style,
 * card layout, adding a mob, and deleting. Admin only (the server checks again on every action).
 */
final class CategorySettingsScreen extends PanelScreen {
    private final String categoryId;
    private boolean confirmDelete;

    CategorySettingsScreen(Screen parent, String categoryId) {
        super(parent, Component.translatable(LANG + "cat.title",
                CategoryClient.find(categoryId) == null ? "?" : CategoryClient.find(categoryId).name()), 260, 214);
        this.categoryId = categoryId;
    }

    @Override
    protected void init() {
        CategoryDef def = CategoryClient.find(categoryId);
        if (def == null) {
            onClose();
            return;
        }
        int l = left();
        int t = top();
        int w = panelW - 20;
        int y = t + 24;

        addRenderableWidget(Button.builder(Component.translatable(LANG + "cat.main"), b ->
                minecraft.setScreen(new CategoryEditScreen(this, def, args -> {
                    args.putString("id", categoryId);
                    CategoryClient.send("update", args);
                }))).bounds(l + 10, y, w, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable(LANG + "cat.background"), b ->
                minecraft.setScreen(new BackgroundClientModule().createEditor(this, "", def.name(),
                        def.background().copy(), tag -> update("background", tag)))).bounds(l + 10, y, w, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable(LANG + "cat.links"), b ->
                minecraft.setScreen(new LinkStyleScreen(this, def.links(), tag -> update("links", tag))))
                .bounds(l + 10, y, w, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable(LANG + "cat.layout"), b -> {
            CategoryClient.layoutEdit = categoryId;
            minecraft.setScreen(parent); // back to the book: cards can now be dragged and linked there
        }).bounds(l + 10, y, w, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable(LANG + "cat.add_npc"), b -> {
            Set<String> inCategory = new HashSet<>();
            for (CategoryDef.Node n : def.nodes()) {
                inCategory.add(n.key());
            }
            minecraft.setScreen(new MobPickerScreen(this, inCategory, key -> {
                CompoundTag args = new CompoundTag();
                args.putString("mob", key);
                args.putString("id", categoryId);
                CategoryClient.send("assign", args);
            }));
        }).bounds(l + 10, y, w, 20).build());
        y += 28;
        addRenderableWidget(Button.builder(
                Component.translatable(LANG + (confirmDelete ? "cat.delete.confirm" : "cat.delete")), b -> {
                    if (!confirmDelete) {
                        confirmDelete = true;
                        rebuildWidgets();
                        return;
                    }
                    CompoundTag args = new CompoundTag();
                    args.putString("id", categoryId);
                    CategoryClient.send("delete", args);
                    if (categoryId.equals(CategoryClient.layoutEdit)) {
                        CategoryClient.layoutEdit = null;
                    }
                    minecraft.setScreen(parent);
                }).bounds(l + 10, y, w, 20).build());
        addRenderableWidget(Button.builder(Component.translatable(LANG + "card.close"), b -> onClose())
                .bounds(l + 10, t + panelH - 26, w, 18).build());
    }

    private void update(String field, CompoundTag value) {
        CompoundTag args = new CompoundTag();
        args.putString("id", categoryId);
        args.put(field, value);
        CategoryClient.send("update", args);
    }
}
