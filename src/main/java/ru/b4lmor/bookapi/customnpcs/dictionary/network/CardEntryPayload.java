package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.client.CardClient;

/**
 * Server -> client: what THIS player may see of an entry, as one view tag per module
 * (module id -> whatever {@code CardModule.view} returned). Modules without stored data are absent.
 */
public record CardEntryPayload(String key, boolean canEdit, CompoundTag views) implements CustomPacketPayload {

    public static final Type<CardEntryPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "card_entry"));

    public static final StreamCodec<FriendlyByteBuf, CardEntryPayload> CODEC =
            CustomPacketPayload.codec(CardEntryPayload::write, CardEntryPayload::new);

    private CardEntryPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(128), buf.readBoolean(), readViews(buf));
    }

    private static CompoundTag readViews(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(key, 128);
        buf.writeBoolean(canEdit);
        buf.writeNbt(views);
    }

    public static void handle(CardEntryPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> CardClient.onEntry(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
