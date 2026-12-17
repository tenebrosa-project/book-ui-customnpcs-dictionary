package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import ru.b4lmor.bookapi.api.client.PageContext;
import ru.b4lmor.bookapi.api.client.widgets.ScrollArea;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The two category screens that live inside the dictionary panel:
 * the list of categories (root) and the graph of one category (cards joined by waving threads, dragged with LMB).
 * The panel owns the navigation state; this class only draws and reports clicks.
 */
final class CategoryPane {
    private static final String LANG = "bookuicustomnpcsdictionary.";
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("recipe_book/slot_craftable");
    private static final int TEXT = 0xE8E8E8;
    private static final int MUTED = 0xB0B0B0;
    private static final int ROW_H = 26;
    private static final int NODE = CategoryDef.NODE;
    private static final int PAN_MARGIN = 24;
    private static final float PARALLAX = 0.5f;

    /** Pan (camera) of every category, kept while the panel is closed and reopened. */
    private static final Map<String, float[]> PANS = new HashMap<>();
    /** Zoom of every category graph. */
    private static final Map<String, Float> ZOOMS = new HashMap<>();
    private static final float MIN_ZOOM = 0.45f;
    private static final float MAX_ZOOM = 2.2f;

    private final PageContext ctx;
    private final ScrollArea rootScroll;
    private final int rootHeight;

    // graph interaction
    private boolean pressed;
    private boolean moved;
    private double pressX;
    private double pressY;
    private String pressedKey;
    private float dragGx;
    private float dragGy;
    private String linkFrom;

    private static final int TOP = 28;

    CategoryPane(PageContext ctx) {
        this.ctx = ctx;
        this.rootHeight = Math.max(24, ctx.height() - TOP - 10);
        this.rootScroll = new ScrollArea(ctx.x() + 11, ctx.y() + TOP, ctx.width() - 22, rootHeight);
    }

    /** Viewport of the graph: {x, y, width, height}. Fits the dark inner page of the 147x166 book (x+8 .. x+139). */
    int[] viewport() {
        return new int[] {ctx.x() + 8, ctx.y() + TOP, ctx.width() - 16, ctx.height() - TOP - 8};
    }

    // ================================================================== root: list of categories

