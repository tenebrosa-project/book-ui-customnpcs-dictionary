package ru.b4lmor.bookapi.customnpcs.dictionary.category;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import ru.b4lmor.bookapi.customnpcs.dictionary.card.BackgroundModule;

import java.util.ArrayList;
import java.util.List;

/**
 * A bestiary category: avatar, name, visibility, the graph of mob cards inside it and how it looks.
 * Thin wrapper over one {@link CompoundTag}: that tag is what is stored on the server, sent to clients and
 * (as JSON) written to disk, so adding a property is one getter plus one setter here.
 * <pre>
 * { id, name, icon:{type:MOB|ITEM, value}, visibility:ALWAYS|AFTER_KILL, parallax,
 *   background:{...BackgroundModule format...}, links:{color,width,dash,gap,amp,len,speed},
 *   nodes:[{key,x,y}], edges:[{a,b}] }
 * </pre>
 * Membership of a mob in a category = it has a node here (a mob is in at most one category).
 */
public final class CategoryDef {
    public static final String ALWAYS = "ALWAYS";
    public static final String AFTER_KILL = "AFTER_KILL";
    public static final String ICON_MOB = "MOB";
    public static final String ICON_ITEM = "ITEM";

    /** Card size in graph pixels, gap between auto-placed cards and the minimum distance between two cards. */
    public static final int NODE = 28;
    public static final int STEP = NODE + 12;
    public static final int MIN_DIST = NODE + 4;
    public static final int AUTO_COLUMNS = 6;
    public static final int MAX_NODES = 200;
    public static final int MAX_EDGES = 400;
    public static final int COORD_LIMIT = 4000;
    public static final int MAX_NAME = 32;

    public record Node(String key, int x, int y) {
    }

    public record Edge(String a, String b) {
    }

    public record Icon(String type, String value) {
    }

    private final CompoundTag tag;

    private CategoryDef(CompoundTag tag) {
        this.tag = tag;
    }

    public static CategoryDef fromTag(CompoundTag tag) {
        return new CategoryDef(tag.copy());
    }

    public static CategoryDef create(String id, String name) {
        CompoundTag t = new CompoundTag();
        t.putString("id", id);
        t.putString("name", name);
        CategoryDef def = new CategoryDef(t);
        def.setIcon(ICON_ITEM, "minecraft:book");
        def.setVisibility(ALWAYS);
        def.setParallax(true);
        def.setLinks(defaultLinks());
        return def;
    }

    /** Default thread: black, 1 px, solid, gently waving. */
    public static CompoundTag defaultLinks() {
        CompoundTag t = new CompoundTag();
        t.putInt("color", 0xFF000000);
        t.putInt("width", 1);
        t.putInt("dash", 0);
        t.putInt("gap", 4);
        t.putInt("amp", 3);
        t.putInt("len", 24);
        t.putInt("speed", 3);
        return t;
    }

    public CompoundTag toTag() {
        return tag.copy();
    }

    // ------------------------------------------------------------------ properties

    public String id() {
        return tag.getString("id");
    }

    public String name() {
        return tag.getString("name");
    }

    public void setName(String name) {
        tag.putString("name", cleanName(name));
    }

    public Icon icon() {
        CompoundTag i = tag.getCompound("icon");
        return new Icon(i.getString("type"), i.getString("value"));
    }

    public void setIcon(String type, String value) {
        CompoundTag i = new CompoundTag();
        i.putString("type", ICON_MOB.equals(type) ? ICON_MOB : ICON_ITEM);
        i.putString("value", value == null ? "" : value);
        tag.put("icon", i);
    }

    public String visibility() {
        return AFTER_KILL.equals(tag.getString("visibility")) ? AFTER_KILL : ALWAYS;
    }

    public void setVisibility(String visibility) {
        tag.putString("visibility", AFTER_KILL.equals(visibility) ? AFTER_KILL : ALWAYS);
    }

    public boolean parallax() {
        return tag.getBoolean("parallax");
    }

    public void setParallax(boolean parallax) {
        tag.putBoolean("parallax", parallax);
    }

    /** Same format as the card background module; empty compound = no background. */
    public CompoundTag background() {
        return tag.getCompound("background");
    }

    public void setBackground(CompoundTag background) {
        tag.put("background", new BackgroundModule().sanitize(background));
    }

    public CompoundTag links() {
        return tag.getCompound("links");
    }

    public void setLinks(CompoundTag links) {
        tag.put("links", sanitizeLinks(links));
    }

    // ------------------------------------------------------------------ graph

