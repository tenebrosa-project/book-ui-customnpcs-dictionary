package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import ru.b4lmor.bookapi.customnpcs.dictionary.item.DictionaryNoteItem.DictionaryNoteTooltipComponent;

/** Renders the bound NPC model inside the dictionary note tooltip. */
public final class DictionaryNoteClientTooltip implements ClientTooltipComponent {
    private static final int W = 48;
    private static final int H = 52;

    private final CompoundTag model;

    public DictionaryNoteClientTooltip(DictionaryNoteTooltipComponent component) {
        this.model = component.model();
    }

    @Override
    public int getHeight() {
        return H;
    }

    @Override
    public int getWidth(Font font) {
        return W;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics g) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        Entity created;
        try {
            created = EntityType.create(model.copy(), Minecraft.getInstance().level).orElse(null);
        } catch (Exception ignored) {
            return;
        }
        if (created instanceof LivingEntity living) {
            // Tooltip text is still batched at this point. The entity renderer switches to its own
            // 3D projection and flushes the batch, which would draw the text with that projection
            // (making it invisible/misplaced). Flush the text with the normal GUI projection first.
            g.flush();

            float bbW = Math.max(living.getBbWidth(), 0.1f);
            float bbH = Math.max(living.getBbHeight(), 0.1f);
            int scale = Math.max(1, (int) Math.min((W - 6) / bbW, (H - 6) / bbH));
            // Look slightly to the mob's right and from above for a clearer angle.
            float lookX = x + W / 2f - 16f;
            float lookY = y + H / 2f + 12f;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, x + W, y + H, scale, 0.0f,
                    lookX, lookY, living);
        }
    }

    @Override
    public void renderText(Font font, int mouseX, int mouseY, Matrix4f matrix,
                           MultiBufferSource.BufferSource bufferSource) {
        // no extra text: name/title are regular tooltip lines
    }
}
