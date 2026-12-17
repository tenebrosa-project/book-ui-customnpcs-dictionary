package ru.b4lmor.bookapi.customnpcs.dictionary.card;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * One customization of a mob card (Info text, background, name format, ...), server side.
 * Every module owns one {@link CompoundTag} per entry; the framework stores it, sends it, and calls these hooks.
 * <p>
 * To add a customization: implement this interface, add the instance to {@link CardModules}, and write the matching
 * client class (see {@code CardClientModule}). Nothing else (network, storage, hub menu) needs to change.
 */
public interface CardModule {
    /** Unique key of the module, also the key of its data inside the entry. */
    String id();

    /** Validates/clamps data received from an admin client. Runs on the server on every save. */
    CompoundTag sanitize(CompoundTag data);

    /** True when the data is all defaults; such data is not stored. */
    boolean isEmpty(CompoundTag data);

    /**
     * What this player is allowed to see of the stored data. The default passes everything through; override it to
     * hide parts per player (Info does this with its visibility conditions). Return null to send nothing.
     */
    default CompoundTag view(ServerPlayer player, String key, CompoundTag data, boolean admin) {
        return data;
    }

    /** Called after a successful save, e.g. to warn the admin about broken references. */
    default void afterSave(ServerPlayer admin, CompoundTag data) {
    }
}
