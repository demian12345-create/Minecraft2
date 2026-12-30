package gcewing.prospecting.client.xaero;

/** Client-side on/off state of the Ore Survey layer shown on Xaero's World Map. */
public final class SurveyOverlayState {

    private static boolean enabled = true;

    private SurveyOverlayState() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
    }
}
