package gcewing.prospecting.client.xaero;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureManager;

import xaero.map.element.MapElementRenderer;
import xaero.map.element.render.ElementRenderInfo;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;

/**
 * Draws surveyed ore columns onto Xaero's world map through its element pipeline.
 * The 1-block coloured square is drawn in the shadow/pre pass so Xaero waypoints and
 * labels stay on top of the survey layer.
 */
public final class SurveyElementRenderer
    extends MapElementRenderer<SurveyElement, SurveyElementContext, SurveyElementRenderer> {

    public SurveyElementRenderer() {
        super(new SurveyElementContext(), new SurveyElementProvider(), new SurveyElementReader());
    }

    // --- modern API ---

    @Override
    public void preRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        if (renderInfo != null) {
            this.context.dimension = renderInfo.mapDimension;
        }
    }

    @Override
    public void postRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
    }

    @Override
    public void renderElementShadow(SurveyElement element, boolean hovered, float optionalScale,
                                    double partialX, double partialY, ElementRenderInfo renderInfo,
                                    GuiGraphics guiGraphics, MultiBufferSource.BufferSource vanillaBufferSource,
                                    MultiTextureRenderTypeRendererProvider rendererProvider) {
        if (renderInfo != null && renderInfo.location == ElementRenderLocation.WORLD_MAP) {
            drawSquare(element, partialX, partialY, renderInfo.scale, guiGraphics);
        }
    }

    @Override
    public boolean renderElement(SurveyElement element, boolean hovered, double optionalDepth, float optionalScale,
                                 double partialX, double partialY, ElementRenderInfo renderInfo,
                                 GuiGraphics guiGraphics, MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider) {
        return true;
    }

    @Override
    public int getOrder() {
        return 50;
    }

    @Override
    public boolean shouldBeDimScaled() {
        return false;
    }

    // --- deprecated adapter API (base class forwards between the two) ---

    @Deprecated
    @Override
    public void beforeRender(int location, Minecraft mc, GuiGraphics guiGraphics, double cameraX, double cameraZ,
                             double mouseX, double mouseZ, float brightness, double scale, double screenSizeBasedScale,
                             TextureManager textureManager, Font fontRenderer,
                             MultiBufferSource.BufferSource vanillaBufferSource,
                             MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        // dimension is captured in preRender(ElementRenderInfo, ...)
    }

    @Deprecated
    @Override
    public void afterRender(int location, Minecraft mc, GuiGraphics guiGraphics, double cameraX, double cameraZ,
                            double mouseX, double mouseZ, float brightness, double scale, double screenSizeBasedScale,
                            TextureManager textureManager, Font fontRenderer,
                            MultiBufferSource.BufferSource vanillaBufferSource,
                            MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
    }

    @Deprecated
    @Override
    public void renderElementPre(int location, SurveyElement element, boolean hovered, Minecraft mc,
                                 GuiGraphics guiGraphics, double cameraX, double cameraZ, double mouseX, double mouseZ,
                                 float brightness, double scale, double screenSizeBasedScale,
                                 TextureManager textureManager, Font fontRenderer,
                                 MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider, float optionalScale,
                                 double partialX, double partialY, boolean cave, float partialTicks) {
        if (location == ElementRenderLocation.WORLD_MAP.getIndex()) {
            drawSquare(element, partialX, partialY, scale, guiGraphics);
        }
    }

    @Deprecated
    @Override
    public boolean renderElement(int location, SurveyElement element, boolean hovered, Minecraft mc,
                                 GuiGraphics guiGraphics, double cameraX, double cameraZ, double mouseX, double mouseZ,
                                 float brightness, double scale, double screenSizeBasedScale,
                                 TextureManager textureManager, Font fontRenderer,
                                 MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider, int elementIndex,
                                 double optionalDepth, float optionalScale, double partialX, double partialY,
                                 boolean cave, float partialTicks) {
        return true;
    }

    @Deprecated
    @Override
    public boolean shouldRender(int location, boolean shadow) {
        return location == ElementRenderLocation.WORLD_MAP.getIndex() && SurveyOverlayState.isEnabled();
    }

    // --- drawing ---

    private void drawSquare(SurveyElement element, double partialX, double partialY, double zoom, GuiGraphics guiGraphics) {
        if (!SurveyOverlayState.isEnabled() || zoom <= 0.0D) return;
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        try {
            pose.translate(partialX, partialY, 0.0D);
            int size = (int) Math.max(1, Math.ceil(zoom * element.sizeBlocks()));
            int half = size / 2;
            guiGraphics.fill(-half, -half, -half + size, -half + size, element.color());
        } finally {
            pose.popPose();
        }
    }
}
