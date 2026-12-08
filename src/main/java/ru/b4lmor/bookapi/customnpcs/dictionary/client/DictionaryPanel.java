package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import ru.b4lmor.bookapi.api.client.PagePanel;
import ru.b4lmor.bookapi.api.client.widgets.EntityPreview;
import ru.b4lmor.bookapi.api.client.widgets.IconButton;
import ru.b4lmor.bookapi.api.client.widgets.PagedGrid;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.customnpcs.npcsync.client.ClientCloneCache;
import ru.b4lmor.customnpcs.npcsync.data.CloneSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The dictionary panel: a paged NPC grid plus a detailed entry with a 3D preview and drops.
 */
public final class DictionaryPanel extends PagePanel {
    private static final int COLS = 5;
    private static final int ROWS = 4;
    private static final int CELL = 25;
    private static final int GRID_X = 11;
    private static final int GRID_Y = 34;

    private static final int MODEL_X = 89;
    private static final int MODEL_Y = 27;
    private static final int MODEL_W = 47;
    private static final int MODEL_H = 55;
    private static final int TEXT_W = 72;

    private static final int MAX_DROPS = 10;

    // The book texture is dark grey, so the text has to be light to stay readable.
    private static final int TEXT = 0xE8E8E8;
    private static final int MUTED = 0xB0B0B0;
    private static final int NAME = 0xFFFFFF;

    private static final ResourceLocation QUESTION = ResourceLocation.fromNamespaceAndPath(
            BookUICustomNPCsDictionary.MODID, "textures/gui/question_mark.png");
    private static final ResourceLocation SLOT =
            ResourceLocation.withDefaultNamespace("recipe_book/slot_craftable");
    private static final ResourceLocation HEART_CONTAINER =
            ResourceLocation.withDefaultNamespace("hud/heart/container");
    private static final ResourceLocation HEART_FULL =
            ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation XP_ORB =
            ResourceLocation.withDefaultNamespace("textures/entity/experience_orb.png");
    private static final ResourceLocation BACK =
            ResourceLocation.withDefaultNamespace("recipe_book/page_backward");
    private static final ResourceLocation BACK_HIGHLIGHTED =
            ResourceLocation.withDefaultNamespace("recipe_book/page_backward_highlighted");

    public static final class State {
        public String query = "";
        public int page;
        public String selected;
    }

    private State st;
    private EditBox search;
    private IconButton back;
    private PagedGrid<DictionaryEntries.Entry> grid;

    private List<DictionaryEntries.Entry> shown = List.of();
    private DictionaryEntries.Entry selectedEntry;
    private int mouseX;
    private int mouseY;

