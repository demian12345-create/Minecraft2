package gcewing.prospecting.client.map;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import gcewing.prospecting.network.ProspectingNetwork.InvalidateSurveyChunksPayload;
import gcewing.prospecting.network.ProspectingNetwork.RequestSelectionPayload;
import gcewing.prospecting.network.ProspectingNetwork.RequestSurveyChunkPayload;
import gcewing.prospecting.network.ProspectingNetwork.ResetSurveyChunksPayload;
import gcewing.prospecting.network.ProspectingNetwork.SelectionStatePayload;
import gcewing.prospecting.network.ProspectingNetwork.SurveyChunkPayload;
import gcewing.prospecting.survey.SurveyChunkSnapshot;
import gcewing.prospecting.survey.SurveyChunkSnapshotCodec;
import gcewing.prospecting.survey.SurveyOreSelectionCodec;
import gcewing.prospecting.survey.SurveyOreSelectionState;
import gcewing.prospecting.survey.network.SurveyChunkSnapshotCache;

/** Client-side survey snapshot cache and payload handlers (common-safe; only ever runs on the client). */
public final class SurveyChunkClientHandler {

    private static final Logger LOG = LogUtils.getLogger();
    private static final SurveyChunkSnapshotCache CACHE = new SurveyChunkSnapshotCache();
    private static volatile SurveyOreSelectionState selectionState;

    private SurveyChunkClientHandler() {}

    public static void handleChunk(SurveyChunkPayload payload, IPayloadContext context) {
        try {
            SurveyChunkSnapshot snapshot = SurveyChunkSnapshotCodec.read(
                new DataInputStream(new ByteArrayInputStream(payload.data())));
            CACHE.accept(snapshot);
        } catch (IOException | RuntimeException exception) {
            LOG.warn("Rejected malformed survey chunk snapshot", exception);
        }
    }

    public static void handleInvalidate(InvalidateSurveyChunksPayload payload, IPayloadContext context) {
        CACHE.invalidate(
            payload.dimension(), payload.minChunkX(), payload.minChunkZ(), payload.maxChunkX(), payload.maxChunkZ());
    }

    public static void handleReset(ResetSurveyChunksPayload payload, IPayloadContext context) {
        CACHE.clear();
    }

    public static void handleSelectionState(SelectionStatePayload payload, IPayloadContext context) {
        try {
            selectionState = SurveyOreSelectionCodec.readState(
                new DataInputStream(new ByteArrayInputStream(payload.data())));
        } catch (IOException | RuntimeException exception) {
            LOG.warn("Rejected malformed survey ore selection state", exception);
        }
    }

    public static SurveyChunkSnapshot getSnapshot(String dimension, int chunkX, int chunkZ) {
        return CACHE.get(dimension, chunkX, chunkZ);
    }

    public static SurveyOreSelectionState getSelectionState() { return selectionState; }

    public static List<SurveyChunkSnapshot> getSnapshots(String dimension) {
        return CACHE.snapshotsForDimension(dimension);
    }

    public static long getCacheVersion() {
        return CACHE.getVersion();
    }

    public static void requestChunkIfNeeded(Level level, int chunkX, int chunkZ) {
        String dimension = level.dimension().location().toString();
        if (CACHE.markPending(dimension, chunkX, chunkZ, level.getGameTime()))
            PacketDistributor.sendToServer(new RequestSurveyChunkPayload(dimension, chunkX, chunkZ));
    }

    public static void requestSelectionState() {
        PacketDistributor.sendToServer(new RequestSelectionPayload());
    }

    public static void expirePending(Level level) {
        CACHE.expirePending(level.getGameTime(), 200);
    }

    public static void clearCache() { CACHE.clear(); }

    public static void reset() {
        CACHE.clear();
        selectionState = null;
    }
}
