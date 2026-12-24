package gcewing.prospecting.client.map;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import gcewing.prospecting.survey.SurveyChunkSnapshot;
import gcewing.prospecting.survey.SurveyColumnSnapshot;
import gcewing.prospecting.survey.SurveyOreSelectionState;

/**
 * Built-in survey map view (standalone replacement for the 1.7.10 Navigator/Xaero layer): renders cached
 * tier-limited chunk snapshots for the 128x128 area around the player and requests missing chunks.
 */
public class SurveyMapScreen extends Screen {

    private static final int VIEW_BLOCKS = 128;
    private static final int SCALE = 2;
    private static final int MAP_SIZE = VIEW_BLOCKS * SCALE;

    private int offsetX;
    private int offsetZ;

    public SurveyMapScreen() {
        super(Component.translatable("prospectingcraft.survey_map.title"));
    }

    @Override
    protected void init() {
        super.init();
        SurveyChunkClientHandler.requestSelectionState();
        int buttonY = height - 28;
        addRenderableWidget(Button.builder(Component.translatable("prospectingcraft.survey_map.refresh"), button -> {
            SurveyChunkClientHandler.clearCache();
            offsetX = 0;
            offsetZ = 0;
        }).bounds(width / 2 - 52, buttonY, 48, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("prospectingcraft.survey_map.close"), button -> onClose())
            .bounds(width / 2 + 4, buttonY, 48, 20).build());
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) {
            offsetX -= (int) Math.round(dragX / SCALE);
            offsetZ -= (int) Math.round(dragY / SCALE);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF1E1E1E);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);

        Player player = minecraft == null ? null : minecraft.player;
        int left = width / 2 - MAP_SIZE / 2;
        int top = 36;
        if (player == null) {
            graphics.drawCenteredString(
                font, Component.translatable("prospectingcraft.survey_map.no_player"), width / 2, top + 40, 0xFFFF5555);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        if (minecraft.level != null) SurveyChunkClientHandler.expirePending(minecraft.level);
        int centerX = player.blockPosition().getX() + offsetX;
        int centerZ = player.blockPosition().getZ() + offsetZ;
        int minX = centerX - VIEW_BLOCKS / 2;
        int minZ = centerZ - VIEW_BLOCKS / 2;
        String dimension = dimensionId(player);

        for (int blockZ = minZ; blockZ < minZ + VIEW_BLOCKS; blockZ++) {
            for (int blockX = minX; blockX < minX + VIEW_BLOCKS; blockX++) {
                int chunkX = blockX >> 4;
                int chunkZ = blockZ >> 4;
                if ((blockX & 15) == 0 && (blockZ & 15) == 0 && minecraft.level != null)
                    SurveyChunkClientHandler.requestChunkIfNeeded(minecraft.level, chunkX, chunkZ);
                SurveyChunkSnapshot snapshot = SurveyChunkClientHandler.getSnapshot(dimension, chunkX, chunkZ);
                int color = columnColor(snapshot == null ? null : snapshot.getColumn(blockX & 15, blockZ & 15));
                int px = left + (blockX - minX) * SCALE;
                int py = top + (blockZ - minZ) * SCALE;
                graphics.fill(px, py, px + SCALE, py + SCALE, color);
            }
        }
        graphics.fill(left - 1, top - 1, left + MAP_SIZE + 1, top, 0xFF000000);
        graphics.fill(left - 1, top + MAP_SIZE, left + MAP_SIZE + 1, top + MAP_SIZE + 1, 0xFF000000);
        graphics.fill(left - 1, top, left, top + MAP_SIZE, 0xFF000000);
        graphics.fill(left + MAP_SIZE, top, left + MAP_SIZE + 1, top + MAP_SIZE, 0xFF000000);

        drawSelectionSummary(graphics, top + MAP_SIZE + 8);
        drawHoverTooltip(graphics, mouseX, mouseY, left, top, minX, minZ, dimension);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static String dimensionId(Player player) {
        return player.level().dimension().location().toString();
    }

    private static int columnColor(SurveyColumnSnapshot column) {
        if (column == null) return 0xFF3A3A3A;
        return switch (column.getState()) {
            case UNSURVEYED -> argb(SurveyMapStyle.getUnsurveyedAlpha(), SurveyMapStyle.getUnsurveyedColor());
            case SURVEYED_EMPTY -> 0xFF2E3B2E;
            case ORE_BEARING -> argb(
                SurveyMapStyle.getRenderedOreAlpha(column.getOreAlpha()),
                SurveyMapStyle.getOreColor(column.getDominantOreName()));
        };
    }

    private static int argb(int alpha, int rgb) {
        return ((alpha & 0xFF) << 24) | (rgb & 0xFFFFFF);
    }

    private void drawSelectionSummary(GuiGraphics graphics, int y) {
        SurveyOreSelectionState state = SurveyChunkClientHandler.getSelectionState();
        Component line;
        if (state == null) {
            line = Component.translatable("prospectingcraft.map.ore_selection.loading");
        } else if (state.getSelection().getMode() == gcewing.prospecting.survey.SurveyOreSelection.Mode.SHOW_ALL) {
            line = Component.translatable("prospectingcraft.map.ore_selection.show_all");
        } else {
            line = Component.translatable(
                "prospectingcraft.map.ore_selection.selected",
                state.getSelection().getSelectedOreNames().size(), state.getSelectableOreNames().size());
        }
        graphics.drawCenteredString(font, line, width / 2, y, 0xFFAAAAAA);
    }

    private void drawHoverTooltip(GuiGraphics graphics, int mouseX, int mouseY, int left, int top, int minX, int minZ,
        String dimension) {
        if (mouseX < left || mouseX >= left + MAP_SIZE || mouseY < top || mouseY >= top + MAP_SIZE) return;
        int blockX = minX + (mouseX - left) / SCALE;
        int blockZ = minZ + (mouseY - top) / SCALE;
        SurveyChunkSnapshot snapshot = SurveyChunkClientHandler.getSnapshot(dimension, blockX >> 4, blockZ >> 4);
        if (snapshot == null) return;
        SurveyColumnSnapshot column = snapshot.getColumn(blockX & 15, blockZ & 15);
        if (column.getState() != SurveyColumnSnapshot.State.ORE_BEARING) return;
        List<Component> lines = new ArrayList<Component>();
        lines.add(Component.literal(String.format("X %s, Z %s", blockX, blockZ)));
        for (String oreName : column.getTopOreNames()) lines.add(Component.literal(oreName));
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }
}
