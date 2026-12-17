package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import ru.b4lmor.bookapi.api.client.PagePanel;
import ru.b4lmor.bookapi.api.client.widgets.EntityPreview;
import ru.b4lmor.bookapi.api.client.widgets.IconButton;
import ru.b4lmor.bookapi.api.client.widgets.PagedGrid;
import ru.b4lmor.bookapi.api.client.widgets.ScrollArea;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.InfoView;
import ru.b4lmor.customnpcs.npcsync.client.ClientCloneCache;
import ru.b4lmor.customnpcs.npcsync.data.CloneSummary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The dictionary panel: a paged NPC grid plus a detailed entry with a 3D preview and drops.
 */
public final class DictionaryPanel extends PagePanel {
    /**
     * The panel bound to the current screen. {@link AbstractContainerScreen#mouseDragged} swallows every drag
     * before it can reach a panel, so {@link DictionaryClientEvents} forwards them here instead.
     */
    private static DictionaryPanel activePanel;

    private static final int COLS = 5;
    private static final int ROWS = 4;
    private static final int CELL = 25;
    private static final int GRID_X = 11;
    private static final int GRID_Y = 34;

    private static final int MODEL_X = 89;
    private static final int MODEL_Y = 27;
    private static final int MODEL_W = 47;
    private static final int MODEL_H = 45;
    private static final int TEXT_W = 72;

    private static final int MAX_DROPS = 10;

    // The book texture is dark grey, so the text has to be light to stay readable.
    private static final int TEXT = 0xE8E8E8;
    private static final int MUTED = 0xB0B0B0;
    private static final int NAME = 0xFFFFFF;
    private static final int HEADER = 0xE0C080;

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
    // textures/gui/sprites/gear.png and gear_highlighted.png
    private static final ResourceLocation GEAR =
            ResourceLocation.fromNamespaceAndPath(BookUICustomNPCsDictionary.MODID, "gear");
    private static final ResourceLocation GEAR_HIGHLIGHTED =
            ResourceLocation.fromNamespaceAndPath(BookUICustomNPCsDictionary.MODID, "gear_highlighted");

    // textures/gui/sprites/book.png and book_highlighted.png
    private static final ResourceLocation BOOK =
            ResourceLocation.fromNamespaceAndPath(BookUICustomNPCsDictionary.MODID, "book");
    private static final ResourceLocation BOOK_HIGHLIGHTED =
            ResourceLocation.fromNamespaceAndPath(BookUICustomNPCsDictionary.MODID, "book_highlighted");

    /** Main page: the categories. */
    private static final int VIEW_ROOT = 0;
    /** The graph of one category. */
    private static final int VIEW_CATEGORY = 1;
    /** Every mob in a paged grid (admins; and everyone while no category exists). */
    private static final int VIEW_ALL = 2;

    private static final int TAB_DROPS = 0;
    private static final int TAB_INFO = 1;

    public static final class State {
        public String query = "";
        public int page;
        public String selected;
        /** Which part of the entry card is open: drops or info (location / description / lore). */
        public int detailTab;
        /** Which page is open below the entry card: categories, one category, or all mobs. */
        public int view;
        /** Id of the open category (when {@code view} is the category graph). */
        public String category;
    }

    private State st;
    private EditBox search;
    private IconButton back;
    private IconButton gear;
    private IconButton book;
    // layout mode is toggled by the compass side button (no separate OK button)
    private ItemIconButton catMainBtn;
    private ItemIconButton catBgBtn;
    private ItemIconButton catLinksBtn;
    private ItemIconButton catLayoutBtn;
    private ItemIconButton catAddBtn;
    private ItemIconButton catDeleteBtn;
    private ItemIconButton catNewBtn;
    private boolean catDeleteArmed;
    private String catDeleteArmedFor;
    private CategoryPane pane;
    private CategoryDef currentCategory;
    private Map<String, DictionaryEntries.Entry> byKey = new HashMap<>();
    private ScrollArea infoScroll;
    private String infoScrollKey;
    private int tabDropsX0;
    private int tabDropsX1;
    private int tabInfoX0;
    private int tabInfoX1;
    private PagedGrid<DictionaryEntries.Entry> grid;

