package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.CategoryService;

/**
 * Client -> server: an admin edits categories. One packet for every edit; {@code action} is one of
 * create / update / delete / assign / move / link (see {@code CategoryService}). Permission and every argument
 * are checked on the server.
 */
public record CategoryActionPayload(String action, CompoundTag args) implements CustomPacketPayload {

    public static final Type<CategoryActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "category_action"));

    public static final StreamCodec<FriendlyByteBuf, CategoryActionPayload> CODEC =
            CustomPacketPayload.codec(CategoryActionPayload::write, CategoryActionPayload::new);

    private CategoryActionPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(16), readArgs(buf));
    }

    private static CompoundTag readArgs(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(action, 16);
        buf.writeNbt(args);
    }

    public static void handle(CategoryActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CategoryService.onAction(player, payload);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
