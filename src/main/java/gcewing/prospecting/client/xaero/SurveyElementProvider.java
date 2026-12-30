package gcewing.prospecting.client.xaero;

import java.util.ArrayList;
import java.util.List;

import xaero.map.element.MapElementRenderProvider;
import xaero.map.element.render.ElementRenderLocation;

import gcewing.prospecting.client.map.SurveyChunkClientHandler;
import gcewing.prospecting.client.map.SurveyMapStyle;
import gcewing.prospecting.survey.SurveyChunkSnapshot;
import gcewing.prospecting.survey.SurveyColumnSnapshot;

/** Feeds ore-bearing surveyed columns (from the client snapshot cache) to Xaero. */
public final class SurveyElementProvider extends MapElementRenderProvider<SurveyElement, SurveyElementContext> {

    private List<SurveyElement> elements = List.of();
    private int index;
    private String builtDimension;
    private long builtVersion = -1L;

    private void load(SurveyElementContext context) {
        index = 0;
        if (context.dimension == null) {
            // No dimension known for this pass yet: keep the cached list untouched
            // (the reader hides everything while dimension is unknown).
            return;
        }
        String dimension = context.dimension.location().toString();
        long version = SurveyChunkClientHandler.getCacheVersion();
        if (!dimension.equals(builtDimension) || version != builtVersion) {
            elements = build(dimension);
            builtDimension = dimension;
            builtVersion = version;
        }
    }

    private static List<SurveyElement> build(String dimension) {
        List<SurveyElement> result = new ArrayList<SurveyElement>();
        for (SurveyChunkSnapshot snapshot : SurveyChunkClientHandler.getSnapshots(dimension)) {
            int baseX = snapshot.getChunkX() << 4;
            int baseZ = snapshot.getChunkZ() << 4;
            for (int localZ = 0; localZ < SurveyChunkSnapshot.CHUNK_WIDTH; localZ++) {
                for (int localX = 0; localX < SurveyChunkSnapshot.CHUNK_WIDTH; localX++) {
                    SurveyColumnSnapshot column = snapshot.getColumn(localX, localZ);
                    if (column.getState() != SurveyColumnSnapshot.State.ORE_BEARING) continue;
                    int alpha = SurveyMapStyle.getRenderedOreAlpha(column.getOreAlpha());
                    int rgb = SurveyMapStyle.getOreColor(column.getDominantOreName()) & 0xFFFFFF;
                    int color = ((alpha & 0xFF) << 24) | rgb;
                    result.add(new SurveyElement(
                        dimension, baseX + localX, baseZ + localZ, color,
                        column.getDominantOreName(), column.getTopOreNames()));
                }
            }
        }
        return result;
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