    private List<DictionaryEntries.Entry> shown = List.of();
    private DictionaryEntries.Entry selectedEntry;
    private int mouseX;
    private int mouseY;
    private AbstractContainerScreen<?> hostScreen;
    private boolean visible;

    @Override
    protected void init() {
        st = ctx().state(State.class, State::new);
        activePanel = this;
        hostScreen = ctx().screen();
        Font font = Minecraft.getInstance().font;

        // Right of the back button (x+7..x+19), aligned with the category title.
        search = addChild(new EditBox(font, ctx().x() + 23, ctx().y() + 20, ctx().width() - 23 - 11, 13,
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
                this::goBack));

        gear = addChild(new IconButton(
                ctx().x() - 16, ctx().y() + 20, 12, 12, GEAR, GEAR_HIGHLIGHTED,
                Component.translatable("bookuicustomnpcsdictionary.gear"),
                this::openSettings));
        book = addChild(new IconButton(
                ctx().x() + ctx().width() - 21, ctx().y() + 8, 12, 12, BOOK, BOOK_HIGHLIGHTED,
                Component.translatable("bookuicustomnpcsdictionary.view_all"),
                this::openAllMobs));
        pane = new CategoryPane(ctx());

        // Category settings as separate icon buttons to the left of the book (outside the page).
        int bx = ctx().x() - 24;
        int by = ctx().y() + 20;
        int bs = 20;
        int step = bs + 3; // 20px button + 1px border on each side + 1px visible gap
        catMainBtn = addChild(new ItemIconButton(bx, by, bs, new ItemStack(net.minecraft.world.item.Items.WRITABLE_BOOK),
                Component.translatable("bookuicustomnpcsdictionary.cat.main.tip"), this::openCategoryMain));
        catBgBtn = addChild(new ItemIconButton(bx, by + step, bs, new ItemStack(net.minecraft.world.item.Items.PAINTING),
                Component.translatable("bookuicustomnpcsdictionary.cat.background.tip"), this::openCategoryBackground));
        catLinksBtn = addChild(new ItemIconButton(bx, by + step * 2, bs, new ItemStack(net.minecraft.world.item.Items.LEAD),
                Component.translatable("bookuicustomnpcsdictionary.cat.links.tip"), this::openCategoryLinks));
        catLayoutBtn = addChild(new ItemIconButton(bx, by + step * 3, bs, new ItemStack(net.minecraft.world.item.Items.COMPASS),
                Component.translatable("bookuicustomnpcsdictionary.cat.layout.tip"), this::toggleCategoryLayout));
        catAddBtn = addChild(new ItemIconButton(bx, by + step * 4, bs, new ItemStack(net.minecraft.world.item.Items.NAME_TAG),
                Component.translatable("bookuicustomnpcsdictionary.cat.add_npc.tip"), this::openCategoryAddNpc));
        catDeleteBtn = addChild(new ItemIconButton(bx, by + step * 5, bs, new ItemStack(net.minecraft.world.item.Items.BARRIER),
                Component.translatable("bookuicustomnpcsdictionary.cat.delete.tip"), this::deleteCategory));

        // Create-category button on the category list (root) page.
        catNewBtn = addChild(new ItemIconButton(ctx().x() - 24, ctx().y() + 20, bs, new ItemStack(net.minecraft.world.item.Items.OAK_SIGN),
                Component.translatable("bookuicustomnpcsdictionary.cat.new.tip"), this::openCategoryCreate));
        // Full-card area for the Info view (replaces the normal entry layout).
        infoScroll = new ScrollArea(ctx().x() + 11, ctx().y() + 46,
                ctx().width() - 22, Math.max(24, ctx().height() - 46 - 10));
        infoScrollKey = null;

        grid = new PagedGrid<>(ctx(),
                ctx().x() + GRID_X, ctx().y() + GRID_Y, COLS, ROWS, CELL,
                this::renderGridCell,
                this::openEntry,
                this::entryTooltip);

        if (st.selected != null) {
            DictionaryEntries.Entry entry = DictionaryEntries.find(DictionaryEntries.all(), st.selected);
            // Admins may inspect any saved mob (they name them in the "add mob" picker anyway).
            if (entry == null || (!entry.known() && !CategoryClient.admin())) {
                st.selected = null;
            }
        }
        layout();
        requestLore();
    }