    @Override
    protected void init() {
        st = ctx().state(State.class, State::new);
        Font font = Minecraft.getInstance().font;

        search = addChild(new EditBox(font, ctx().x() + 11, ctx().y() + 20, 125, 13,
                Component.empty()));
        search.setMaxLength(50);
        search.setHint(Component.translatable("gui.recipebook.search_hint")
                .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        search.setValue(st.query == null ? "" : st.query);
        search.setResponder(value -> {
            st.query = value;
            st.page = 0;
        });

        back = addChild(new IconButton(
                ctx().x() + 7, ctx().y() + 8, 12, 17, BACK, BACK_HIGHLIGHTED,
                Component.translatable("bookuicustomnpcsdictionary.back"),
                this::closeDetails));

        grid = new PagedGrid<>(ctx(),
                ctx().x() + GRID_X, ctx().y() + GRID_Y, COLS, ROWS, CELL,
                this::renderGridCell,
                this::openEntry,
                this::entryTooltip);

        if (st.selected != null) {
            DictionaryEntries.Entry entry = DictionaryEntries.find(DictionaryEntries.all(), st.selected);
            if (entry == null || !entry.known()) {
                st.selected = null;
            }
        }
        layout();
    }

    @Override
    protected void onShown() {
        DictionaryEntries.requestIfStale();
    }

    @Override
    protected void onHidden() {
        search.setFocused(false);
    }

    private void layout() {
        boolean detail = st.selected != null;
        search.visible = !detail;
        back.visible = detail;
        if (detail) {
            search.setFocused(false);
        }
    }

    private boolean detailOpen() {
        return st.selected != null;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;

        List<DictionaryEntries.Entry> all = DictionaryEntries.all();
        selectedEntry = st.selected == null ? null : DictionaryEntries.find(all, st.selected);
        if (selectedEntry != null && !selectedEntry.known()) {
            selectedEntry = null;
        }
        if (selectedEntry == null) {
            st.selected = null;
        }

        if (selectedEntry == null) {
            List<DictionaryEntries.Entry> filtered = DictionaryEntries.filter(all, st.query);
            if (!filtered.equals(shown)) {
                shown = filtered;
                grid.setItems(shown);
            }
            grid.setPage(st.page);
            renderList(g, all, mouseX, mouseY);
            st.page = grid.page();
        } else {
            renderDetail(g, selectedEntry, mouseX, mouseY);
        }

        layout();
    }

    private void renderList(GuiGraphics g, List<DictionaryEntries.Entry> all, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("bookuicustomnpcsdictionary.page.dictionary"),
                ctx().x() + 11, ctx().y() + 9, TEXT, false);

        grid.render(g, mouseX, mouseY);

        if (all.isEmpty()) {
            Component message = DictionaryEntries.isLoading()
                    ? Component.translatable("bookuicustomnpcsdictionary.loading")
                    : Component.translatable("bookuicustomnpcsdictionary.empty");
            drawCenteredWrapped(g, font, message, ctx().y() + 76, MUTED);
        } else if (shown.isEmpty()) {
            drawCenteredWrapped(g, font, Component.translatable("bookuicustomnpcsdictionary.not_found"),
                    ctx().y() + 76, MUTED);
        }
    }

    private void renderDetail(GuiGraphics g, DictionaryEntries.Entry entry, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CloneSummary summary = entry.summary();

        g.drawString(font, Component.translatable("bookuicustomnpcsdictionary.entry"),
                ctx().x() + 23, ctx().y() + 10, TEXT, false);

        // Name (up to two lines) and title.
        int ty = ctx().y() + 29;
        List<FormattedCharSequence> nameLines =
                font.split(Component.literal(summary.name()), TEXT_W);
        for (int i = 0; i < Math.min(2, nameLines.size()); i++) {
            g.drawString(font, nameLines.get(i), ctx().x() + 11, ty, NAME, false);
            ty += 9;
        }

        String title = summary.title();
        if (title != null && !title.isBlank()) {
            List<FormattedCharSequence> titleLines =
                    font.split(Component.literal(title).withStyle(ChatFormatting.ITALIC), TEXT_W);
            if (!titleLines.isEmpty()) {
                g.drawString(font, titleLines.get(0), ctx().x() + 11, ctx().y() + 49, MUTED, false);
            }
        }

        renderModelFrame(g, entry);

        // Health.
        int hy = ctx().y() + 62;
        g.blitSprite(HEART_CONTAINER, ctx().x() + 11, hy, 9, 9);
        g.blitSprite(HEART_FULL, ctx().x() + 11, hy, 9, 9);
        g.drawString(font, Integer.toString(summary.maxHealth()), ctx().x() + 24, hy + 1, TEXT, false);

        // XP.
        int ey = ctx().y() + 73;
        String exp = summary.maxExp() == 0
                ? "0"
                : (summary.minExp() == summary.maxExp()
                        ? Integer.toString(summary.minExp())
                        : summary.minExp() + "–" + summary.maxExp());
        g.setColor(0.7f, 1.0f, 0.2f, 1.0f);
        g.blit(XP_ORB, ctx().x() + 10, ey, 11, 11, 0, 0, 16, 16, 64, 64);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        g.drawString(font, exp, ctx().x() + 24, ey + 2, TEXT, false);

        renderDrops(g, entry, mouseX, mouseY);
    }