    void renderRoot(GuiGraphics g, int mouseX, int mouseY, Map<String, DictionaryEntries.Entry> byKey) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable(LANG + "page.dictionary"), ctx.x() + 11, ctx.y() + 9, TEXT, false);

        List<CategoryDef> categories = CategoryClient.all();
        if (categories.isEmpty()) {
            // No category exists at all -> the panel shows the plain list instead (see legacyGrid).
            Component text = Component.translatable(LANG + (CategoryClient.admin()
                    ? "category.empty.hint" : "category.empty.hidden"));
            int y = ctx.y() + 50;
            for (FormattedCharSequence line : font.split(text, ctx.width() - 24)) {
                g.drawString(font, line, ctx.x() + 12, y, MUTED, false);
                y += font.lineHeight + 1;
            }
            return;
        }

        int x = rootScroll.x();
        int w = rootScroll.viewportWidth();
        int startY = rootScroll.y() - rootScroll.offset();
        int y = startY;
        CategoryDef hovered = null;

        rootScroll.begin(g);
        for (CategoryDef cat : categories) {
            boolean hover = insideRoot(mouseX, mouseY) && mouseX < x + w && mouseY >= y && mouseY < y + ROW_H - 2;
            if (hover) {
                g.fill(x, y, x + w, y + ROW_H - 2, 0x30FFFFFF);
                hovered = cat;
            }
            g.blitSprite(SLOT, x, y + 1, 22, 22);
            CategoryIcons.avatar(g, cat.icon(), byKey, x, y + 1, 22);

            List<FormattedCharSequence> lines = font.split(Component.literal(cat.name()), w - 28);
            int count = Math.min(2, lines.size());
            int ty = y + 1 + (22 - count * font.lineHeight) / 2;
            for (int i = 0; i < count; i++) {
                g.drawString(font, lines.get(i), x + 27, ty, TEXT, false);
                ty += font.lineHeight;
            }
            y += ROW_H;
        }
        rootScroll.setContentHeight(y - startY);
        rootScroll.end(g);

        if (hovered != null) {
            int known = 0;
            for (CategoryDef.Node n : hovered.nodes()) {
                DictionaryEntries.Entry e = byKey.get(n.key());
                if (e != null && e.known()) {
                    known++;
                }
            }
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(hovered.name()).withStyle(ChatFormatting.BOLD));
            tip.add(Component.translatable(LANG + "category.count", known, hovered.nodes().size())
                    .withStyle(ChatFormatting.GRAY));
            if (CategoryClient.admin() && CategoryDef.AFTER_KILL.equals(hovered.visibility())) {
                tip.add(Component.translatable(LANG + "category.hidden").withStyle(ChatFormatting.GOLD));
            }
            ctx.tooltip(tip);
        }
    }

    private boolean insideRoot(double mx, double my) {
        return mx >= rootScroll.x() && mx < rootScroll.x() + rootScroll.viewportWidth()
                && my >= rootScroll.y() && my < rootScroll.y() + rootHeight;
    }

    boolean rootClicked(double mx, double my, int button, Consumer<String> open) {
        if (rootScroll.mouseClicked(mx, my, button)) {
            return true;
        }
        if (button != 0 || !insideRoot(mx, my)) {
            return false;
        }
        double local = my - (rootScroll.y() - rootScroll.offset());
        int index = (int) (local / ROW_H);
        List<CategoryDef> categories = CategoryClient.all();
        if (index >= 0 && index < categories.size() && local - index * ROW_H < ROW_H - 2) {
            open.accept(categories.get(index).id());
        }
        return true;
    }

    boolean rootScrolled(double mx, double my, double scrollY) {
        return rootScroll.mouseScrolled(mx, my, scrollY);
    }

    boolean rootDragged(double mx, double my, int button) {
        return rootScroll.mouseDragged(mx, my, button);
    }

    boolean rootReleased(int button) {
        return rootScroll.mouseReleased(button);
    }

    // ================================================================== graph of one category

    void renderCategory(GuiGraphics g, int mouseX, int mouseY, CategoryDef cat,
                        Map<String, DictionaryEntries.Entry> byKey, boolean layoutEdit) {
        Font font = Minecraft.getInstance().font;
        int[] v = viewport();
        int vx = v[0];
        int vy = v[1];
        int vw = v[2];
        int vh = v[3];
        List<CategoryDef.Node> nodes = cat.nodes();
        float[] pan = PANS.computeIfAbsent(cat.id(), k -> new float[] {8, 8});
        float z = zoom(cat.id());
        clampPan(pan, nodes, vw, vh, z);
        int ns = nodeSize(z);

        g.enableScissor(vx, vy, vx + vw, vy + vh);

        // background: fixed, or scrolling at half the speed of the cards (parallax)
        CompoundTag bg = cat.background();
        if (bg.isEmpty() || "NONE".equals(bg.getString("mode"))) {
            g.fill(vx, vy, vx + vw, vy + vh, 0x30000000);
        } else if (cat.parallax()) {
            BackgroundClientModule.drawScrolling(g, vx, vy, vw, vh, bg, pan[0] * PARALLAX, pan[1] * PARALLAX);
        } else {
            BackgroundClientModule.draw(g, vx, vy, vw, vh, bg);
        }

        // threads
        Map<String, CategoryDef.Node> byNode = new HashMap<>();
        for (CategoryDef.Node n : nodes) {
            byNode.put(n.key(), n);
        }
        float time = (Util.getMillis() % 100_000L) / 1000f;
        for (CategoryDef.Edge e : cat.edges()) {
            CategoryDef.Node a = byNode.get(e.a());
            CategoryDef.Node b = byNode.get(e.b());
            if (a == null || b == null) {
                continue;
            }
            float ax = nodeX(vx, pan, a, z) + ns / 2f;
            float ay = nodeY(vy, pan, a, z) + ns / 2f;
            float bx = nodeX(vx, pan, b, z) + ns / 2f;
            float by = nodeY(vy, pan, b, z) + ns / 2f;
            LinkRenderer.draw(g, ax, ay, bx, by, cat.links(), time);
        }

        // cards
        CategoryDef.Node hovered = null;
        boolean admin = CategoryClient.admin();
        for (CategoryDef.Node n : nodes) {
            boolean dragging = moved && layoutEdit && n.key().equals(pressedKey);
            float fx = dragging ? vx + pan[0] + dragGx * z : nodeX(vx, pan, n, z);
            float fy = dragging ? vy + pan[1] + dragGy * z : nodeY(vy, pan, n, z);
            int sx = Math.round(fx);
            int sy = Math.round(fy);
            if (sx + ns < vx || sx > vx + vw || sy + ns < vy || sy > vy + vh) {
                continue; // off screen: do not render the model
            }
            boolean hover = !moved && mouseX >= sx && mouseX < sx + ns && mouseY >= sy && mouseY < sy + ns
                    && inViewport(mouseX, mouseY);
            if (hover) {
                hovered = n;
            }
            g.blitSprite(SLOT, sx, sy, ns, ns);
            CategoryIcons.mob(g, byKey.get(n.key()), admin, sx, sy, ns);
            if (hover) {
                g.fill(sx, sy, sx + ns, sy + ns, 0x30FFFFFF);
            }
            if (n.key().equals(linkFrom)) {
                outline(g, sx, sy, ns, 0xFFFFD040);
            }
            if (dragging) {
                boolean bad = CategoryDef.collides(nodes, snapped(dragGx), snapped(dragGy), n.key());
                outline(g, sx, sy, ns, bad ? 0xFFE04040 : 0xFF60D060);
            }
        }

        if (nodes.isEmpty()) {
            Component text = Component.translatable(LANG + "category.empty_view");
            g.drawString(font, text, vx + (vw - font.width(text)) / 2, vy + vh / 2 - 4, MUTED, false);
        }

        // layout hint is shown as a toast when layout mode is enabled
        g.disableScissor();

        if (hovered != null) {
            DictionaryEntries.Entry e = byKey.get(hovered.key());
            if (e != null && (e.known() || admin)) {
                int knownDrops = DictionaryEntries.knownDropCount(e);
                int totalDrops = DictionaryEntries.totalDropCount(e);
                ctx.tooltip(List.of(
                        Component.literal(e.summary().name()).withStyle(ChatFormatting.BOLD),
                        Component.translatable(LANG + "category.drops", knownDrops, totalDrops)
                                .withStyle(ChatFormatting.GRAY)));
            } else {
                ctx.tooltip(List.of(
                        Component.translatable(LANG + "entry.unknown"),
                        Component.translatable(LANG + "entry.unknown.hint").withStyle(ChatFormatting.GRAY)));
            }
        }
    }

    private static float zoom(String id) {
        return ZOOMS.getOrDefault(id, 1.0f);
    }

    private static int nodeSize(float z) {
        return Math.max(12, Math.round(NODE * z));
    }

    private static float nodeX(int vx, float[] pan, CategoryDef.Node n, float z) {
        return vx + pan[0] + n.x() * z;
    }

    private static float nodeY(int vy, float[] pan, CategoryDef.Node n, float z) {
        return vy + pan[1] + n.y() * z;
    }

    private static int snapped(float v) {
        return Math.round(v / 4f) * 4;
    }

    private static void outline(GuiGraphics g, int x, int y, int size, int color) {
        g.fill(x, y, x + size, y + 1, color);
        g.fill(x, y + size - 1, x + size, y + size, color);
        g.fill(x, y + 1, x + 1, y + size - 1, color);
        g.fill(x + size - 1, y + 1, x + size, y + size - 1, color);
    }

    private String linkFromName(Map<String, DictionaryEntries.Entry> byKey) {
        if (linkFrom == null) return "";
        DictionaryEntries.Entry e = byKey.get(linkFrom);
        return e == null ? linkFrom : e.summary().name();
    }

    /** Keeps the cards reachable: the camera may not leave the bounding box of the graph (plus a margin). */
    private static void clampPan(float[] pan, List<CategoryDef.Node> nodes, int vw, int vh, float z) {
        if (nodes.isEmpty()) {
            pan[0] = 0;
            pan[1] = 0;
            return;
        }
        int ns = nodeSize(z);
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (CategoryDef.Node n : nodes) {
            minX = Math.min(minX, n.x() * z);
            minY = Math.min(minY, n.y() * z);
            maxX = Math.max(maxX, n.x() * z + ns);
            maxY = Math.max(maxY, n.y() * z + ns);
        }
        pan[0] = clamp(pan[0], vw - maxX - PAN_MARGIN, PAN_MARGIN - minX);
        pan[1] = clamp(pan[1], vh - maxY - PAN_MARGIN, PAN_MARGIN - minY);
    }

    private static float clamp(float value, float low, float high) {
        if (low > high) { // content smaller than the view: pin it near the top-left corner
            return high;
        }
        return Math.max(low, Math.min(high, value));
    }

    private boolean inViewport(double mx, double my) {
        int[] v = viewport();
        return mx >= v[0] && mx < v[0] + v[2] && my >= v[1] && my < v[1] + v[3];
    }

    private CategoryDef.Node nodeAt(CategoryDef cat, double mx, double my) {
        int[] v = viewport();
        float[] pan = PANS.computeIfAbsent(cat.id(), k -> new float[] {8, 8});
        float z = zoom(cat.id());
        int ns = nodeSize(z);
        List<CategoryDef.Node> nodes = cat.nodes();
        for (int i = nodes.size() - 1; i >= 0; i--) {
            CategoryDef.Node n = nodes.get(i);
            float sx = nodeX(v[0], pan, n, z);
            float sy = nodeY(v[1], pan, n, z);
            if (mx >= sx && mx < sx + ns && my >= sy && my < sy + ns) {
                return n;
            }
        }
        return null;
    }

    boolean categoryClicked(double mx, double my, int button, CategoryDef cat, boolean layoutEdit) {
        if (!inViewport(mx, my)) {
            return false;
        }
        CategoryDef.Node n = nodeAt(cat, mx, my);
        if (button == 1) {
            if (layoutEdit && n != null) { // RMB in layout mode: take the card out of the category
                CompoundTag args = new CompoundTag();
                args.putString("mob", n.key());
                args.putString("id", "");
                CategoryClient.send("assign", args);
            }
            return true;
        }
        if (button != 0) {
            return false;
        }
        pressed = true;
        moved = false;
        pressX = mx;
        pressY = my;
        pressedKey = n == null ? null : n.key();
        if (n != null) {
            dragGx = n.x();
            dragGy = n.y();
        }
        return true;
    }

    boolean categoryDragged(double mx, double my, double dragX, double dragY, CategoryDef cat, boolean layoutEdit) {
        if (!pressed) {
            return false;
        }
        if (!moved && Math.hypot(mx - pressX, my - pressY) < 3) {
            return true; // still a click
        }
        moved = true;
        float z = zoom(cat.id());
        if (layoutEdit && pressedKey != null) {
            dragGx += (float) dragX / z;
            dragGy += (float) dragY / z;
        } else {
            float[] pan = PANS.computeIfAbsent(cat.id(), k -> new float[] {8, 8});
            pan[0] += (float) dragX;
            pan[1] += (float) dragY;
        }
        return true;
    }

    /** Ends a press: a finished drag moves a card, a plain click opens it (or builds a link in layout mode). */
    boolean categoryReleased(double mx, double my, int button, CategoryDef cat, Map<String, DictionaryEntries.Entry> byKey,
                             boolean layoutEdit, Consumer<DictionaryEntries.Entry> open) {
        if (!pressed || button != 0) {
            return false;
        }
        pressed = false;
        String key = pressedKey;
        pressedKey = null;
        if (moved) {
            moved = false;
            if (layoutEdit && key != null) {
                CompoundTag args = new CompoundTag();
                args.putString("id", cat.id());
                args.putString("mob", key);
                args.putInt("x", snapped(dragGx));
                args.putInt("y", snapped(dragGy));
                CategoryClient.send("move", args);
            }
            return true;
        }
        if (key == null) {
            linkFrom = null;
            return true;
        }
        if (layoutEdit) {
            if (linkFrom == null) {
                linkFrom = key;
            } else if (linkFrom.equals(key)) {
                linkFrom = null;
            } else {
                CompoundTag args = new CompoundTag();
                args.putString("id", cat.id());
                args.putString("a", linkFrom);
                args.putString("b", key);
                CategoryClient.send("link", args);
                linkFrom = null;
            }
        } else {
            DictionaryEntries.Entry entry = byKey.get(key);
            if (entry != null) {
                open.accept(entry);
            }
        }
        return true;
    }

    boolean categoryScrolled(double mouseX, double mouseY, double scrollY, CategoryDef cat) {
        if (!inViewport(mouseX, mouseY) || scrollY == 0) {
            return false;
        }
        float oldZ = zoom(cat.id());
        float factor = (float) Math.pow(1.12, scrollY > 0 ? 1 : -1);
        float newZ = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, oldZ * factor));
        if (Math.abs(newZ - oldZ) < 0.0001f) {
            return true;
        }
        float[] pan = PANS.computeIfAbsent(cat.id(), k -> new float[] {8, 8});
        int[] v = viewport();
        double localX = mouseX - v[0] - pan[0];
        double localY = mouseY - v[1] - pan[1];
        pan[0] = (float) (mouseX - v[0] - localX * newZ / oldZ);
        pan[1] = (float) (mouseY - v[1] - localY * newZ / oldZ);
        ZOOMS.put(cat.id(), newZ);
        clampPan(pan, cat.nodes(), v[2], v[3], newZ);
        return true;
    }

    /** Forget a half-finished interaction (the panel left the category view). */
    void resetInteraction() {
        pressed = false;
        moved = false;
        pressedKey = null;
        linkFrom = null;
    }
}