    @Override
    protected void onShown() {
        activePanel = this;
        DictionaryEntries.requestIfStale();
        requestLore();
    }

    @Override
    protected void onHidden() {
        visible = false;
        if (activePanel == this) {
            activePanel = null;
        }
        search.setFocused(false);
    }

    /** @return the visible panel bound to this screen, or null. */
    static DictionaryPanel activeOn(Screen screen) {
        DictionaryPanel panel = activePanel;
        return panel != null && panel.visible && panel.hostScreen == screen ? panel : null;
    }

    static void clearActive() {
        activePanel = null;
    }

    private void layout() {
        boolean detail = st.selected != null;
        int view = view();
        boolean admin = CategoryClient.admin();
        boolean categoryView = !detail && view == VIEW_CATEGORY;
        boolean rootView = !detail && view == VIEW_ROOT;
        boolean legacyAll = CategoryClient.legacyGrid() && !CategoryClient.admin();
        search.visible = !detail && view == VIEW_ALL;
        back.visible = detail || (view != VIEW_ROOT && !legacyAll);
        back.setY(ctx().y() + (categoryView ? 10 : 8));
        book.visible = !detail && view == VIEW_ROOT && admin;
        gear.visible = detail && canEditSelected(); // category settings moved to side buttons

        boolean showCat = categoryView && admin && currentCategory != null;
        if (catMainBtn != null) {
            catMainBtn.visible = showCat;
            catBgBtn.visible = showCat;
            catLinksBtn.visible = showCat;
            catLayoutBtn.visible = showCat;
            catAddBtn.visible = showCat;
            catDeleteBtn.visible = showCat;
            catNewBtn.visible = rootView && admin;
            if (showCat) {
                if (catDeleteArmedFor == null || !catDeleteArmedFor.equals(currentCategory.id())) {
                    catDeleteArmed = false;
                    catDeleteArmedFor = currentCategory == null ? null : currentCategory.id();
                }
                catLayoutBtn.selected(layoutEditing());
                catDeleteBtn.selected(catDeleteArmed);
            } else {
                catLayoutBtn.selected(false);
                catDeleteBtn.selected(false);
            }
        }
        if (!search.visible) {
            search.setFocused(false);
        }
    }

    /**
     * The page below the entry card. Admins always start on the categories page (so they can create
     * one). Non-admins fall back to the plain mob list only when the server has confirmed there are
     * no categories at all (avoid flashing the mob list before the first categories sync arrives).
     */
    private int view() {
        if (CategoryClient.legacyGrid() && CategoryClient.loaded() && !CategoryClient.admin()) {
            return VIEW_ALL;
        }
        return st.view;
    }

    private boolean layoutEditing() {
        return currentCategory != null && CategoryClient.admin()
                && currentCategory.id().equals(CategoryClient.layoutEdit);
    }

    private void openCategory(String id) {
        st.view = VIEW_CATEGORY;
        st.category = id;
        CategoryClient.layoutEdit = null;
        catDeleteArmed = false;
        catDeleteArmedFor = id;
        pane.resetInteraction();
        layout();
    }

    private void openAllMobs() {
        st.view = VIEW_ALL;
        st.page = 0;
        layout();
    }

    private void openCategoryCreate() {
        if (!CategoryClient.admin()) return;
        Minecraft.getInstance().setScreen(new CategoryEditScreen(ctx().screen(), null, args -> {
            CategoryClient.send("create", args);
        }));
    }

    /** Back: entry card -> the page it was opened from; category / all mobs -> the category list. */
    private void goBack() {
        if (st.selected != null) {
            closeDetails();
            return;
        }
        CategoryClient.layoutEdit = null;
        catDeleteArmed = false;
        pane.resetInteraction();
        st.view = VIEW_ROOT;
        st.category = null;
        layout();
    }

