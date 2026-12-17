package ru.b4lmor.bookapi.customnpcs.dictionary.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import noppes.npcs.entity.EntityNPCInterface;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.DictionaryService;

import java.util.List;
import java.util.Optional;

/**
 * A note that can be bound to a saved CustomNPCs clone by an operator in creative mode.
 * Any player can then use it (Shift+RMB) to unlock that NPC and all of its drops in the dictionary.
 */
public class DictionaryNoteItem extends Item {
    public static final String TAG_KEY = "DictionaryNpc";
    public static final String TAG_TAB = "tab";
    public static final String TAG_ID = "id";
    public static final String TAG_NAME = "name";
    public static final String TAG_TITLE = "title";
    public static final String TAG_MODEL = "model";

    public DictionaryNoteItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (!(target instanceof EntityNPCInterface npc)) {
            return InteractionResult.PASS;
        }
        Level level = player.level();
        if (level.isClientSide()) {
            return canBind(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !canBind(serverPlayer)) {
            return InteractionResult.PASS;
        }

        boolean bound = DictionaryService.bindNote(serverPlayer, npc, stack);
        if (bound) {
            // CustomData is written on the server stack; re-set it so the slot is marked dirty
            // and the client receives the bound note immediately.
            player.setItemInHand(hand, stack);
            serverPlayer.inventoryMenu.broadcastChanges();
            serverPlayer.containerMenu.broadcastChanges();
        }
        return bound ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        NoteData data = read(stack);
        if (data == null) {
            return InteractionResultHolder.pass(stack);
        }
        // Only Shift+RMB consumes the note's knowledge, as requested.
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DictionaryService.unlockFromNote(serverPlayer, data.tab(), data.id(), data.name());
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
            // The note is spent once read.
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        NoteData data = read(stack);
        if (data == null) {
            return super.getName(stack);
        }
        // Name first. Fall back to the default item name only when the note is unbound.
        return Component.literal(data.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        NoteData data = read(stack);
        // Title right after the item name (before "Read to add..." / description).
        if (data != null && data.title() != null && !data.title().isBlank()) {
            lines.add(Component.literal(data.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }
        lines.add(Component.translatable("item.bookuicustomnpcsdictionary.dictionary_note.desc")
                .withStyle(ChatFormatting.GRAY));
        if (data == null) {
            lines.add(Component.translatable("item.bookuicustomnpcsdictionary.dictionary_note.empty")
                    .withStyle(ChatFormatting.YELLOW));
            lines.add(Component.translatable("item.bookuicustomnpcsdictionary.dictionary_note.bind_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.translatable("item.bookuicustomnpcsdictionary.dictionary_note.after_bind")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable("item.bookuicustomnpcsdictionary.dictionary_note.use_hint")
                .withStyle(ChatFormatting.GREEN));
        if (flag.isAdvanced()) {
            lines.add(Component.translatable("item.bookuicustomnpcsdictionary.dictionary_note.advanced",
                    data.tab(), data.id()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        NoteData data = read(stack);
        if (data == null || data.model() == null) {
            return Optional.empty();
        }
        return Optional.of(new DictionaryNoteTooltipComponent(data.model()));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return read(stack) != null;
    }

    public static void write(ItemStack stack, int tab, String id, String name, String title, CompoundTag model) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_TAB, tab);
        tag.putString(TAG_ID, id == null ? "" : id);
        tag.putString(TAG_NAME, name == null ? "" : name);
        tag.putString(TAG_TITLE, title == null ? "" : title);
        if (model != null) {
            tag.put(TAG_MODEL, model.copy());
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tagWrapper(tag)));
    }

    public static NoteData read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag root = data.copyTag();
        CompoundTag tag = root.contains(TAG_KEY) ? root.getCompound(TAG_KEY) : root;
        if (!tag.contains(TAG_ID) || !tag.contains(TAG_TAB)) {
            if (!root.contains(TAG_ID) || !root.contains(TAG_TAB)) {
                return null;
            }
            tag = root;
        }
        String id = tag.getString(TAG_ID);
        if (id.isBlank()) {
            return null;
        }
        int tab = tag.getInt(TAG_TAB);
        String name = tag.contains(TAG_NAME) ? tag.getString(TAG_NAME) : id;
        String title = tag.contains(TAG_TITLE) ? tag.getString(TAG_TITLE) : "";
        CompoundTag model = tag.contains(TAG_MODEL, Tag.TAG_COMPOUND)
                ? tag.getCompound(TAG_MODEL) : null;
        return new NoteData(tab, id, name, title, model);
    }

    private static CompoundTag tagWrapper(CompoundTag payload) {
        CompoundTag root = new CompoundTag();
        root.put(TAG_KEY, payload);
        return root;
    }

    private static boolean canBind(Player player) {
        return player.isCreative() && player.hasPermissions(2);
    }

    public record NoteData(int tab, String id, String name, String title, CompoundTag model) {
    }

    /** Common-side tooltip payload; rendering is registered on the client. */
    public record DictionaryNoteTooltipComponent(CompoundTag model) implements TooltipComponent {
    }
}
