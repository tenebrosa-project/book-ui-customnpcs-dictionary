package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Map;

/**
 * Full snapshot of the player's dictionary progress. The payload is tiny (a few dozen item ids),
 * so sending the whole map after every unlock is cheaper than maintaining incremental state.
 */
public record DictionarySyncPayload(Map<String, List<ResourceLocation>> discovered)
        implements CustomPacketPayload {

    public static final Type<DictionarySyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "dictionary_sync"));

    public static final StreamCodec<FriendlyByteBuf, DictionarySyncPayload> CODEC =
            CustomPacketPayload.codec(DictionarySyncPayload::write, DictionarySyncPayload::new);

    private DictionarySyncPayload(FriendlyByteBuf buf) {
        this(buf.readMap(FriendlyByteBuf::readUtf,
                b -> b.readList(FriendlyByteBuf::readResourceLocation)));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeMap(discovered, FriendlyByteBuf::writeUtf,
                (b, list) -> b.writeCollection(list, FriendlyByteBuf::writeResourceLocation));
    }

    public static void handle(DictionarySyncPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> DictionaryClientBridge.apply(payload.discovered()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