    private void renderCategoryView(GuiGraphics g, int mouseX, int mouseY) {
        currentCategory = CategoryClient.find(st.category);
        if (currentCategory == null) { // deleted, or hidden from this player again
            st.view = VIEW_ROOT;
            st.category = null;
            CategoryClient.layoutEdit = null;
            pane.resetInteraction();
            pane.renderRoot(g, mouseX, mouseY, byKey);
            return;
        }
        Font font = Minecraft.getInstance().font;
        int titleX = ctx().x() + 23;
        int titleMaxX = ctx().x() + ctx().width() - 8;
        String fullTitle = currentCategory.name();
        List<FormattedCharSequence> lines = font.split(Component.literal(fullTitle), titleMaxX - titleX);
        int maxLines = 2;
        int lineCount = Math.min(lines.size(), maxLines);
        int headerTop = ctx().y() + 8;
        int headerH = 20; // matches category viewport top (ctx.y + 28)
        int ty = headerTop + Math.max(0, (headerH - lineCount * font.lineHeight) / 2);
        int titleTop = ty;
        for (int i = 0; i < lineCount; i++) {
            if (i == maxLines - 1 && lines.size() > maxLines) {
                // take text after first line and ellipsize to fit
                String first = plainFromSeq(lines.get(0));
                String remaining = fullTitle.startsWith(first) ? fullTitle.substring(first.length()).trim() : fullTitle;
                g.drawString(font, Component.literal(trimToWidth(font, remaining, titleMaxX - titleX)), titleX, ty, TEXT, false);
            } else {
                g.drawString(font, lines.get(i), titleX, ty, TEXT, false);
            }
            ty += font.lineHeight;
        }
        int hoverBottom = titleTop + lineCount * font.lineHeight;
        if (mouseX >= titleX && mouseX < titleMaxX && mouseY >= titleTop - 1 && mouseY < hoverBottom
                && (lines.size() > maxLines || font.width(fullTitle) > titleMaxX - titleX)) {
            ctx().tooltip(List.of(Component.literal(fullTitle)));
        }
        pane.renderCategory(g, mouseX, mouseY, currentCategory, byKey, layoutEditing());
    }

    private void openCategoryMain() {
        CategoryDef def = currentCategory;
        if (def == null || !CategoryClient.admin()) return;
        Minecraft.getInstance().setScreen(new CategoryEditScreen(ctx().screen(), def, args -> {
            args.putString("id", def.id());
            CategoryClient.send("update", args);
        }));
    }

    private void openCategoryBackground() {
        CategoryDef def = currentCategory;
        if (def == null || !CategoryClient.admin()) return;
        Minecraft.getInstance().setScreen(new BackgroundClientModule().createEditor(ctx().screen(), "", def.name(),
                def.background().copy(), tag -> {
                    net.minecraft.nbt.CompoundTag args = new net.minecraft.nbt.CompoundTag();
                    args.putString("id", def.id());
                    args.put("background", tag);
                    CategoryClient.send("update", args);
                }));
    }

    private void openCategoryLinks() {
        CategoryDef def = currentCategory;
        if (def == null || !CategoryClient.admin()) return;
        Minecraft.getInstance().setScreen(new LinkStyleScreen(ctx().screen(), def.links(), tag -> {
            net.minecraft.nbt.CompoundTag args = new net.minecraft.nbt.CompoundTag();
            args.putString("id", def.id());
            args.put("links", tag);
            CategoryClient.send("update", args);
        }));
    }

    private void toggleCategoryLayout() {
        CategoryDef def = currentCategory;
        if (def == null || !CategoryClient.admin()) return;
        if (layoutEditing()) {
            CategoryClient.layoutEdit = null;
        } else {
            CategoryClient.layoutEdit = def.id();
            pane.resetInteraction();
            showLayoutHintToast();
        }
        catDeleteArmed = false;
        layout();
    }

    private void showLayoutHintToast() {
        Minecraft mc = Minecraft.getInstance();
        SystemToast.addOrUpdate(mc.getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.translatable("bookuicustomnpcsdictionary.category.layout_toast.title"),
                Component.translatable("bookuicustomnpcsdictionary.category.layout_toast"));
    }

    private void openCategoryAddNpc() {
        CategoryDef def = currentCategory;
        if (def == null || !CategoryClient.admin()) return;
        java.util.Set<String> inCategory = new java.util.HashSet<>();
        for (CategoryDef.Node n : def.nodes()) {
            inCategory.add(n.key());
        }
        Minecraft.getInstance().setScreen(new MobPickerScreen(ctx().screen(), inCategory, key -> {
            net.minecraft.nbt.CompoundTag args = new net.minecraft.nbt.CompoundTag();
            args.putString("mob", key);
            args.putString("id", def.id());
            CategoryClient.send("assign", args);
        }));
    }

