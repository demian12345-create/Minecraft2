package gcewing.prospecting.survey;

import gcewing.prospecting.ProspectingConfig;

/**
 * Stable persisted Surveyor tier and its server-authoritative display-accuracy settings.
 * Storage IDs are part of the saved-data format and must never be reordered or reused. The scanner always stores
 * exact columns; these values control the derived view produced by {@link SurveyViewResolver}.
 */
public enum SurveyTier {

    BASE(0, 24, 16, 1, 3, 8),
    STEEL(1, 12, 6, 3, 5, 4),
    DESH(2, 1, 0, 5, 0, 0);

    private final int storageId;
    private final int defaultCellSize;
    private final int defaultReadingRadius;
    private final int defaultTooltipLimit;
    private final int defaultStrengthBands;
    private final int defaultBlocksPerStrengthBand;
    private int cellSize;
    private int readingRadius;
    private int tooltipLimit;
    private int strengthBands;
    private int blocksPerStrengthBand;

    SurveyTier(int storageId, int cellSize, int readingRadius, int tooltipLimit, int strengthBands,
        int blocksPerStrengthBand) {
        this.storageId = storageId;
        defaultCellSize = cellSize;
        defaultReadingRadius = readingRadius;
        defaultTooltipLimit = tooltipLimit;
        defaultStrengthBands = strengthBands;
        defaultBlocksPerStrengthBand = blocksPerStrengthBand;
        resetDefaults();
    }

    public int getStorageId() { return storageId; }
    public int getCellSize() { return cellSize; }
    public int getReadingRadius() { return readingRadius; }
    public int getTooltipLimit() { return tooltipLimit; }
    /** Zero means the current continuous opacity calculation. */
    public int getStrengthBands() { return strengthBands; }
    public int getBlocksPerStrengthBand() { return blocksPerStrengthBand; }

    public static void configureFromConfig() {
        BASE.applyConfig(
            ProspectingConfig.baseCellSize, ProspectingConfig.baseReadingRadius, ProspectingConfig.baseTooltipLimit,
            ProspectingConfig.baseStrengthBands, ProspectingConfig.baseBlocksPerStrengthBand);
        STEEL.applyConfig(
            ProspectingConfig.steelCellSize, ProspectingConfig.steelReadingRadius, ProspectingConfig.steelTooltipLimit,
            ProspectingConfig.steelStrengthBands, ProspectingConfig.steelBlocksPerStrengthBand);
        DESH.applyConfig(
            ProspectingConfig.deshCellSize, ProspectingConfig.deshReadingRadius, ProspectingConfig.deshTooltipLimit, 0, 0);
    }

    public static void resetAllDefaults() {
        for (SurveyTier tier : values()) tier.resetDefaults();
    }

    public static SurveyTier fromStorageId(int storageId) {
        for (SurveyTier tier : values()) if (tier.storageId == storageId) return tier;
        throw new IllegalArgumentException("Unknown survey tier storage ID: " + storageId);
    }

    private void applyConfig(int newCellSize, int newReadingRadius, int newTooltipLimit, int newStrengthBands,
        int newBlocksPerStrengthBand) {
        cellSize = bounded(newCellSize, 1, 64);
        readingRadius = bounded(newReadingRadius, 0, 64);
        tooltipLimit = bounded(newTooltipLimit, 1, 5);
        if (defaultStrengthBands == 0) {
            strengthBands = 0;
            blocksPerStrengthBand = 0;
            return;
        }
        strengthBands = bounded(newStrengthBands, 1, 10);
        blocksPerStrengthBand = bounded(newBlocksPerStrengthBand, 1, 65535);
    }

    private void resetDefaults() {
        cellSize = defaultCellSize;
        readingRadius = defaultReadingRadius;
        tooltipLimit = defaultTooltipLimit;
        strengthBands = defaultStrengthBands;
        blocksPerStrengthBand = defaultBlocksPerStrengthBand;
    }

    private static int bounded(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(value, maximum));
    }
}
