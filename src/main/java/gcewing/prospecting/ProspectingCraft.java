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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import gcewing.prospecting.client.SurveyMapClient;
import gcewing.prospecting.client.map.SurveyChunkClientHandler;
import gcewing.prospecting.client.screen.GSAKitScreen;
import gcewing.prospecting.client.xaero.SurveyOverlayState;
import gcewing.prospecting.client.xaero.XaeroBridge;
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

    /** Client game-bus events (tick / screen init are not mod-bus events). */
    @EventBusSubscriber(modid = MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    public static class ClientGameEvents {

        private static boolean xaeroBridgeFailureLogged;

        /** Keeps the Ore Survey layer registered with Xaero (when present) and its data fresh. */
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            if (!ModList.get().isLoaded("xaeroworldmap")) return;
            try {
                XaeroBridge.ensureRegistered();
            } catch (Throwable failure) {
                if (!xaeroBridgeFailureLogged) {
                    xaeroBridgeFailureLogged = true;
                    LOGGER.warn("ProspectingCraft: could not register Ore Survey layer with Xaero's World Map; "
                        + "the map button will open the standalone survey map instead", failure);
                }
                return;
            }
            if (SurveyOverlayState.isEnabled()) {
                SurveyChunkClientHandler.expirePending(mc.level);
                int playerX = mc.player.blockPosition().getX();
                int playerZ = mc.player.blockPosition().getZ();
                for (int chunkX = (playerX - 64) >> 4; chunkX <= (playerX + 63) >> 4; chunkX++)
                    for (int chunkZ = (playerZ - 64) >> 4; chunkZ <= (playerZ + 63) >> 4; chunkZ++)
                        SurveyChunkClientHandler.requestChunkIfNeeded(mc.level, chunkX, chunkZ);
                if (SurveyChunkClientHandler.getSelectionState() == null)
                    SurveyChunkClientHandler.requestSelectionState();
            }
        }

        /** Adds the Ore Survey toggle button at the left-middle of Xaero's map screen. */
        @SubscribeEvent
        public static void onScreenInit(ScreenEvent.Init.Post event) {
            Screen screen = event.getScreen();
            // Class-name check keeps this working (and safe) without a hard Xaero dependency.
            if (!screen.getClass().getName().equals("xaero.map.gui.GuiMap")) return;
            Button button = Button.builder(surveyButtonLabel(), btn -> {
                if (Screen.hasShiftDown()) {
                    SurveyMapClient.open();
                } else {
                    SurveyOverlayState.toggle();
                    btn.setMessage(surveyButtonLabel());
                }
            }).bounds(6, screen.height / 2 - 10, 104, 20).build();
            event.addListener(button);
        }

        private static Component surveyButtonLabel() {
            return Component.translatable(
                SurveyOverlayState.isEnabled()
                    ? "prospectingcraft.map.ore_survey.on"
                    : "prospectingcraft.map.ore_survey.off");
        }
    }
}
