package ru.b4lmor.bookapi.customnpcs.dictionary;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import noppes.npcs.api.event.NpcEvent;
import noppes.npcs.api.wrapper.WrapperNpcAPI;
import org.slf4j.Logger;
import ru.b4lmor.bookapi.customnpcs.dictionary.config.DictionaryConfig;
import ru.b4lmor.bookapi.customnpcs.dictionary.item.DictionaryItems;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.DictionaryAttachments;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.DictionaryService;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(BookUICustomNPCsDictionary.MODID)
public class BookUICustomNPCsDictionary {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "bookuicustomnpcsdictionary";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public BookUICustomNPCsDictionary(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, DictionaryConfig.SPEC);
        DictionaryAttachments.ATTACHMENTS.register(modEventBus);
        DictionaryItems.ITEMS.register(modEventBus);
        modEventBus.addListener(this::onConfigEvent);
        modEventBus.addListener(this::buildCreativeTabs);

        // CustomNPCs has its own event bus for the script-facing API. NpcEvent.DiedEvent is posted
        // with the exact list of items that are about to be dropped, which is what the dictionary needs.
        WrapperNpcAPI.EVENT_BUS.addListener((NpcEvent.DiedEvent event) -> DictionaryService.onNpcDied(event));
    }

    private void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(DictionaryItems.DICTIONARY_NOTE.get());
        }
    }

    /** Server config is loaded after the first login on an integrated server: resend the tabs then. */
    private void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getType() != ModConfig.Type.SERVER
                || event.getConfig().getSpec() != DictionaryConfig.SPEC) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            DictionaryService.syncTabs(player);
        }
    }
}
