package gcewing.prospecting.client.xaero;

import net.minecraft.client.Minecraft;
import xaero.lib.client.gui.widget.Tooltip;
import xaero.map.element.MapElementReader;
import xaero.map.element.render.ElementRenderLocation;

/** Positions, hit boxes and tooltips for surveyed-column markers on Xaero's map. */
public final class SurveyElementReader
    extends MapElementReader<SurveyElement, SurveyElementContext, SurveyElementRenderer> {

    private static final int HIT_BOX = 4;
    private static final int CULL_BOX = 32;

    @Override
    public boolean isHidden(SurveyElement element, SurveyElementContext context) {
        return !SurveyOverlayState.isEnabled()
            || context.dimension == null
            || !context.dimension.location().toString().equals(element.dimension());
    }

    @Override
    public double getRenderX(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return element.x() + element.sizeBlocks() / 2.0D;
    }

    @Override
    public double getRenderZ(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return element.z() + element.sizeBlocks() / 2.0D;
    }

    @Override
    public int getInteractionBoxLeft(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return -HIT_BOX;
    }

    @Override
    public int getInteractionBoxRight(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return HIT_BOX;
    }

    @Override
    public int getInteractionBoxTop(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return -HIT_BOX;
    }

    @Override
    public int getInteractionBoxBottom(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return HIT_BOX;
    }

    @Override
    public int getRenderBoxLeft(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return -CULL_BOX;
    }

    @Override
    public int getRenderBoxRight(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return CULL_BOX;
    }

    @Override
    public int getRenderBoxTop(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return -CULL_BOX;
    }

    @Override
    public int getRenderBoxBottom(SurveyElement element, SurveyElementContext context, float partialTicks) {
        return CULL_BOX;
    }

    @Override
    public int getLeftSideLength(SurveyElement element, Minecraft mc) {
        return 0;
    }

    @Override
    public String getMenuName(SurveyElement element) {
        return element.dominantOre();
    }

    @Override
    public String getFilterName(SurveyElement element) {
        return element.dominantOre();
    }

    @Override
    public int getMenuTextFillLeftPadding(SurveyElement element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(SurveyElement element) {
        return 0;
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return true;
    }

    @Override
    public boolean isInteractable(ElementRenderLocation location, SurveyElement element) {
        return true;
    }

    @Override
    public Tooltip getTooltip(SurveyElement element, SurveyElementContext context, boolean overMenu) {
        StringBuilder text = new StringBuilder(element.dominantOre());
        text.append(" [").append((int) element.x()).append(", ").append((int) element.z()).append(']');
        if (element.oreNames() != null && element.oreNames().size() > 1) {
            text.append(": ").append(String.join(", ", element.oreNames()));
        }
        return new Tooltip(net.minecraft.network.chat.Component.literal(text.toString()));
    }
}
