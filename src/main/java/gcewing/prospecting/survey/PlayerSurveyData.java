package gcewing.prospecting.survey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Server-only persistent survey database for one player UUID, stored in the overworld's data storage
 * (one database shared across dimensions; each {@link SurveyArea} records its dimension key).
 * Never exposed directly to clients; the network layer derives tier-limited snapshots from it.
 */
public class PlayerSurveyData extends SavedData {

    private static final Logger LOG = LogUtils.getLogger();
    private static final String DATA_NAME_PREFIX = "prospectingcraft_surveys_";
    private static final int FORMAT_VERSION = 2;

    public static final SavedData.Factory<PlayerSurveyData> FACTORY =
        new SavedData.Factory<>(PlayerSurveyData::new, PlayerSurveyData::load);

    private UUID ownerId;
    private final List<SurveyArea> surveyAreas = new ArrayList<SurveyArea>();
    private SurveyAreaIndex surveyAreaIndex = new SurveyAreaIndex();
    private SurveyOreSelection oreSelection = SurveyOreSelection.showAll();

    public PlayerSurveyData() {}

    public static PlayerSurveyData load(CompoundTag tag, HolderLookup.Provider provider) {
        PlayerSurveyData data = new PlayerSurveyData();
        data.readFromNBT(tag);
        return data;
    }