    private void deleteCategory() {
        CategoryDef def = currentCategory;
        if (def == null || !CategoryClient.admin()) return;
        if (!catDeleteArmed || catDeleteArmedFor == null || !catDeleteArmedFor.equals(def.id())) {
            catDeleteArmed = true;
            catDeleteArmedFor = def.id();
            Minecraft mc = Minecraft.getInstance();
            SystemToast.addOrUpdate(mc.getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                    Component.translatable("bookuicustomnpcsdictionary.cat.delete.confirm.short"),
                    Component.translatable("bookuicustomnpcsdictionary.cat.delete.tip_confirm"));
            layout();
            return;
        }
        net.minecraft.nbt.CompoundTag args = new net.minecraft.nbt.CompoundTag();
        args.putString("id", def.id());
        CategoryClient.send("delete", args);
        if (def.id().equals(CategoryClient.layoutEdit)) {
            CategoryClient.layoutEdit = null;
        }
        catDeleteArmed = false;
        st.view = VIEW_ROOT;
        st.category = null;
        pane.resetInteraction();
        layout();
    }

    private boolean detailOpen() {
        return st.selected != null;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        visible = true;
        this.mouseX = mouseX;
        this.mouseY = mouseY;

        List<DictionaryEntries.Entry> all = DictionaryEntries.all();
        selectedEntry = st.selected == null ? null : DictionaryEntries.find(all, st.selected);
        if (selectedEntry != null && !selectedEntry.known() && !CategoryClient.admin()) {
            selectedEntry = null;
        }
        if (selectedEntry == null) {
            st.selected = null;
        }

        Map<String, DictionaryEntries.Entry> index = new HashMap<>();
        for (DictionaryEntries.Entry e : all) {
            index.put(e.key(), e);
        }
        byKey = index;

        if (selectedEntry != null) {
            renderDetail(g, selectedEntry, mouseX, mouseY);
        } else if (view() == VIEW_ROOT) {
            pane.renderRoot(g, mouseX, mouseY, byKey);
        } else if (view() == VIEW_CATEGORY) {
            renderCategoryView(g, mouseX, mouseY);
        } else {
            List<DictionaryEntries.Entry> filtered = DictionaryEntries.filter(all, st.query);
            if (!filtered.equals(shown)) {
                shown = filtered;
                grid.setItems(shown);
            }
            grid.setPage(st.page);
            renderList(g, all, mouseX, mouseY);
            st.page = grid.page();
        }

        layout();
    }

    private void renderList(GuiGraphics g, List<DictionaryEntries.Entry> all, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("bookuicustomnpcsdictionary.page.dictionary"),
                ctx().x() + 23, ctx().y() + 9, TEXT, false);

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

    private static final int DETAIL_TABS_Y = 30; // relative to panel top, always fixed

