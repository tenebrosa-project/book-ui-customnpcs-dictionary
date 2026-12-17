package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.client.CardClient;

/** Server -> client (admins only): the raw stored data of every module; opens the card settings menu. */
public record CardEditDataPayload(String key, CompoundTag modules) implements CustomPacketPayload {

    public static final Type<CardEditDataPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "card_edit_data"));

    public static final StreamCodec<FriendlyByteBuf, CardEditDataPayload> CODEC =
            CustomPacketPayload.codec(CardEditDataPayload::write, CardEditDataPayload::new);

    private CardEditDataPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(128), readModules(buf));
    }

    private static CompoundTag readModules(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(key, 128);
        buf.writeNbt(modules);
    }

    public static void handle(CardEditDataPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> CardClient.onEditData(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
