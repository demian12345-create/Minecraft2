package gcewing.prospecting.client.xaero;

import java.util.List;

/** One ore-bearing surveyed column handed to Xaero's element render pipeline. */
public record SurveyElement(String dimension, double x, double z, int color, String dominantOre, List<String> oreNames) {}
