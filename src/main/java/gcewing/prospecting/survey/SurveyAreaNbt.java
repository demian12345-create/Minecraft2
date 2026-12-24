package gcewing.prospecting.survey;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * Versioned NBT codec for {@link SurveyArea}. Format 5 (NeoForge port) stores the dimension as a string;
 * legacy formats 2-4 with integer dimension IDs remain readable.
 */
public final class SurveyAreaNbt {

    private static final int FORMAT_VERSION = 5;
    private static final int LEGACY_COLLAPSED_THORIUM_VERSION = 4;
    private static final int LEGACY_TIER_FORMAT_VERSION = 3;
    private static final int LEGACY_EXACT_FORMAT_VERSION = 2;

    private SurveyAreaNbt() {}

    public static CompoundTag write(SurveyArea area) {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("formatVersion", FORMAT_VERSION);
        nbt.putString("surveyId", area.getSurveyId().toString());
        nbt.putInt("tier", area.getTier().getStorageId());
        nbt.putString("dimension", area.getDimension());
        nbt.putInt("minX", area.getMinX());
        nbt.putInt("minZ", area.getMinZ());
        nbt.putInt("width", area.getWidth());
        nbt.putInt("height", area.getHeight());
        nbt.putByteArray("surveyed", area.copySurveyedColumns().toByteArray());

        ListTag columns = new ListTag();
        List<Integer> columnIndexes = new ArrayList<Integer>(area.getOreColumns().keySet());
        Collections.sort(columnIndexes);
        for (int columnIndex : columnIndexes) {
            CompoundTag columnNbt = new CompoundTag();
            columnNbt.putInt("index", columnIndex);
            columnNbt.put("ores", writeOres(area.getOreColumns().get(columnIndex)));
            columns.add(columnNbt);
        }
        nbt.put("columns", columns);
        return nbt;
    }

    public static SurveyArea read(CompoundTag nbt) {
        int formatVersion = nbt.getInt("formatVersion");
        if (formatVersion != FORMAT_VERSION && formatVersion != LEGACY_COLLAPSED_THORIUM_VERSION
            && formatVersion != LEGACY_TIER_FORMAT_VERSION && formatVersion != LEGACY_EXACT_FORMAT_VERSION)
            throw new IllegalArgumentException("Unsupported survey data version: " + formatVersion);

        SurveyTier tier = formatVersion == LEGACY_EXACT_FORMAT_VERSION ? SurveyTier.DESH
            : SurveyTier.fromStorageId(nbt.getInt("tier"));

        SurveyArea area = new SurveyArea(
            UUID.fromString(nbt.getString("surveyId")),
            tier,
            readDimension(nbt),
            nbt.getInt("minX"),
            nbt.getInt("minZ"),
            nbt.getInt("width"),
            nbt.getInt("height"));
        int columnCount = area.getWidth() * area.getHeight();

        BitSet surveyedColumns = BitSet.valueOf(nbt.getByteArray("surveyed"));
        for (int index = surveyedColumns.nextSetBit(0); index >= 0; index = surveyedColumns.nextSetBit(index + 1)) {
            checkColumnIndex(index, columnCount);
            area.markSurveyed(getX(area, index), getZ(area, index));
        }

        ListTag columns = nbt.getList("columns", Tag.TAG_COMPOUND);
        for (int i = 0; i < columns.size(); i++) {
            CompoundTag columnNbt = (CompoundTag) columns.get(i);
            int columnIndex = columnNbt.getInt("index");
            checkColumnIndex(columnIndex, columnCount);
            readOres(area, columnIndex, columnNbt.getList("ores", Tag.TAG_COMPOUND), formatVersion < 4);
        }
        return area;
    }

    private static String readDimension(CompoundTag nbt) {
        String dimension = nbt.getString("dimension");
        if (dimension != null && !dimension.isEmpty()) return dimension;
        if (nbt.contains("dimensionId")) {
            int id = nbt.getInt("dimensionId");
            if (id == -1) return "minecraft:the_nether";
            if (id == 1) return "minecraft:the_end";
        }
        return "minecraft:overworld";
    }

    private static ListTag writeOres(SurveyColumn column) {
        ListTag ores = new ListTag();
        List<String> oreNames = new ArrayList<String>(column.getOreCounts().keySet());
        Collections.sort(oreNames);
        for (String oreName : oreNames) {
            CompoundTag oreNbt = new CompoundTag();
            oreNbt.putString("name", oreName);
            oreNbt.putInt("count", column.getOreCount(oreName));
            ores.add(oreNbt);
        }
        return ores;
    }

    private static void readOres(SurveyArea area, int columnIndex, ListTag ores, boolean migrateLegacyAliases) {
        int x = getX(area, columnIndex);
        int z = getZ(area, columnIndex);
        Map<String, Integer> migratedCounts = new HashMap<String, Integer>();
        for (int i = 0; i < ores.size(); i++) {
            CompoundTag oreNbt = (CompoundTag) ores.get(i);
            String oreName = oreNbt.getString("name");
            int oreCount = oreNbt.getInt("count");
            if (migrateLegacyAliases && OreNameNormalizer.isLegacyHbmThoriumStorageName(oreName)) {
                Integer oldCount = migratedCounts.get("Thorium");
                migratedCounts.put("Thorium", oldCount == null ? oreCount : Math.max(oldCount, oreCount));
            } else area.recordOre(x, z, oreName, oreCount);
        }
        for (Map.Entry<String, Integer> entry : migratedCounts.entrySet())
            area.recordOre(x, z, entry.getKey(), entry.getValue());
    }

    private static int getX(SurveyArea area, int columnIndex) {
        return area.getMinX() + columnIndex % area.getWidth();
    }

    private static int getZ(SurveyArea area, int columnIndex) {
        return area.getMinZ() + columnIndex / area.getWidth();
    }

    private static void checkColumnIndex(int columnIndex, int columnCount) {
        if (columnIndex < 0 || columnIndex >= columnCount)
            throw new IllegalArgumentException("Survey column index is outside the survey area: " + columnIndex);
    }
}
