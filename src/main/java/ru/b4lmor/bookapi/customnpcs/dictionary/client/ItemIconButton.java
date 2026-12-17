package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Small square button that renders a vanilla item icon. */
final class ItemIconButton extends AbstractWidget {
    private final ItemStack icon;
    private final Runnable onPress;
    private boolean selected;

    ItemIconButton(int x, int y, int size, ItemStack icon, Component tooltip, Runnable onPress) {
        super(x, y, size, size, tooltip);
        this.icon = icon.copy();
        this.onPress = onPress;
        setTooltip(Tooltip.create(tooltip));
    }

    ItemIconButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    boolean isSelected() {
        return selected;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int s = getWidth();
        int bg = selected ? 0xFF4A5C8C : (isHoveredOrFocused() ? 0xFF5A5A5A : 0xFF3A3A3A);
        int border = selected ? 0xFFE0C060 : (isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF8A8A8A);
        g.fill(x - 1, y - 1, x + s + 1, y + s + 1, border);
        g.fill(x, y, x + s, y + s, bg);
        g.renderItem(icon, x + (s - 16) / 2, y + (s - 16) / 2);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        onPress.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