    private void renderDetail(GuiGraphics g, DictionaryEntries.Entry entry, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CloneSummary summary = entry.summary();

        // Admin-chosen card background (module "background"), behind everything else.
        CardClient.renderBackground(entry.key(), g,
                ctx().x() + 4, ctx().y() + 4, ctx().width() - 8, ctx().height() - 8);

        // Tabs are always at the top (same position in both views).
        int tabsY = ctx().y() + DETAIL_TABS_Y;
        Component name = CardClient.formatName(entry.key(), Component.literal(summary.name()));
        int nameX = ctx().x() + 23;
        int nameMaxX = ctx().x() + ctx().width() - 8;
        Component shownName = ellipsize(font, name, nameMaxX - nameX);
        g.drawString(font, shownName, nameX, ctx().y() + 10, NAME, false);
        if (mouseX >= nameX && mouseX < nameMaxX && mouseY >= ctx().y() + 8 && mouseY < ctx().y() + 20
                && font.width(name) > nameMaxX - nameX) {
            ctx().tooltip(List.of(name));
        }
        renderTabs(g, font, mouseX, mouseY, tabsY);

        if (st.detailTab == TAB_INFO) {
            renderInfo(g, font, entry, mouseX, mouseY);
            return;
        }

        // General view: title + stats + model + drops.
        int top = ctx().y() + 46;
        String title = summary.title();
        if (title != null && !title.isBlank()) {
            Component titleComp = Component.literal(title).withStyle(ChatFormatting.ITALIC);
            g.drawString(font, ellipsize(font, titleComp, TEXT_W), ctx().x() + 11, top + 26, MUTED, false);
            int tx = ctx().x() + 11;
            int ty = top + 26;
            if (mouseX >= tx && mouseX < tx + TEXT_W && mouseY >= ty && mouseY < ty + font.lineHeight
                    && font.width(titleComp) > TEXT_W) {
                ctx().tooltip(List.of(titleComp));
            }
        }

        // Stats right under tabs (left column).
        int hy = top;
        g.blitSprite(HEART_CONTAINER, ctx().x() + 11, hy, 9, 9);
        g.blitSprite(HEART_FULL, ctx().x() + 11, hy, 9, 9);
        g.drawString(font, Integer.toString(summary.maxHealth()), ctx().x() + 24, hy + 1, TEXT, false);

        int ey = top + 12;
        String exp = summary.maxExp() == 0
                ? "0"
                : (summary.minExp() == summary.maxExp()
                        ? Integer.toString(summary.minExp())
                        : summary.minExp() + "–" + summary.maxExp());
        g.setColor(0.7f, 1.0f, 0.2f, 1.0f);
        g.blit(XP_ORB, ctx().x() + 10, ey, 11, 11, 0, 0, 16, 16, 64, 64);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        g.drawString(font, exp, ctx().x() + 24, ey + 2, TEXT, false);

        renderModelFrameAt(g, entry, ctx().x() + MODEL_X, top);

        renderDrops(g, entry, mouseX, mouseY, ctx().y() + 104);
    }

