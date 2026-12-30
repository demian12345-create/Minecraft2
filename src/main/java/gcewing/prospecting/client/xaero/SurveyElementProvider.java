package gcewing.prospecting.client.xaero;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import xaero.map.element.MapElementRenderProvider;
import xaero.map.element.render.ElementRenderLocation;

import gcewing.prospecting.client.map.SurveyChunkClientHandler;
import gcewing.prospecting.client.map.SurveyMapStyle;
import gcewing.prospecting.survey.SurveyChunkSnapshot;
import gcewing.prospecting.survey.SurveyColumnSnapshot;

/**
 * Feeds aggregated ore-bearing survey tiles (from the client snapshot cache) to Xaero.
 * Columns are aggregated into TILE_SIZE-block tiles; the element list is rebuilt at
 * most every MIN_REBUILD_MS and only when the snapshot cache changed.
 */
public final class SurveyElementProvider extends MapElementRenderProvider<SurveyElement, SurveyElementContext> {

    static final int TILE_SIZE = 4;
    private static final long MIN_REBUILD_MS = 250L;

    private List<SurveyElement> elements = List.of();
    private int index;
    private String builtDimension;
    private long builtVersion = -1L;
    private long lastBuildMillis;

    private void load(SurveyElementContext context) {
        index = 0;
        if (context.dimension == null) {
            // No dimension known for this pass yet: keep the cached list untouched
            // (the reader hides everything while dimension is unknown).
            return;
        }
        String dimension = context.dimension.location().toString();
        long version = SurveyChunkClientHandler.getCacheVersion();
        if (dimension.equals(builtDimension) && version != builtVersion
                && System.currentTimeMillis() - lastBuildMillis < MIN_REBUILD_MS) {
            // Cache changed very recently; keep serving the previous list this pass.
            return;
        }
        if (!dimension.equals(builtDimension) || version != builtVersion) {
            elements = build(dimension);
            builtDimension = dimension;
            builtVersion = version;
            lastBuildMillis = System.currentTimeMillis();
        }
    }

    private static List<SurveyElement> build(String dimension) {
        Map<Long, TileAccumulator> tiles = new LinkedHashMap<Long, TileAccumulator>();
        for (SurveyChunkSnapshot snapshot : SurveyChunkClientHandler.getSnapshots(dimension)) {
            int baseX = snapshot.getChunkX() << 4;
            int baseZ = snapshot.getChunkZ() << 4;
            for (int localZ = 0; localZ < SurveyChunkSnapshot.CHUNK_WIDTH; localZ++) {
                for (int localX = 0; localX < SurveyChunkSnapshot.CHUNK_WIDTH; localX++) {
                    SurveyColumnSnapshot column = snapshot.getColumn(localX, localZ);
                    if (column.getState() != SurveyColumnSnapshot.State.ORE_BEARING) continue;
                    int blockX = baseX + localX;
                    int blockZ = baseZ + localZ;
                    long key = ((long) (blockX >> 2) << 32) | (blockZ >> 2 & 0xFFFFFFFFL);
                    tiles.computeIfAbsent(key, k -> new TileAccumulator(blockX >> 2, blockZ >> 2))
                        .add(column);
                }
            }
        }
        List<SurveyElement> result = new ArrayList<SurveyElement>(tiles.size());
        for (TileAccumulator tile : tiles.values()) {
            result.add(tile.toElement(dimension));
        }
        return result;
    }

    private static final class TileAccumulator {
        private final int tileX;
        private final int tileZ;
        private final Map<String, Integer> dominantCounts = new LinkedHashMap<String, Integer>();
        private final Map<String, Integer> nameCounts = new LinkedHashMap<String, Integer>();
        private int bestAlpha;

        private TileAccumulator(int tileX, int tileZ) {
            this.tileX = tileX;
            this.tileZ = tileZ;
        }

        private void add(SurveyColumnSnapshot column) {
            dominantCounts.merge(column.getDominantOreName(), 1, Integer::sum);
            for (String name : column.getTopOreNames()) nameCounts.merge(name, 1, Integer::sum);
            bestAlpha = Math.max(bestAlpha, column.getOreAlpha());
        }

        private SurveyElement toElement(String dimension) {
            String dominant = null;
            int bestCount = -1;
            for (Map.Entry<String, Integer> entry : dominantCounts.entrySet()) {
                if (entry.getValue() > bestCount) {
                    bestCount = entry.getValue();
                    dominant = entry.getKey();
                }
            }
            List<String> names = new ArrayList<String>(nameCounts.keySet());
            int alpha = SurveyMapStyle.getRenderedOreAlpha(bestAlpha);
            int rgb = SurveyMapStyle.getOreColor(dominant) & 0xFFFFFF;
            int color = ((alpha & 0xFF) << 24) | rgb;
            return new SurveyElement(
                dimension, tileX * TILE_SIZE, tileZ * TILE_SIZE, TILE_SIZE, color, dominant, names);
        }
    }

    @Override
    public void begin(int location, SurveyElementContext context) {
        // Always load (cheap when the cache is unchanged); never clear the cached
        // list here or in end(), otherwise later passes in the same frame would
        // see an empty layer even though the cache version did not change.
        load(context);
    }

    @Override
    public boolean hasNext(int location, SurveyElementContext context) {
        return SurveyOverlayState.isEnabled() && index < elements.size();
    }

    @Override
    public SurveyElement getNext(int location, SurveyElementContext context) {
        return elements.get(index++);
    }

    @Override
    public void end(int location, SurveyElementContext context) {
        // Keep the built list cached for the next pass; only rewind the cursor.
        index = 0;
    }

    @Override
    public void begin(ElementRenderLocation location, SurveyElementContext context) {
        begin(location.getIndex(), context);
    }

    @Override
    public boolean hasNext(ElementRenderLocation location, SurveyElementContext context) {
        return hasNext(location.getIndex(), context);
    }

    @Override
    public SurveyElement getNext(ElementRenderLocation location, SurveyElementContext context) {
        return getNext(location.getIndex(), context);
    }

    @Override
    public void end(ElementRenderLocation location, SurveyElementContext context) {
        end(location.getIndex(), context);
    }
}
