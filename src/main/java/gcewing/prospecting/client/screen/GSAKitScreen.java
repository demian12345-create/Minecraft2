package gcewing.prospecting.client.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import gcewing.prospecting.ProspectingCraft;
import gcewing.prospecting.blockentity.GSAKitBlockEntity;
import gcewing.prospecting.menu.GSAKitMenu;

public class GSAKitScreen extends AbstractContainerScreen<GSAKitMenu> {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "textures/gui/gsa_kit.png");

    public GSAKitScreen(GSAKitMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 224;
        imageHeight = 192;
        titleLabelY = 10000;
        inventoryLabelY = 10000;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        drawProgress(graphics);
        drawResults(graphics);
        graphics.drawString(font, "Sample Analysis Kit", leftPos + 8, topPos + 8, 0xFF004C66);
    }

    private void drawProgress(GuiGraphics graphics) {
        if (getMenu().getSyncData().get(0) == GSAKitBlockEntity.State.ANALYSING.ordinal()) {
            int yMin = getMenu().getSyncData().get(2);
            int yMax = getMenu().getSyncData().get(3);
            int yCurrent = getMenu().getSyncData().get(1);
            if (yMax > yMin) {
                double progress = (double) (yCurrent - yMin) / (double) (yMax - yMin);
                int h = (int) (progress * 32);
                if (h > 0)
                    graphics.blit(TEXTURE, leftPos + 144, topPos + 11 + 32 - h, 16, h, 240, 32 - h, 16, h, 256, 256);
            }
        }
    }

    private void drawResults(GuiGraphics graphics) {
        GSAKitBlockEntity te = getMenu().getBlockEntity();
        List<Component> lines = formatResults(te);
        int y = topPos + 47;
        for (Component line : lines) {
            graphics.drawString(font, line, leftPos + 105, y, 0xFF0000FF);
            y += 10;
        }
    }

    private List<Component> formatResults(GSAKitBlockEntity te) {
        List<Component> lines = new ArrayList<Component>();
        String heading = "";
        if (te != null && te.getSamplePos() != null) {
            heading = String.format(
                "X:%s Y:%s Z:%s", te.getSamplePos().getX(), te.getSamplePos().getY(), te.getSamplePos().getZ());
        }
        lines.add(Component.literal(heading));
        List<GSAKitBlockEntity.Bucket> results = te == null ? null : te.getResults();
        if (results != null) {
            int n = 0;
            for (GSAKitBlockEntity.Bucket b : results) {
                if (n++ >= 12) break;
                double percent = 100 * b.weight;
                String spc;
                if (percent >= 0.01) spc = String.format("%.2g%%", percent);
                else if (percent >= 0.0001) spc = String.format("%.2gppm", percent * 10000);
                else spc = "<1ppm";
                lines.add(Component.literal(String.format("%s %s", spc, b.name)));
            }
        }
        return lines;
    }
}