    private void renderModelFrameAt(GuiGraphics g, DictionaryEntries.Entry entry, int fx, int fy) {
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

    private void renderDrops(GuiGraphics g, DictionaryEntries.Entry entry, int mouseX, int mouseY, int startY) {
        Font font = Minecraft.getInstance().font;
        List<CloneSummary.Drop> drops = entry.summary().drops();

        Component header = Component.translatable("bookuicustomnpcsdictionary.drops");
        g.drawString(font, header, ctx().x() + 11, startY - 11, TEXT, false);

        if (drops.isEmpty()) {
            g.drawString(font, "—", ctx().x() + 11, startY + 2, MUTED, false);
            return;
        }

        int known = 0;
        for (CloneSummary.Drop drop : drops) {
            if (DictionaryClientData.isDropKnown(entry.key(), drop.stack())) {
                known++;
            }
        }
        String count = known + "/" + drops.size();
        int countX = ctx().x() + 11 + font.width(header) + 6;
        g.drawString(font, count, countX, startY - 11, MUTED, false);

        for (int i = 0; i < Math.min(drops.size(), MAX_DROPS); i++) {
            CloneSummary.Drop drop = drops.get(i);
            ItemStack stack = drop.stack();
            int dx = ctx().x() + 11 + CELL * (i % COLS);
            int dy = startY + CELL * (i / COLS);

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
                            formatChance(drop.chance()))
                            .withStyle(style -> style.withColor(rarityColor(drop.chance()))));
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
        if (!entry.known() && !CategoryClient.admin()) {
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
        if (!entry.known() && !CategoryClient.admin()) {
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
        if (!entry.known() && !CategoryClient.admin()) {
            return;
        }
        st.selected = entry.key();
        st.detailTab = TAB_DROPS;
        selectedEntry = entry;
        st.page = grid.page();
        layout();
        requestLore();
    }

    private void closeDetails() {
        st.selected = null;
        selectedEntry = null;
        layout();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (detailOpen()) {
            if (clickTab(mouseX, mouseY, button)) {
                return true;
            }
            if (st.detailTab == TAB_INFO && infoScroll.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (!detailOpen()) {
            int view = view();
            if (view == VIEW_ROOT && pane.rootClicked(mouseX, mouseY, button, this::openCategory)) {
                return true;
            }
            if (view == VIEW_CATEGORY && currentCategory != null
                    && pane.categoryClicked(mouseX, mouseY, button, currentCategory, layoutEditing())) {
                return true;
            }
            if (view == VIEW_ALL && grid.mouseClicked(mouseX, mouseY, button)) {
                // The grid owns the page after the click; keep the persistent state in sync before
                // the next render resets the grid from it.
                st.page = grid.page();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (detailOpen() && st.detailTab == TAB_INFO && infoScroll.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (!detailOpen()) {
            int view = view();
            if (view == VIEW_ROOT && pane.rootScrolled(mouseX, mouseY, scrollY)) {
                return true;
            }
            if (view == VIEW_CATEGORY && currentCategory != null && pane.categoryScrolled(mouseX, mouseY, scrollY, currentCategory)) {
                return true;
            }
            if (view == VIEW_ALL && grid.mouseScrolled(mouseX, mouseY, scrollY)) {
                st.page = grid.page();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (detailOpen() && st.detailTab == TAB_INFO && infoScroll.mouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        if (!detailOpen()) {
            int view = view();
            if (view == VIEW_ROOT && pane.rootDragged(mouseX, mouseY, button)) {
                return true;
            }
            if (view == VIEW_CATEGORY && currentCategory != null
                    && pane.categoryDragged(mouseX, mouseY, dragX, dragY, currentCategory, layoutEditing())) {
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean handled = false;
        if (infoScroll != null && infoScroll.mouseReleased(button)) {
            handled = true;
        }
        if (pane != null && !detailOpen()) {
            int view = view();
            if (view == VIEW_ROOT && pane.rootReleased(button)) {
                handled = true;
            }
            if (view == VIEW_CATEGORY && currentCategory != null
                    && pane.categoryReleased(mouseX, mouseY, button, currentCategory, byKey, layoutEditing(),
                            this::openEntry)) {
                handled = true;
            }
        }
        // Always let the base class end the drag, otherwise a widget clicked earlier stays "dragging".
        return super.mouseReleased(mouseX, mouseY, button) || handled;
    }

    // ------------------------------------------------------------------ info tab (location / description / lore)

    private boolean canEditSelected() {
        if (st.selected == null) {
            return false;
        }
        CardClient.Entry card = CardClient.get(st.selected);
        return card != null && card.canEdit();
    }

    /** The gear opens the card settings menu (one button per customization module). */
    private void openSettings() {
        if (st.selected != null) {
            CardClient.requestEdit(st.selected);
        } else if (view() == VIEW_CATEGORY && st.category != null) {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new CategorySettingsScreen(mc.screen, st.category));
        }
    }

    /** Pulls the info of the open entry; the server re-evaluates all visibility conditions for this player. */
    private void requestLore() {
        if (st != null && st.selected != null) {
            CardClient.request(st.selected);
        }
    }

    private void renderTabs(GuiGraphics g, Font font, int mouseX, int mouseY, int y) {
        Component drops = Component.translatable("bookuicustomnpcsdictionary.general");
        Component info = Component.translatable("bookuicustomnpcsdictionary.info");
        tabDropsX0 = ctx().x() + 11;
        tabDropsX1 = tabDropsX0 + font.width(drops) + 8;
        tabInfoX0 = tabDropsX1 + 4;
        tabInfoX1 = tabInfoX0 + font.width(info) + 8;
        drawTab(g, font, drops, tabDropsX0, tabDropsX1, y, st.detailTab == TAB_DROPS, mouseX, mouseY);
        drawTab(g, font, info, tabInfoX0, tabInfoX1, y, st.detailTab == TAB_INFO, mouseX, mouseY);
        // Separator line makes it clear these are separate tabs, not one label.
        g.fill(ctx().x() + 11, y + 10, ctx().x() + ctx().width() - 11, y + 11, 0xFF4A4A4A);
    }

    private void drawTab(GuiGraphics g, Font font, Component label, int x0, int x1, int y,
                         boolean active, int mouseX, int mouseY) {
        boolean hover = mouseX >= x0 && mouseX < x1 && mouseY >= y - 2 && mouseY < y + 11;
        int bg = active ? 0xFF4A4A4A : (hover ? 0xFF363636 : 0xFF2A2A2A);
        g.fill(x0, y - 2, x1, y + 10, bg);
        g.fill(x0, y - 2, x1, y - 1, active ? 0xFFE0C080 : 0xFF5A5A5A);
        g.drawString(font, label, x0 + 4, y, active ? NAME : (hover ? TEXT : MUTED), false);
    }

    private boolean clickTab(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        int y = ctx().y() + DETAIL_TABS_Y;
        if (mouseY < y - 2 || mouseY >= y + 11) {
            return false;
        }
        if (mouseX >= tabDropsX0 && mouseX < tabDropsX1) {
            st.detailTab = TAB_DROPS;
            return true;
        }
        if (mouseX >= tabInfoX0 && mouseX < tabInfoX1) {
            st.detailTab = TAB_INFO;
            requestLore();
            return true;
        }
        return false;
    }

    private void renderInfo(GuiGraphics g, Font font, DictionaryEntries.Entry entry, int mouseX, int mouseY) {
        if (!entry.key().equals(infoScrollKey)) {
            infoScrollKey = entry.key();
            infoScroll.setOffset(0);
        }
        List<InfoView.View> views = CardClient.infoViews(entry.key());
        if (views == null) {
            g.drawString(font, Component.translatable("bookuicustomnpcsdictionary.loading"),
                    infoScroll.x(), infoScroll.y() + 2, MUTED, false);
            return;
        }

        int width = infoScroll.viewportWidth();
        int startY = infoScroll.y() - infoScroll.offset();
        int y = startY;
        boolean any = false;

        infoScroll.begin(g);
        for (int i = 0; i < views.size(); i++) {
            InfoView.View view = views.get(i);
            if (view.state() == InfoView.STATE_EMPTY) {
                continue;
            }
            any = true;

            MutableComponent header = Component.translatable("bookuicustomnpcsdictionary.info.field." + i);
            if (view.state() == InfoView.STATE_PREVIEW) {
                header.append(" ").append(Component.translatable("bookuicustomnpcsdictionary.info.preview")
                        .withStyle(ChatFormatting.GOLD));
            }
            g.drawString(font, header, infoScroll.x(), y, HEADER, false);
            y += 10;

            if (view.state() == InfoView.STATE_LOCKED) {
                g.drawString(font, "???", infoScroll.x() + 2, y, MUTED, false);
                y += 10;
                if (!view.hint().isBlank()) {
                    y = drawParagraphs(g, font, view.hint(), infoScroll.x() + 2, y, width - 2, MUTED, true);
                }
            } else {
                y = drawParagraphs(g, font, view.text(), infoScroll.x() + 2, y, width - 2, TEXT, false);
            }
            y += 5;
        }
        if (!any) {
            g.drawString(font, Component.translatable("bookuicustomnpcsdictionary.info.empty"),
                    infoScroll.x(), y + 2, MUTED, false);
            y += 12;
        }
        infoScroll.setContentHeight(y - startY);
        infoScroll.end(g);
    }

    /** Draws text with explicit line breaks and word wrap; returns the y below the last line. */
    private int drawParagraphs(GuiGraphics g, Font font, String text, int x, int y, int width,
                               int color, boolean italic) {
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                y += font.lineHeight / 2 + 1;
                continue;
            }
            MutableComponent component = Component.literal(paragraph);
            if (italic) {
                component.withStyle(ChatFormatting.ITALIC);
            }
            for (FormattedCharSequence line : font.split(component, width)) {
                g.drawString(font, line, x, y, color, false);
                y += font.lineHeight + 1;
            }
        }
        return y;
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

    private static String trimToWidth(Font font, String text, int width) {
        if (width <= 0 || font.width(text) <= width) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisWidth = font.width(ellipsis);
        String trimmed = font.plainSubstrByWidth(text, Math.max(0, width - ellipsisWidth));
        return trimmed + ellipsis;
    }

    private static Component ellipsize(Font font, Component text, int width) {
        if (width <= 0 || font.width(text) <= width) {
            return text;
        }
        String raw = text.getString();
        return Component.literal(trimToWidth(font, raw, width)).withStyle(text.getStyle());
    }

    private static String plainFromSeq(FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }

    private static String formatChance(float chance) {
        if (Math.abs(chance - Math.round(chance)) < 0.01f) {
            return Integer.toString(Math.round(chance));
        }
        return String.format(Locale.ROOT, "%.1f", chance);
    }
}
