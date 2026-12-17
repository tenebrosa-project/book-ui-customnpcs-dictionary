package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

/**
 * Draws the "thread" between two cards: a line that waves like a string. Style comes from the category:
 * color (ARGB), width (px), dash / gap (px, dash 0 = solid), amp (wave height, px), len (wavelength, px),
 * speed (0-10). Drawn pixel by pixel with fill(), so it needs no custom render types. Opaque colors look best.
 */
final class LinkRenderer {
    private LinkRenderer() {
    }

    static void draw(GuiGraphics g, float x0, float y0, float x1, float y1, CompoundTag style, float timeSeconds) {
        int color = style.getInt("color");
        int width = Math.max(1, Math.min(4, style.getInt("width")));
        int dash = style.getInt("dash");
        int gap = Math.max(1, style.getInt("gap"));
        float amp = style.getInt("amp");
        float wavelength = Math.max(6, style.getInt("len"));
        float phase = timeSeconds * style.getInt("speed") * 0.6f;

        float dx = x1 - x0;
        float dy = y1 - y0;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < 1f) {
            return;
        }
        float ux = dx / dist;
        float uy = dy / dist;
        float nx = -uy;
        float ny = ux;
        float k = (float) (2 * Math.PI / wavelength);

        int lastX = Integer.MIN_VALUE;
        int lastY = Integer.MIN_VALUE;
        for (float t = 0; t <= dist; t += 1f) {
            if (dash > 0 && t % (dash + gap) >= dash) {
                continue;
            }
            // the envelope keeps both ends pinned to the cards, two sines make the motion look organic
            float envelope = (float) Math.sin(Math.PI * t / dist);
            float wave = (float) (0.75 * Math.sin(k * t + phase) + 0.25 * Math.sin(2.3 * k * t - 1.4 * phase));
            float offset = amp * envelope * wave;
            int px = Math.round(x0 + ux * t + nx * offset);
            int py = Math.round(y0 + uy * t + ny * offset);
            if (px == lastX && py == lastY) {
                continue;
            }
            lastX = px;
            lastY = py;
            g.fill(px, py, px + width, py + width, color);
        }
    }
}
