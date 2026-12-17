package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.CardService;

/** Client -> server: send me what I may see of this entry (or, for admins, the raw data of every module). */
public record CardRequestPayload(String key, boolean forEdit) implements CustomPacketPayload {

    public static final Type<CardRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "card_request"));

    public static final StreamCodec<FriendlyByteBuf, CardRequestPayload> CODEC =
            CustomPacketPayload.codec(CardRequestPayload::write, CardRequestPayload::new);

    private CardRequestPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(128), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(key, 128);
        buf.writeBoolean(forEdit);
    }

    public static void handle(CardRequestPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CardService.onRequest(player, payload);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
