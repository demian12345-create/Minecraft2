package gcewing.prospecting.client.xaero;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Shared render context: Xaero fills in the dimension currently displayed on the map. */
public final class SurveyElementContext {
    public ResourceKey<Level> dimension;
}