    private void renderModelFrame(GuiGraphics g, DictionaryEntries.Entry entry) {
        int fx = ctx().x() + MODEL_X;
        int fy = ctx().y() + MODEL_Y;

        g.fill(fx, fy, fx + MODEL_W, fy + MODEL_H, 0xFF373737);
        g.fill(fx + 1, fy + 1, fx + MODEL_W - 1, fy + MODEL_H - 1, 0xFF8B8B8B);
        g.fill(fx + 1, fy + 1, fx + MODEL_W - 1, fy + 2, 0xFF5A5A5A);
        g.fill(fx + 1, fy + 1, fx + 2, fy + MODEL_H - 1, 0xFF5A5A5A);

        LivingEntity entity = ClientCloneCache.entity(entry.tab(), entry.summary().id());
        if (entity != null) {
            float cx = fx + MODEL_W / 2f;
            float cy = fy + MODEL_H / 2f;
            EntityPreview.render(g,
                    fx + 2, fy + 2, fx + MODEL_W - 2, fy + MODEL_H - 2, 3,
                    entity, DictionaryMobLooks.lookX(entry.key(), entity, cx), cy);
        } else {
            renderQuestion(g, fx + (MODEL_W - 16) / 2, fy + (MODEL_H - 16) / 2);
        }
    }

