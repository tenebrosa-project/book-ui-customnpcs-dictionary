package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the clone tabs configured for this world. */
public record DictionaryTabsPayload(int[] tabs) implements CustomPacketPayload {

    public static final Type<DictionaryTabsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "dictionary_tabs"));

    public static final StreamCodec<FriendlyByteBuf, DictionaryTabsPayload> CODEC =
            CustomPacketPayload.codec(DictionaryTabsPayload::write, DictionaryTabsPayload::new);

    private DictionaryTabsPayload(FriendlyByteBuf buf) {
        this(buf.readVarIntArray());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarIntArray(tabs);
    }

    public static void handle(DictionaryTabsPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ru.b4lmor.bookapi.customnpcs.dictionary.client.DictionaryClientTabs
                .set(payload.tabs()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
