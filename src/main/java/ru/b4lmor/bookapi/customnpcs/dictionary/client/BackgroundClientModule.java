package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Card background: nothing, a flat color (ARGB), or a texture from any loaded resource pack/mod
 * (stretched over the card, or tiled with a given tile size).
 */
public final class BackgroundClientModule implements CardClientModule {
    public static final String ID = "background";
    private static final String LANG = "bookuicustomnpcsdictionary.";
    private static final String[] MODES = {"NONE", "COLOR", "TEXTURE"};
    private static final int DEFAULT_COLOR = 0xA0101820;

    private static final Map<ResourceLocation, Boolean> EXISTS = new HashMap<>();

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Component title() {
        return Component.translatable(LANG + "module.background");
    }

    @Override
    public Screen createEditor(Screen parent, String key, String entryName, CompoundTag current, Consumer<CompoundTag> save) {
        return new Editor(parent, current, save);
    }

    @Override
    public void renderBackground(GuiGraphics g, int x, int y, int w, int h, CompoundTag view) {
        draw(g, x, y, w, h, view);
    }

    private static final int DEFAULT_TILE = 24; // slightly smaller than a 32px mob card

    public static void clearCache() {
        EXISTS.clear();
    }

    /** Paints the background described by {@code tag}; also used by the editor preview. */
    static void draw(GuiGraphics g, int x, int y, int w, int h, CompoundTag tag) {
        String mode = tag.getString("mode");
        if ("COLOR".equals(mode)) {
            g.fill(x, y, x + w, y + h, tag.getInt("color"));
        } else if ("TEXTURE".equals(mode)) {
            ResourceLocation texture = resolveTexture(tag.getString("texture"));
            if (texture == null) {
                return; // do not paint the purple "missing texture" checkerboard
            }
            int tile = tag.getInt("tile") > 0 ? tag.getInt("tile") : DEFAULT_TILE;
            g.blit(texture, x, y, 0, 0f, 0f, w, h, tile, tile);  // repeats every `tile` pixels
        }
    }

    /**
     * Like {@link #draw}, but a texture is tiled and shifted by (offX, offY) pixels, so the background can
     * move at its own speed (parallax). Color / none behave as in {@link #draw}.
     */
    static void drawScrolling(GuiGraphics g, int x, int y, int w, int h, CompoundTag tag, float offX, float offY) {
        if (!"TEXTURE".equals(tag.getString("mode"))) {
            draw(g, x, y, w, h, tag);
            return;
        }
        ResourceLocation texture = resolveTexture(tag.getString("texture"));
        if (texture == null) {
            return;
        }
        int tile = tag.getInt("tile") > 0 ? tag.getInt("tile") : DEFAULT_TILE;
        // Normalize into [0, tile): the tiled blit repeats anyway, and this keeps the UVs from going negative.
        float u = (-offX) % tile;
        float v = (-offY) % tile;
        if (u < 0) {
            u += tile;
        }
        if (v < 0) {
            v += tile;
        }
        g.blit(texture, x, y, 0, u, v, w, h, tile, tile);
    }

    /** Accepts common inputs like "minecraft:textures/block/stone_bricks(.png)" or "stone_bricks". */
    private static ResourceLocation resolveTexture(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        ResourceLocation direct = ResourceLocation.tryParse(s);
        if (direct != null && exists(direct)) return direct;
        if (!s.endsWith(".png")) {
            ResourceLocation png = ResourceLocation.tryParse(s + ".png");
            if (png != null && exists(png)) return png;
        }
        // Convenience: "minecraft:stone_bricks" -> textures/block/stone_bricks.png
        if (direct != null && !direct.getPath().contains("/")) {
            ResourceLocation block = ResourceLocation.tryParse(direct.getNamespace() + ":textures/block/" + direct.getPath() + ".png");
            if (block != null && exists(block)) return block;
        }
        return null;
    }

    private static boolean exists(ResourceLocation texture) {
        return EXISTS.computeIfAbsent(texture,
                t -> Minecraft.getInstance().getResourceManager().getResource(t).isPresent());
    }

    // ------------------------------------------------------------------ editor

    private static final class Editor extends Screen {
        private static final int W = 300;
        private static final int H = 206;

        private final Screen parent;
        private final Consumer<CompoundTag> save;
        private int mode;
        private String color;
        private String texture;
        private String tile;

        private Button modeButton;
        private EditBox colorBox;
        private EditBox textureBox;
        private EditBox tileBox;

        Editor(Screen parent, CompoundTag current, Consumer<CompoundTag> save) {
            super(Component.translatable(LANG + "module.background"));
            this.parent = parent;
            this.save = save;
            String m = current.getString("mode");
            for (int i = 0; i < MODES.length; i++) {
                if (MODES[i].equals(m)) {
                    mode = i;
                }
            }
            color = String.format("%08X", current.contains("color") ? current.getInt("color") : DEFAULT_COLOR);
            texture = current.getString("texture");
            tile = Integer.toString(current.getInt("tile"));
        }

