package ru.b4lmor.bookapi.customnpcs.dictionary.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import ru.b4lmor.bookapi.customnpcs.dictionary.category.CategoryDef;

import javax.annotation.Nullable;

/**
 * Posted on the NeoForge event bus when a player unlocks a mob drop in the dictionary by killing a matching NPC.
 * The unlock has already been recorded and synced when this event is posted.
 */
public final class DictionaryDropUnlockedEvent extends Event {
    private final ServerPlayer player;
    private final String mobKey;
    private final int tab;
    private final String cloneId;
    private final String mobName;
    private final String mobTitle;
    private final ItemStack drop;
    private final float chance;
    private final boolean mobFirstUnlock;
    private final boolean categoryCompleted;
    @Nullable
    private final CategoryDef category;

    public DictionaryDropUnlockedEvent(ServerPlayer player, String mobKey, int tab, String cloneId,
                                       String mobName, String mobTitle, ItemStack drop, float chance,
                                       boolean mobFirstUnlock, boolean categoryCompleted,
                                       @Nullable CategoryDef category) {
        this.player = player;
        this.mobKey = mobKey;
        this.tab = tab;
        this.cloneId = cloneId;
        this.mobName = mobName;
        this.mobTitle = mobTitle;
        this.drop = drop.copy();
        this.chance = chance;
        this.mobFirstUnlock = mobFirstUnlock;
        this.categoryCompleted = categoryCompleted;
        this.category = category == null ? null : CategoryDef.fromTag(category.toTag());
    }

    public ServerPlayer player() {
        return player;
    }

    /** Dictionary mob key in the form {@code tab:cloneId}. */
    public String mobKey() {
        return mobKey;
    }

    public int tab() {
        return tab;
    }

    public String cloneId() {
        return cloneId;
    }

    public String mobName() {
        return mobName;
    }

    public String mobTitle() {
        return mobTitle;
    }

    /** A copy of the dropped item stack. */
    public ItemStack drop() {
        return drop.copy();
    }

    /** Configured drop chance in percent (0..100), or {@code -1} when unknown. */
    public float chance() {
        return chance;
    }

    /** True if this kill was the first time the player unlocked this mob in the dictionary. */
    public boolean mobFirstUnlock() {
        return mobFirstUnlock;
    }

    /** True if this drop made the mob's category fully completed for this player. */
    public boolean categoryCompleted() {
        return categoryCompleted;
    }

    /** The category containing this mob, or {@code null} if the mob is not in a category. */
    @Nullable
    public CategoryDef category() {
        return category == null ? null : CategoryDef.fromTag(category.toTag());
    }

    @Nullable
    public String categoryId() {
        return category == null ? null : category.id();
    }

    @Nullable
    public String categoryName() {
        return category == null ? null : category.name();
    }
}
