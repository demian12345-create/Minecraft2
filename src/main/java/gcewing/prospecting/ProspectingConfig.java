package gcewing.prospecting;

import java.util.List;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import gcewing.prospecting.survey.SurveyMapStyleConfig;
import gcewing.prospecting.survey.SurveyTier;

/** Common config: server survey accuracy plus client map styling (same file in single-player). */
@EventBusSubscriber(modid = "prospectingcraft", bus = EventBusSubscriber.Bus.MOD)
public final class ProspectingConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue BASE_CELL_SIZE;
    private static final ModConfigSpec.IntValue BASE_READING_RADIUS;
    private static final ModConfigSpec.IntValue BASE_TOOLTIP_LIMIT;
    private static final ModConfigSpec.IntValue BASE_STRENGTH_BANDS;
    private static final ModConfigSpec.IntValue BASE_BLOCKS_PER_STRENGTH_BAND;
    private static final ModConfigSpec.IntValue STEEL_CELL_SIZE;
    private static final ModConfigSpec.IntValue STEEL_READING_RADIUS;
    private static final ModConfigSpec.IntValue STEEL_TOOLTIP_LIMIT;
    private static final ModConfigSpec.IntValue STEEL_STRENGTH_BANDS;
    private static final ModConfigSpec.IntValue STEEL_BLOCKS_PER_STRENGTH_BAND;
    private static final ModConfigSpec.IntValue DESH_CELL_SIZE;
    private static final ModConfigSpec.IntValue DESH_READING_RADIUS;
    private static final ModConfigSpec.IntValue DESH_TOOLTIP_LIMIT;
    private static final ModConfigSpec.IntValue ORE_OPACITY_PERCENT;
    private static final ModConfigSpec.ConfigValue<String> UNSURVEYED_COLOR;
    private static final ModConfigSpec.IntValue UNSURVEYED_OPACITY;
    private static final ModConfigSpec.ConfigValue<String> UNKNOWN_ORE_COLOR;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ORE_COLORS;

    public static final ModConfigSpec SPEC;

    // Live copies (defaults until the config file has loaded).
    public static int baseCellSize = 24;
    public static int baseReadingRadius = 16;
    public static int baseTooltipLimit = 1;
    public static int baseStrengthBands = 3;
    public static int baseBlocksPerStrengthBand = 8;
    public static int steelCellSize = 12;
    public static int steelReadingRadius = 6;
    public static int steelTooltipLimit = 3;
    public static int steelStrengthBands = 5;
    public static int steelBlocksPerStrengthBand = 4;
    public static int deshCellSize = 1;
    public static int deshReadingRadius = 0;
    public static int deshTooltipLimit = 5;
    public static int oreOpacityPercent = 100;
    public static String unsurveyedColor = "#777777";
    public static int unsurveyedOpacity = 110;
    public static String unknownOreColor = "#B06DD6";
    public static List<? extends String> oreColorEntries = defaultOreColorEntries();

    static {
        BUILDER.push("surveyAccuracy");
        BASE_CELL_SIZE = BUILDER.defineInRange("baseCellSize", 24, 1, 64);
        BASE_READING_RADIUS = BUILDER.defineInRange("baseReadingRadius", 16, 0, 64);
        BASE_TOOLTIP_LIMIT = BUILDER.defineInRange("baseTooltipLimit", 1, 1, 5);
        BASE_STRENGTH_BANDS = BUILDER.defineInRange("baseStrengthBands", 3, 1, 10);
        BASE_BLOCKS_PER_STRENGTH_BAND = BUILDER.defineInRange("baseBlocksPerStrengthBand", 8, 1, 65535);
        STEEL_CELL_SIZE = BUILDER.defineInRange("steelCellSize", 12, 1, 64);
        STEEL_READING_RADIUS = BUILDER.defineInRange("steelReadingRadius", 6, 0, 64);
        STEEL_TOOLTIP_LIMIT = BUILDER.defineInRange("steelTooltipLimit", 3, 1, 5);
        STEEL_STRENGTH_BANDS = BUILDER.defineInRange("steelStrengthBands", 5, 1, 10);
        STEEL_BLOCKS_PER_STRENGTH_BAND = BUILDER.defineInRange("steelBlocksPerStrengthBand", 4, 1, 65535);
        DESH_CELL_SIZE = BUILDER.defineInRange("deshCellSize", 1, 1, 64);
        DESH_READING_RADIUS = BUILDER.defineInRange("deshReadingRadius", 0, 0, 64);
        DESH_TOOLTIP_LIMIT = BUILDER.defineInRange("deshTooltipLimit", 5, 1, 5);
        BUILDER.pop();

        BUILDER.push("surveyMapStyle");
        ORE_OPACITY_PERCENT = BUILDER.defineInRange("oreOpacityPercent", 100, 10, 200);
        UNSURVEYED_COLOR = BUILDER.define("unsurveyedColor", "#777777");
        UNSURVEYED_OPACITY = BUILDER.defineInRange("unsurveyedOpacity", 110, 0, 255);
        UNKNOWN_ORE_COLOR = BUILDER.define("unknownOreColor", "#B06DD6");
        BUILDER.pop();

        BUILDER.push("surveyMapColors");
        ORE_COLORS = BUILDER.defineListAllowEmpty("oreColors", defaultOreColorEntries(), obj -> obj instanceof String);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private ProspectingConfig() {}

    public static List<String> defaultOreColorEntries() {
        return List.of(
            "Coal=#171618",
            "Copper=#BA633C",
            "Iron=#999999",
            "Gold=#C59334",
            "Redstone=#603736",
            "Lapis=#1E349E",
            "Diamond=#87E6E6",
            "Emerald=#22913F",
            "Quartz=#B1A59D",
            "NetheriteScrap=#604038",
            "Debris=#604038",
            "Aluminum=#9BA4AB",
            "Lead=#474753",
            "Nickel=#A28F87",
            "Silver=#D9E7F2",
            "Tin=#B0C4DE",
            "Uranium=#686F64",
            "Thorium=#7B452C",
            "Zinc=#8B8587",
            "Cobalt=#667391",
            "CertusQuartz=#A4C5DD",
            "ChargedCertusQuartz=#A9C9E0");
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        baseCellSize = BASE_CELL_SIZE.get();
        baseReadingRadius = BASE_READING_RADIUS.get();
        baseTooltipLimit = BASE_TOOLTIP_LIMIT.get();
        baseStrengthBands = BASE_STRENGTH_BANDS.get();
        baseBlocksPerStrengthBand = BASE_BLOCKS_PER_STRENGTH_BAND.get();
        steelCellSize = STEEL_CELL_SIZE.get();
        steelReadingRadius = STEEL_READING_RADIUS.get();
        steelTooltipLimit = STEEL_TOOLTIP_LIMIT.get();
        steelStrengthBands = STEEL_STRENGTH_BANDS.get();
        steelBlocksPerStrengthBand = STEEL_BLOCKS_PER_STRENGTH_BAND.get();
        deshCellSize = DESH_CELL_SIZE.get();
        deshReadingRadius = DESH_READING_RADIUS.get();
        deshTooltipLimit = DESH_TOOLTIP_LIMIT.get();
        oreOpacityPercent = ORE_OPACITY_PERCENT.get();
        unsurveyedColor = UNSURVEYED_COLOR.get();
        unsurveyedOpacity = UNSURVEYED_OPACITY.get();
        unknownOreColor = UNKNOWN_ORE_COLOR.get();
        oreColorEntries = ORE_COLORS.get();
        SurveyTier.configureFromConfig();
        SurveyMapStyleConfig.configureFromConfig();
    }
}
