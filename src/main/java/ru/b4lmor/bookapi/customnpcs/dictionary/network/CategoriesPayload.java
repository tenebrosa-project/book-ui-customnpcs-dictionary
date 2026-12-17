package ru.b4lmor.bookapi.customnpcs.dictionary.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.bookapi.customnpcs.dictionary.BookUICustomNPCsDictionary;
import ru.b4lmor.bookapi.customnpcs.dictionary.client.CategoryClient;

/**
 * Server -> client: the categories THIS player may see (hidden ones are not sent) as {@code {list:[def, ...]}}.
 *
 * @param admin  the player may edit categories (shows the admin buttons)
 * @param empty  no category exists at all on the server: clients show the plain list of all mobs
 */
public record CategoriesPayload(boolean admin, boolean empty, CompoundTag data) implements CustomPacketPayload {

    public static final Type<CategoriesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    BookUICustomNPCsDictionary.MODID, "categories"));

    public static final StreamCodec<FriendlyByteBuf, CategoriesPayload> CODEC =
            CustomPacketPayload.codec(CategoriesPayload::write, CategoriesPayload::new);

    private CategoriesPayload(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readBoolean(), readData(buf));
    }

    private static CompoundTag readData(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(admin);
        buf.writeBoolean(empty);
        buf.writeNbt(data);
    }

    public static void handle(CategoriesPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> CategoryClient.onCategories(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
