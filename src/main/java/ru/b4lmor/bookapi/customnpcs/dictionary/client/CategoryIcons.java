package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ru.b4lmor.bookapi.api.client.widgets.EntityPreview;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;
import ru.b4lmor.customnpcs.npcsync.client.ClientCloneCache;

import java.util.Map;

/** Drawing of mob models and category avatars inside square slots. */
final class CategoryIcons {
    private static final ResourceLocation QUESTION = ResourceLocation.fromNamespaceAndPath(
            BookUICustomNPCsDictionary.MODID, "textures/gui/question_mark.png");

    private CategoryIcons() {
    }

    static void question(GuiGraphics g, int x, int y, int size) {
        // The source texture is 32x32; scale proportionally to the slot so it stays framed when zoomed.
        int q = Math.max(6, Math.round(size * 0.5f));
        q = Math.min(q, size);
        g.blit(QUESTION, x + (size - q) / 2, y + (size - q) / 2, q, q, 0, 0, 32, 32, 32, 32);
    }

    /** The mob's model in a slot, or a "?" if it is not revealed (or its model has not loaded yet). */
    static void mob(GuiGraphics g, DictionaryEntries.Entry entry, boolean reveal, int x, int y, int size) {
        if (entry == null || !(entry.known() || reveal)) {
            question(g, x, y, size);
            return;
        }
        LivingEntity entity = ClientCloneCache.entity(entry.tab(), entry.summary().id());
        if (entity == null) {
            question(g, x, y, size);
            return;
        }
        float cx = x + size / 2f;
        float cy = y + size / 2f;
        EntityPreview.render(g, x + 2, y + 2, x + size - 2, y + size - 2, 2,
                entity, DictionaryMobLooks.lookX(entry.key(), entity, cx), cy);
    }

    /** Category avatar: an item, or a mob (its look is shown even if the player has not met it yet). */
    static void avatar(GuiGraphics g, CategoryDef.Icon icon, Map<String, DictionaryEntries.Entry> byKey,
                       int x, int y, int size) {
        if (CategoryDef.ICON_MOB.equals(icon.type())) {
            mob(g, byKey.get(icon.value()), true, x, y, size);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(icon.value());
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            question(g, x, y, size);
            return;
        }
        g.renderItem(new ItemStack(item), x + (size - 16) / 2, y + (size - 16) / 2);
    }
}