        private int left() {
            return (width - W) / 2;
        }

        private int top() {
            return (height - H) / 2;
        }

        @Override
        protected void init() {
            int l = left();
            int t = top();
            modeButton = addRenderableWidget(Button.builder(modeLabel(), b -> {
                capture();
                mode = (mode + 1) % MODES.length;
                rebuildWidgets();
            }).bounds(l + 10, t + 22, W - 20, 18).build());

            colorBox = addRenderableWidget(new EditBox(font, l + 10, t + 58, 100, 18, Component.empty()));
            colorBox.setMaxLength(8);
            colorBox.setFilter(s -> s.matches("[0-9a-fA-F]*"));
            colorBox.setHint(Component.literal("AARRGGBB"));
            colorBox.setValue(color);
            colorBox.active = MODES[mode].equals("COLOR");

            textureBox = addRenderableWidget(new EditBox(font, l + 10, t + 94, W - 20, 18, Component.empty()));
            textureBox.setMaxLength(128);
            textureBox.setHint(Component.translatable(LANG + "bg.texture.hint"));
            textureBox.setValue(texture);
            textureBox.active = MODES[mode].equals("TEXTURE");

            tileBox = addRenderableWidget(new EditBox(font, l + 10, t + 130, 80, 18, Component.empty()));
            tileBox.setMaxLength(3);
            tileBox.setFilter(s -> s.matches("[0-9]*"));
            tileBox.setValue(tile);
            tileBox.active = MODES[mode].equals("TEXTURE");

            addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.save"), b -> {
                capture();
                save.accept(buildTag());
                onClose();
            }).bounds(l + 10, t + H - 26, 100, 18).build());
            addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cancel"), b -> onClose())
                    .bounds(l + W - 110, t + H - 26, 100, 18).build());
        }

        private Component modeLabel() {
            return Component.translatable(LANG + "bg.mode", Component.translatable(LANG + "bg.mode." + MODES[mode]));
        }

        private void capture() {
            color = colorBox.getValue();
            texture = textureBox.getValue();
            tile = tileBox.getValue();
        }

        @Override
        public void resize(Minecraft minecraft, int width, int height) {
            capture();
            super.resize(minecraft, width, height);
        }

        private CompoundTag buildTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("mode", MODES[mode]);
            int argb = DEFAULT_COLOR;
            try {
                if (!color.isBlank()) {
                    argb = (int) Long.parseLong(color, 16);
                }
            } catch (NumberFormatException ignored) {
                // keep default
            }
            tag.putInt("color", argb);
            tag.putString("texture", texture.trim());
            int tileSize = 0;
            try {
                tileSize = tile.isBlank() ? 0 : Integer.parseInt(tile);
            } catch (NumberFormatException ignored) {
                // keep 0 = stretch
            }
            tag.putInt("tile", tileSize);
            return tag;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int l = left();
            int t = top();
            g.fill(0, 0, width, height, 0xA0000000);
            g.fill(l - 1, t - 1, l + W + 1, t + H + 1, 0xFF555555);
            g.fill(l, t, l + W, t + H, 0xFF1E1E1E);

            boolean colorMode = MODES[mode].equals("COLOR");
            boolean textureMode = MODES[mode].equals("TEXTURE");
            // Draw borders before widgets so the fill does not cover EditBox text.
            drawInputBg(g, l + 10, t + 58, 100, 18, colorMode);
            drawInputBg(g, l + 10, t + 94, W - 20, 18, textureMode);
            drawInputBg(g, l + 10, t + 130, 80, 18, textureMode);

            super.render(g, mouseX, mouseY, partialTick);

            g.drawString(font, title, l + 10, t + 8, 0xFFFFFF);
            g.drawString(font, Component.translatable(LANG + "bg.color"), l + 10, t + 47, colorMode ? 0xD8D8D8 : 0x777777);
            g.drawString(font, Component.translatable(LANG + "bg.texture"), l + 10, t + 83, textureMode ? 0xD8D8D8 : 0x777777);
            g.drawString(font, Component.translatable(LANG + "bg.tile"), l + 10, t + 119, textureMode ? 0xD8D8D8 : 0x777777);

            // live preview
            int px = l + 120;
            int py = t + 128;
            int pw = W - 130;
            int ph = 50;
            g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, 0xFF808080);
            g.fill(px, py, px + pw, py + ph, 0xFF000000);
            capture();
            draw(g, px, py, pw, ph, buildTag());
            g.drawString(font, Component.translatable(LANG + "bg.preview"), px + 3, py + 3, 0xFFFFFF);
        }

        private static void drawInputBg(GuiGraphics g, int x, int y, int w, int h, boolean editable) {
            // Keep the input background dark/default; mark availability only with the border.
            int border = editable ? 0xFFB0B0B0 : 0xFF8A3A3A;
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
            g.fill(x, y, x + w, y + h, 0xFF000000);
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
}