    public List<Node> nodes() {
        List<Node> out = new ArrayList<>();
        for (Tag t : tag.getList("nodes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.add(new Node(c.getString("key"), c.getInt("x"), c.getInt("y")));
        }
        return out;
    }

    public List<Edge> edges() {
        List<Edge> out = new ArrayList<>();
        for (Tag t : tag.getList("edges", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.add(new Edge(c.getString("a"), c.getString("b")));
        }
        return out;
    }

    public boolean hasNode(String key) {
        for (Node n : nodes()) {
            if (n.key().equals(key)) {
                return true;
            }
        }
        return false;
    }

    /** True if a card at (x, y) would overlap another card (ignoring the card {@code ignoreKey}). */
    public static boolean collides(List<Node> nodes, int x, int y, String ignoreKey) {
        for (Node n : nodes) {
            if (!n.key().equals(ignoreKey) && Math.abs(n.x() - x) < MIN_DIST && Math.abs(n.y() - y) < MIN_DIST) {
                return true;
            }
        }
        return false;
    }

    /** Adds the mob at the first free spot of the grid, scanning from the top-left corner. */
    public boolean addNode(String key) {
        List<Node> nodes = nodes();
        for (Node n : nodes) {
            if (n.key().equals(key)) {
                return true;
            }
        }
        if (nodes.size() >= MAX_NODES) {
            return false;
        }
        for (int row = 0; row <= MAX_NODES; row++) {
            for (int col = 0; col < AUTO_COLUMNS; col++) {
                int x = col * STEP;
                int y = row * STEP;
                if (!collides(nodes, x, y, null)) {
                    nodes.add(new Node(key, x, y));
                    setNodes(nodes);
                    return true;
                }
            }
        }
        return false;
    }

    /** @return false if the mob is not here or the new spot overlaps another card. */
    public boolean moveNode(String key, int x, int y) {
        int nx = snap(x);
        int ny = snap(y);
        List<Node> nodes = nodes();
        int index = -1;
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).key().equals(key)) {
                index = i;
            }
        }
        if (index < 0 || collides(nodes, nx, ny, key)) {
            return false;
        }
        nodes.set(index, new Node(key, nx, ny));
        setNodes(nodes);
        return true;
    }

    public void removeNode(String key) {
        List<Node> nodes = nodes();
        if (nodes.removeIf(n -> n.key().equals(key))) {
            setNodes(nodes);
        }
        List<Edge> edges = edges();
        if (edges.removeIf(e -> e.a().equals(key) || e.b().equals(key))) {
            setEdges(edges);
        }
    }

    /** Adds the link between two cards, or removes it if it exists. */
    public void toggleEdge(String a, String b) {
        if (a.equals(b) || !hasNode(a) || !hasNode(b)) {
            return;
        }
        String first = a.compareTo(b) <= 0 ? a : b;
        String second = first.equals(a) ? b : a;
        List<Edge> edges = edges();
        if (!edges.removeIf(e -> e.a().equals(first) && e.b().equals(second))) {
            if (edges.size() >= MAX_EDGES) {
                return;
            }
            edges.add(new Edge(first, second));
        }
        setEdges(edges);
    }

    private void setNodes(List<Node> nodes) {
        ListTag list = new ListTag();
        for (Node n : nodes) {
            CompoundTag c = new CompoundTag();
            c.putString("key", n.key());
            c.putInt("x", n.x());
            c.putInt("y", n.y());
            list.add(c);
        }
        tag.put("nodes", list);
    }

    private void setEdges(List<Edge> edges) {
        ListTag list = new ListTag();
        for (Edge e : edges) {
            CompoundTag c = new CompoundTag();
            c.putString("a", e.a());
            c.putString("b", e.b());
            list.add(c);
        }
        tag.put("edges", list);
    }

    private static int snap(int v) {
        int clamped = Math.max(-COORD_LIMIT, Math.min(COORD_LIMIT, v));
        return Math.round(clamped / 4f) * 4;
    }

    // ------------------------------------------------------------------ sanitizing (server side, for data from clients)

    public static String cleanName(String raw) {
        StringBuilder sb = new StringBuilder();
        if (raw != null) {
            for (int i = 0; i < raw.length() && sb.length() < MAX_NAME; i++) {
                char c = raw.charAt(i);
                if (c >= 32 && c != 127) {
                    sb.append(c);
                }
            }
        }
        String name = sb.toString().strip();
        return name.isEmpty() ? "Category" : name;
    }

    public static boolean validItemId(String value) {
        return value != null && value.length() <= 128 && ResourceLocation.tryParse(value) != null;
    }

    public static CompoundTag sanitizeLinks(CompoundTag in) {
        CompoundTag d = defaultLinks();
        CompoundTag out = new CompoundTag();
        out.putInt("color", in.contains("color") ? in.getInt("color") : d.getInt("color"));
        out.putInt("width", clamp(in, d, "width", 1, 4));
        out.putInt("dash", clamp(in, d, "dash", 0, 16));
        out.putInt("gap", clamp(in, d, "gap", 1, 16));
        out.putInt("amp", clamp(in, d, "amp", 0, 12));
        out.putInt("len", clamp(in, d, "len", 6, 80));
        out.putInt("speed", clamp(in, d, "speed", 0, 10));
        return out;
    }

    private static int clamp(CompoundTag in, CompoundTag defaults, String key, int min, int max) {
        int v = in.contains(key) ? in.getInt(key) : defaults.getInt(key);
        return Math.max(min, Math.min(max, v));
    }
}
