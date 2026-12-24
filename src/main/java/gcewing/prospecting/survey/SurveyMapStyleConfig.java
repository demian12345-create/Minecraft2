package gcewing.prospecting.survey;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import gcewing.prospecting.ProspectingConfig;

/** Client-side ore colors, unsurveyed styling, and global opacity from the NeoForge config. */
public final class SurveyMapStyleConfig {

    private static final Logger LOG = LogUtils.getLogger();
    private static final int DEFAULT_ORE_OPACITY_PERCENT = 100;
    private static final int DEFAULT_UNSURVEYED_COLOR = 0x777777;
    private static final int DEFAULT_UNSURVEYED_ALPHA = 110;
    private static final int DEFAULT_UNKNOWN_ORE_COLOR = 0xB06DD6;
    private static final Map<String, Integer> DEFAULT_ORE_COLORS = createDefaultOreColors();

    private static int oreOpacityPercent;
    private static int unsurveyedColor;
    private static int unsurveyedAlpha;
    private static int unknownOreColor;
    private static Map<String, Integer> oreColors;

    static { resetDefaults(); }

    private SurveyMapStyleConfig() {}

    public static void configureFromConfig() {
        resetDefaults();
        oreOpacityPercent = bounded(ProspectingConfig.oreOpacityPercent, 10, 200);
        unsurveyedAlpha = bounded(ProspectingConfig.unsurveyedOpacity, 0, 255);
        unsurveyedColor = configuredColor("unsurveyedColor", ProspectingConfig.unsurveyedColor, DEFAULT_UNSURVEYED_COLOR);
        unknownOreColor = configuredColor("unknownOreColor", ProspectingConfig.unknownOreColor, DEFAULT_UNKNOWN_ORE_COLOR);

        Map<String, Integer> configured = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        configured.putAll(DEFAULT_ORE_COLORS);
        for (String entry : ProspectingConfig.oreColorEntries) {
            if (entry == null) continue;
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                LOG.warn("Ignoring invalid Ore Survey color entry: {}", entry);
                continue;
            }
            String name = entry.substring(0, eq).trim();
            Integer parsed = parseColor(entry.substring(eq + 1));
            if (!name.isEmpty() && parsed != null) configured.put(name, parsed);
            else LOG.warn("Ignoring invalid Ore Survey color for {}: {}", name, entry);
        }
        oreColors = Collections.unmodifiableMap(configured);
    }

    public static int getOreColor(String oreName) {
        Integer color = oreName == null ? null : oreColors.get(oreName);
        return color == null ? unknownOreColor : color;
    }

    public static int getUnsurveyedColor() { return unsurveyedColor; }
    public static int getUnsurveyedAlpha() { return unsurveyedAlpha; }
    public static int getUnknownOreColor() { return unknownOreColor; }

    public static int applyOreOpacity(int serverAlpha) {
        if (serverAlpha <= 0 || serverAlpha > 255)
            throw new IllegalArgumentException("Server ore alpha must be between 1 and 255");
        return bounded((int) Math.round(serverAlpha * oreOpacityPercent / 100.0), 1, 255);
    }

    static Integer parseColor(String value) {
        if (value == null) return null;
        String hex = value.trim();
        if (hex.startsWith("#")) hex = hex.substring(1);
        else if (hex.startsWith("0x") || hex.startsWith("0X")) hex = hex.substring(2);
        if (hex.length() != 6) return null;
        try { return Integer.parseInt(hex, 16); } catch (NumberFormatException exception) { return null; }
    }

    static void resetDefaults() {
        oreOpacityPercent = DEFAULT_ORE_OPACITY_PERCENT;
        unsurveyedColor = DEFAULT_UNSURVEYED_COLOR;
        unsurveyedAlpha = DEFAULT_UNSURVEYED_ALPHA;
        unknownOreColor = DEFAULT_UNKNOWN_ORE_COLOR;
        Map<String, Integer> defaults = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        defaults.putAll(DEFAULT_ORE_COLORS);
        oreColors = Collections.unmodifiableMap(defaults);
    }

    private static int configuredColor(String key, String value, int defaultColor) {
        Integer parsed = parseColor(value);
        if (parsed != null) return parsed;
        LOG.warn("Ignoring invalid Ore Survey {}: {}", key, value);
        return defaultColor;
    }

    private static int bounded(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(value, maximum));
    }

    private static Map<String, Integer> createDefaultOreColors() {
        Map<String, Integer> colors = new LinkedHashMap<String, Integer>();
        colors.put("Coal", 0x171618);
        colors.put("Copper", 0xBA633C);
        colors.put("Iron", 0x999999);
        colors.put("Gold", 0xC59334);
        colors.put("Redstone", 0x603736);
        colors.put("Lapis", 0x1E349E);
        colors.put("Diamond", 0x87E6E6);
        colors.put("Emerald", 0x22913F);
        colors.put("Quartz", 0xB1A59D);
        colors.put("NetheriteScrap", 0x604038);
        colors.put("Debris", 0x604038);
        colors.put("Aluminum", 0x9BA4AB);
        colors.put("Lead", 0x474753);
        colors.put("Nickel", 0xA28F87);
        colors.put("Silver", 0xD9E7F2);
        colors.put("Tin", 0xB0C4DE);
        colors.put("Uranium", 0x686F64);
        colors.put("Thorium", 0x7B452C);
        colors.put("Zinc", 0x8B8587);
        colors.put("Cobalt", 0x667391);
        colors.put("CertusQuartz", 0xA4C5DD);
        colors.put("ChargedCertusQuartz", 0xA9C9E0);
        return Collections.unmodifiableMap(colors);
    }
}
