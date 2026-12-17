package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * The menu behind the gear icon: one button per registered {@link CardClientModule}. Picking one opens its editor;
 * when the editor saves, the data goes to the server and this menu keeps the new value for the next time it is opened.
 */
public final class CardSettingsScreen extends Screen {
    private static final int W = 240;
    private static final int ROW = 24;
    private static final String LANG = "bookuicustomnpcsdictionary.";

    private final Screen parent;
    private final String key;
    private final String entryName;
    private final CompoundTag raw;

    public CardSettingsScreen(Screen parent, String key, String entryName, CompoundTag modules) {
        super(Component.translatable(LANG + "card.title", entryName));
        this.parent = parent;
        this.key = key;
        this.entryName = entryName;
        this.raw = modules.copy();
    }

    private int panelHeight() {
        return 36 + CardClientModules.all().size() * ROW + 34;
    }

    @Override
    protected void init() {
        int left = (width - W) / 2;
        int top = (height - panelHeight()) / 2;
        int y = top + 30;
        for (CardClientModule module : CardClientModules.all()) {
            addRenderableWidget(Button.builder(module.title(), b -> open(module))
                    .bounds(left + 20, y, W - 40, 20).build());
            y += ROW;
        }
        addRenderableWidget(Button.builder(Component.translatable(LANG + "card.close"), b -> onClose())
                .bounds(left + 20, top + panelHeight() - 28, W - 40, 20).build());
    }

    private void open(CardClientModule module) {
        CompoundTag current = raw.contains(module.id(), Tag.TAG_COMPOUND)
                ? raw.getCompound(module.id()).copy() : new CompoundTag();
        minecraft.setScreen(module.createEditor(this, key, entryName, current, data -> {
            raw.put(module.id(), data);
            CardClient.save(key, module.id(), data);
        }));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int left = (width - W) / 2;
        int top = (height - panelHeight()) / 2;
        g.fill(0, 0, width, height, 0xA0000000);
        g.fill(left - 1, top - 1, left + W + 1, top + panelHeight() + 1, 0xFF555555);
        g.fill(left, top, left + W, top + panelHeight(), 0xFF1E1E1E);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, font.plainSubstrByWidth(title.getString(), W - 20), left + W / 2, top + 10, 0xFFFFFF);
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
