package gcewing.prospecting.client.xaero;

import java.util.List;

/**
 * One aggregated survey tile (TILE_SIZE x TILE_SIZE blocks) handed to Xaero's element
 * pipeline. Aggregation keeps element counts low enough that Xaero's per-element
 * passes stay cheap even for large surveyed areas.
 */
public record SurveyElement(
    String dimension, double x, double z, int sizeBlocks, int color, String dominantOre, List<String> oreNames) {}