    private void renderDrops(GuiGraphics g, DictionaryEntries.Entry entry, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        List<CloneSummary.Drop> drops = entry.summary().drops();

        g.drawString(font, Component.translatable("bookuicustomnpcsdictionary.drops"),
                ctx().x() + 11, ctx().y() + 87, TEXT, false);

        if (drops.isEmpty()) {
            g.drawString(font, "—", ctx().x() + 11, ctx().y() + 100, MUTED, false);
            return;
        }

        int known = 0;
        for (CloneSummary.Drop drop : drops) {
            if (DictionaryClientData.isDropKnown(entry.key(), drop.stack())) {
                known++;
            }
        }
        String count = known + "/" + drops.size();
        g.drawString(font, count, ctx().x() + 136 - font.width(count), ctx().y() + 87, MUTED, false);

        for (int i = 0; i < Math.min(drops.size(), MAX_DROPS); i++) {
            CloneSummary.Drop drop = drops.get(i);
            ItemStack stack = drop.stack();
            int dx = ctx().x() + 11 + CELL * (i % COLS);
            int dy = ctx().y() + 100 + CELL * (i / COLS);

            g.blitSprite(SLOT, dx, dy, CELL, CELL);

            boolean dropKnown = DictionaryClientData.isDropKnown(entry.key(), stack);
            if (dropKnown) {
                drawDropRarityBorder(g, dx, dy, CELL, drop.chance());
            }

            if (dropKnown) {
                g.renderItem(stack, dx + 4, dy + 4);
                g.renderItemDecorations(font, stack, dx + 4, dy + 4);
            } else {
                renderQuestion(g, dx + 4, dy + 4);
            }

            if (mouseX >= dx && mouseX < dx + CELL && mouseY >= dy && mouseY < dy + CELL) {
                g.fill(dx, dy, dx + CELL, dy + CELL, 0x30FFFFFF);
                if (DictionaryClientData.isDropKnown(entry.key(), stack)) {
                    List<Component> lines = new ArrayList<>(
                            Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
                    lines.add(Component.translatable("bookuicustomnpcsdictionary.drop.chance",
                            formatChance(drop.chance())).withStyle(ChatFormatting.GOLD));
                    ctx().tooltip(lines);
                } else {
                    ctx().tooltip(List.of(
                            Component.translatable("bookuicustomnpcsdictionary.drop.unknown"),
                            Component.translatable("bookuicustomnpcsdictionary.drop.unknown.hint")
                                    .withStyle(ChatFormatting.GRAY)));
                }
            }
        }
    }

    private void drawDropRarityBorder(GuiGraphics g, int x, int y, int size, double chance) {
        int color = rarityColor(chance);
        // 1px outline, shifted inward on bottom/right to keep the slot's original shadow pixels.
        g.fill(x, y, x + size - 1, y + 1, color);                 // top
        g.fill(x, y + size - 2, x + size - 1, y + size - 1, color); // bottom
        g.fill(x, y + 1, x + 1, y + size - 2, color);             // left
        g.fill(x + size - 2, y + 1, x + size - 1, y + size - 1, color); // right
    }

    private static int rarityColor(double chance) {
        if (chance <= 5.0) {
            return 0xFFD05090; // special: magenta
        }
        if (chance <= 10.0) {
            return 0xFF4A9FE8; // rare: blue
        }
        return 0xFF8A8A8A;     // normal
    }

    private void renderGridCell(GuiGraphics g, DictionaryEntries.Entry entry, int x, int y, int size) {
        if (!entry.known()) {
            renderQuestion(g, x + (size - 16) / 2, y + (size - 16) / 2);
            return;
        }

        LivingEntity entity = ClientCloneCache.entity(entry.tab(), entry.summary().id());
        if (entity == null) {
            renderQuestion(g, x + (size - 16) / 2, y + (size - 16) / 2);
            return;
        }
        float cx = x + size / 2f;
        float cy = y + size / 2f;
        EntityPreview.render(g, x + 2, y + 2, x + size - 2, y + size - 2, 2,
                entity, DictionaryMobLooks.lookX(entry.key(), entity, cx), cy);
    }

    private List<Component> entryTooltip(DictionaryEntries.Entry entry) {
        if (!entry.known()) {
            return List.of(
                    Component.translatable("bookuicustomnpcsdictionary.entry.unknown"),
                    Component.translatable("bookuicustomnpcsdictionary.entry.unknown.hint")
                            .withStyle(ChatFormatting.GRAY));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(entry.summary().name()).withStyle(ChatFormatting.BOLD));
        String title = entry.summary().title();
        if (title != null && !title.isBlank()) {
            lines.add(Component.literal(title).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        lines.add(Component.translatable("bookuicustomnpcsdictionary.entry.open")
                .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private void openEntry(DictionaryEntries.Entry entry) {
        if (!entry.known()) {
            return;
        }
        st.selected = entry.key();
        selectedEntry = entry;
        st.page = grid.page();
        layout();
    }

    private void closeDetails() {
        st.selected = null;
        selectedEntry = null;
        layout();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!detailOpen() && grid.mouseClicked(mouseX, mouseY, button)) {
            // The grid owns the page after the click; keep the persistent state in sync before
            // the next render resets the grid from it.
            st.page = grid.page();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!detailOpen() && grid.mouseScrolled(mouseX, mouseY, scrollY)) {
            st.page = grid.page();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void renderQuestion(GuiGraphics g, int x, int y) {
        // The source texture is 32x32; scale the whole image down into a 16x16 area.
        g.blit(QUESTION, x, y, 16, 16, 0, 0, 32, 32, 32, 32);
    }

    private void drawCenteredWrapped(GuiGraphics g, Font font, Component text, int centerY, int color) {
        List<FormattedCharSequence> lines = font.split(text, ctx().width() - 12);
        int y = centerY - (lines.size() - 1) * font.lineHeight / 2;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, ctx().x() + (ctx().width() - font.width(line)) / 2, y, color, false);
            y += font.lineHeight;
        }
    }

    private static String formatChance(float chance) {
        if (Math.abs(chance - Math.round(chance)) < 0.01f) {
            return Integer.toString(Math.round(chance));
        }
        return String.format(Locale.ROOT, "%.1f", chance);
    }
}
