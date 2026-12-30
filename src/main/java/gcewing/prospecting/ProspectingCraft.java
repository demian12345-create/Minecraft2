package gcewing.prospecting;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import gcewing.prospecting.client.screen.GSAKitScreen;
import gcewing.prospecting.client.screen.SeismicRecorderScreen;
import gcewing.prospecting.command.ProspectingSurveyCommand;
import gcewing.prospecting.gametest.BlockPlacementTest;
import gcewing.prospecting.network.ProspectingNetwork;
import gcewing.prospecting.survey.network.SurveyChunkServerHandler;

@Mod(ProspectingCraft.MODID)
public class ProspectingCraft {

    public static final String MODID = "prospectingcraft";
    private static final Logger LOGGER = LogUtils.getLogger();

    public ProspectingCraft(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.COMMON, ProspectingConfig.SPEC);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(ProspectingNetwork::register);
        modEventBus.addListener(this::registerGameTests);

        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener(ProspectingSurveyCommand::register);
        LOGGER.info("ProspectingCraft loaded (NeoForge 1.21.1 port)");
    }

    private void registerGameTests(RegisterGameTestsEvent event) {
        event.register(BlockPlacementTest.class);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK, ModBlockEntities.SEISMIC_RECORDER.get(),
            (be, side) -> be.getInventory());
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK, ModBlockEntities.GSA_KIT.get(), (be, side) -> be.getInventory());
    }

    private void onServerTick(ServerTickEvent.Post event) {
        SurveyChunkServerHandler.INSTANCE.processRequests();
    }

    @EventBusSubscriber(modid = MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientEvents {

        @SubscribeEvent
        public static void registerScreens(RegisterMenuScreensEvent event) {
            event.register(ModMenus.SEISMIC_RECORDER.get(), SeismicRecorderScreen::new);
            event.register(ModMenus.GSA_KIT.get(), GSAKitScreen::new);
        }
    }
}
