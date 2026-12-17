package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Small dark dialog used by the category editors: dimmed backdrop, bordered panel, title, and a way back to the
 * screen it was opened from. Subclasses add widgets in {@code init()} and optionally draw labels in
 * {@link #drawContent}. (The vanilla background is skipped on purpose: it would blur the book screen underneath.)
 */
abstract class PanelScreen extends Screen {
    protected static final String LANG = "bookuicustomnpcsdictionary.";

    protected final Screen parent;
    protected final int panelW;
    protected final int panelH;

    protected PanelScreen(Screen parent, Component title, int panelW, int panelH) {
        super(title);
        this.parent = parent;
        this.panelW = panelW;
        this.panelH = panelH;
    }

    protected final int left() {
        return (width - panelW) / 2;
    }

    protected final int top() {
        return (height - panelH) / 2;
    }

    /** Labels, previews: drawn after the widgets. */
    protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int l = left();
        int t = top();
        g.fill(0, 0, width, height, 0xA0000000);
        g.fill(l - 1, t - 1, l + panelW + 1, t + panelH + 1, 0xFF555555);
        g.fill(l, t, l + panelW, t + panelH, 0xFF1E1E1E);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, font.plainSubstrByWidth(title.getString(), panelW - 20), l + 10, t + 8, 0xFFFFFF);
        drawContent(g, mouseX, mouseY, partialTick);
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