    public static PlayerSurveyData get(Level level, UUID ownerId) {
        if (level.isClientSide()) throw new IllegalArgumentException("Player survey data is server-only");
        MinecraftServer server = level.getServer();
        if (server == null) throw new IllegalArgumentException("Player survey data requires a server");
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) throw new IllegalArgumentException("Overworld is not available");
        PlayerSurveyData data = overworld.getDataStorage().computeIfAbsent(FACTORY, getDataName(ownerId));
        if (data.ownerId == null) data.ownerId = ownerId;
        return data;
    }

    public static String getDataName(UUID ownerId) {
        if (ownerId == null) throw new IllegalArgumentException("Survey owner must not be null");
        return DATA_NAME_PREFIX + ownerId.toString();
    }

    public UUID getOwnerId() { return ownerId; }

    public void markDirty() { setDirty(true); }

    public int getSurveyAreaCount() { return surveyAreas.size(); }

    public SurveyOreSelection getOreSelection() { return oreSelection; }

    public void setOreSelection(SurveyOreSelection oreSelection) {
        if (oreSelection == null) throw new IllegalArgumentException("Survey ore selection must not be null");
        this.oreSelection = oreSelection;
        markDirty();
    }

    public Set<String> getDiscoveredOreNames() {
        Set<String> oreNames = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        for (SurveyArea surveyArea : surveyAreas)
            for (SurveyColumn column : surveyArea.getOreColumns().values()) oreNames.addAll(column.getOreCounts().keySet());
        return Collections.unmodifiableSet(oreNames);
    }

    public SurveyOreSelection canonicalizeOreSelection(SurveyOreSelection requestedSelection) {
        return canonicalizeOreSelection(requestedSelection, getDiscoveredOreNames());
    }

    public SurveyOreSelection canonicalizeOreSelection(SurveyOreSelection requestedSelection,
        Iterable<String> selectableOreNames) {
        if (requestedSelection == null) throw new IllegalArgumentException("Survey ore selection must not be null");
        if (selectableOreNames == null) throw new IllegalArgumentException("Selectable ore names must not be null");
        if (requestedSelection.getMode() == SurveyOreSelection.Mode.SHOW_ALL) return SurveyOreSelection.showAll();

        List<String> resolvedNames = new ArrayList<String>();
        for (String requestedName : requestedSelection.getSelectedOreNames()) {
            String resolvedName = findIgnoringCase(selectableOreNames, requestedName);
            if (resolvedName == null)
                throw new IllegalArgumentException("Ore is not a selectable registered block ore: " + requestedName);
            resolvedNames.add(resolvedName);
        }
        return SurveyOreSelection.custom(resolvedNames);
    }

    public void addSurveyArea(SurveyArea surveyArea) {
        surveyAreaIndex.add(surveyArea);
        surveyAreas.add(surveyArea);
        markDirty();
    }

    public SurveyArea getSurveyArea(UUID surveyId) { return surveyAreaIndex.get(surveyId); }

    public SurveyArea removeSurveyArea(UUID surveyId) {
        SurveyArea removedArea = surveyAreaIndex.remove(surveyId);
        if (removedArea == null) return null;
        surveyAreas.remove(removedArea);
        markDirty();
        return removedArea;
    }

    public boolean isSurveyed(String dimension, int x, int z) { return getColumn(dimension, x, z) != null; }

    public SurveyColumn getColumn(String dimension, int x, int z) {
        SurveyArea area = getSurveyAreaAt(dimension, x, z);
        return area == null ? null : area.getColumn(x, z);
    }

    public SurveyArea getSurveyAreaAt(String dimension, int x, int z) {
        return surveyAreaIndex.getAt(dimension, x, z);
    }

    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        nbt.putInt("formatVersion", FORMAT_VERSION);
        nbt.putString("ownerId", ownerId == null ? "" : ownerId.toString());
        writeOreSelection(nbt, oreSelection);
        ListTag areas = new ListTag();
        for (SurveyArea surveyArea : surveyAreas) areas.add(SurveyAreaNbt.write(surveyArea));
        nbt.put("areas", areas);
        return nbt;
    }

    public void readFromNBT(CompoundTag nbt) {
        int formatVersion = nbt.getInt("formatVersion");
        if (formatVersion != FORMAT_VERSION)
            throw new IllegalArgumentException("Unsupported player survey data version: " + formatVersion);

        UUID savedOwnerId = null;
        try { savedOwnerId = UUID.fromString(nbt.getString("ownerId")); } catch (RuntimeException ignored) {}
        if (savedOwnerId != null) ownerId = savedOwnerId;

        SurveyOreSelection loadedSelection = readOreSelection(nbt);
        List<SurveyArea> loadedAreas = new ArrayList<SurveyArea>();
        SurveyAreaIndex loadedIndex = new SurveyAreaIndex();
        ListTag areas = nbt.getList("areas", Tag.TAG_COMPOUND);
        for (int i = 0; i < areas.size(); i++) try {
            SurveyArea area = SurveyAreaNbt.read((CompoundTag) areas.get(i));
            loadedIndex.add(area);
            loadedAreas.add(area);
        } catch (RuntimeException exception) {
            LOG.warn("Skipped malformed survey area at index {} for owner {}", i, ownerId, exception);
        }

        oreSelection = loadedSelection;
        surveyAreas.clear();
        surveyAreas.addAll(loadedAreas);
        surveyAreaIndex = loadedIndex;
    }

    private static SurveyOreSelection readOreSelection(CompoundTag nbt) {
        if (!nbt.getBoolean("customOreSelection")) return SurveyOreSelection.showAll();
        ListTag selectedOres = nbt.getList("selectedOres", Tag.TAG_STRING);
        List<String> selectedOreNames = new ArrayList<String>(selectedOres.size());
        for (int i = 0; i < selectedOres.size(); i++) selectedOreNames.add(((net.minecraft.nbt.StringTag) selectedOres.get(i)).getAsString());
        return SurveyOreSelection.custom(selectedOreNames);
    }

    private static void writeOreSelection(CompoundTag nbt, SurveyOreSelection selection) {
        boolean customSelection = selection.getMode() == SurveyOreSelection.Mode.CUSTOM;
        nbt.putBoolean("customOreSelection", customSelection);
        if (!customSelection) return;
        ListTag selectedOres = new ListTag();
        for (String oreName : selection.getSelectedOreNames()) selectedOres.add(StringTag.valueOf(oreName));
        nbt.put("selectedOres", selectedOres);
    }

    private static String findIgnoringCase(Iterable<String> names, String requestedName) {
        for (String name : names) if (name.equalsIgnoreCase(requestedName)) return name;
        return null;
    }
}
