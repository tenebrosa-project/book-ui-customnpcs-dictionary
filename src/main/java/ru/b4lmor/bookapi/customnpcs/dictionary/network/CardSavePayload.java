package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.CardService;

/**
 * Client -> server: an admin saved ONE module of a card. Permission, key and data are all re-checked
 * (and the data sanitized by the module) on the server.
 */
public record CardSavePayload(String key, String module, CompoundTag data) implements CustomPacketPayload {

    public static final Type<CardSavePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "card_save"));

    public static final StreamCodec<FriendlyByteBuf, CardSavePayload> CODEC =
            CustomPacketPayload.codec(CardSavePayload::write, CardSavePayload::new);

    private CardSavePayload(FriendlyByteBuf buf) {
        this(buf.readUtf(128), buf.readUtf(32), readData(buf));
    }

    private static CompoundTag readData(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(key, 128);
        buf.writeUtf(module, 32);
        buf.writeNbt(data);
    }

    public static void handle(CardSavePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CardService.onSave(player, payload);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
