package gcewing.prospecting.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import gcewing.prospecting.ProspectingCraft;
import gcewing.prospecting.blockentity.SeismicRecorderBlockEntity;
import gcewing.prospecting.menu.SeismicRecorderMenu;
import gcewing.prospecting.network.ProspectingNetwork.ActivateSurveyorPayload;

public class SeismicRecorderScreen extends AbstractContainerScreen<SeismicRecorderMenu> {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "textures/gui/seismic_recorder.png");

    private Button activateButton;

    public SeismicRecorderScreen(SeismicRecorderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 176;
        titleLabelY = 10000;
        inventoryLabelY = 10000;
    }

    @Override
    protected void init() {
        super.init();
        activateButton = Button.builder(
            Component.translatable("prospectingcraft.surveyor.activate"),
            button -> PacketDistributor.sendToServer(new ActivateSurveyorPayload(getMenu().getPos())))
            .bounds(leftPos + 112, topPos + 22, 48, 20)
            .build();
        addRenderableWidget(activateButton);
        updateActivateButton();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateActivateButton();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        drawProgress(graphics);
        graphics.drawCenteredString(font, "Geological Surveyor", leftPos + imageWidth / 2, topPos + 8, 0xFF004C66);
        drawStatus(graphics);
    }

    private SeismicRecorderBlockEntity.ReadyStatus currentStatus() {
        SeismicRecorderBlockEntity te = getMenu().getBlockEntity();
        // Client BE copy is kept in sync via getUpdatePacket, but the menu's synced
        // status slot is authoritative if the client copy has not caught up yet.
        if (te != null && te.getOwnerId() != null) return te.getReadyStatus();
        int ordinal = getMenu().getSyncData().get(2);
        SeismicRecorderBlockEntity.ReadyStatus[] values = SeismicRecorderBlockEntity.ReadyStatus.values();
        if (ordinal >= 0 && ordinal < values.length) return values[ordinal];
        return SeismicRecorderBlockEntity.ReadyStatus.OWN;
    }

    private void drawStatus(GuiGraphics graphics) {
        SeismicRecorderBlockEntity.ReadyStatus status = currentStatus();
        int color = status.error ? 0xFFFFFF00 : 0xFF00FF00;
        graphics.drawString(font, status.message, leftPos + 17, topPos + 64, color);
    }

    private void drawProgress(GuiGraphics graphics) {
        if (getMenu().getSyncData().get(0) != 0) {
            int phase = getMenu().getSyncData().get(1);
            int w = 7 * (phase / 8);
            if (w > 0) graphics.blit(TEXTURE, leftPos + 16, topPos + 80, w, 7, 0, 249, w, 7, 256, 256);
        }
    }

    private void updateActivateButton() {
        if (activateButton != null)
            activateButton.active = currentStatus() == SeismicRecorderBlockEntity.ReadyStatus.RDY;
    }
}
