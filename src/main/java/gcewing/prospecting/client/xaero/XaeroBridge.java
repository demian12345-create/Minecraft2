package gcewing.prospecting.client.xaero;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import xaero.map.WorldMap;
import xaero.map.element.MapElementRenderHandler;

/**
 * Registers the survey renderer with Xaero's element render handler. That handler is
 * (re)built during Xaero's own initialization, so registration is retried from the
 * client tick until the renderer has landed in the current handler instance.
 * This class must only be touched when Xaero's World Map is present.
 */
public final class XaeroBridge {

    private static final Logger LOGGER = LoggerFactory.getLogger(XaeroBridge.class);

    private static MapElementRenderHandler boundHandler;
    private static boolean registered;

    private XaeroBridge() {}

    public static boolean isRegistered() {
        return registered;
    }

    public static void ensureRegistered() {
        MapElementRenderHandler handler = WorldMap.mapElementRenderHandler;
        if (handler == null || handler == boundHandler) {
            return;
        }
        handler.add(new SurveyElementRenderer());
        boundHandler = handler;
        registered = true;
        LOGGER.info("ProspectingCraft: Ore Survey layer registered with Xaero's World Map");
    }
}
