package gcewing.prospecting.survey.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import gcewing.prospecting.menu.SeismicRecorderMenu;
import gcewing.prospecting.network.ProspectingNetwork.ActivateSurveyorPayload;
import gcewing.prospecting.network.ProspectingNetwork.InvalidateSurveyChunksPayload;
import gcewing.prospecting.network.ProspectingNetwork.RequestSelectionPayload;
import gcewing.prospecting.network.ProspectingNetwork.RequestSurveyChunkPayload;
import gcewing.prospecting.network.ProspectingNetwork.ResetSurveyChunksPayload;
import gcewing.prospecting.network.ProspectingNetwork.SelectionStatePayload;
import gcewing.prospecting.network.ProspectingNetwork.SurveyChunkPayload;
import gcewing.prospecting.network.ProspectingNetwork.UpdateSelectionPayload;
import gcewing.prospecting.survey.PlayerSurveyData;
import gcewing.prospecting.survey.SurveyArea;
import gcewing.prospecting.survey.SurveyChunkSnapshot;
import gcewing.prospecting.survey.SurveyChunkSnapshotCodec;
import gcewing.prospecting.survey.SurveyOreCatalog;
import gcewing.prospecting.survey.SurveyOreSelection;
import gcewing.prospecting.survey.SurveyOreSelectionCodec;
import gcewing.prospecting.survey.SurveyOreSelectionState;

/**
 * Validates and queues client requests, then serves owner-filtered snapshots on the server tick.
 * Network callbacks enqueue bounded work rather than touching world saved data off the server thread.
 * Handlers run on the main thread (default PayloadRegistrar behaviour), but the bounded tick queues are kept
 * from the original design to pace snapshot generation.
 */
public final class SurveyChunkServerHandler {

    public static final SurveyChunkServerHandler INSTANCE = new SurveyChunkServerHandler();

    private static final Logger LOG = LogUtils.getLogger();
    private static final int MAX_PENDING_REQUESTS = 4096;
    private static final int MAX_PENDING_REQUESTS_PER_PLAYER = 64;
    private static final int MAX_REQUESTS_PER_TICK = 16;
    private static final int MAX_PENDING_SELECTION_REQUESTS = 128;
    private static final int MAX_SELECTION_REQUESTS_PER_TICK = 16;

    private final FairSurveyChunkRequestQueue<Request> requests =
        new FairSurveyChunkRequestQueue<Request>(MAX_PENDING_REQUESTS, MAX_PENDING_REQUESTS_PER_PLAYER);
    private final ConcurrentLinkedQueue<SelectionRequest> selectionRequests = new ConcurrentLinkedQueue<SelectionRequest>();
    private final AtomicInteger pendingSelectionRequestCount = new AtomicInteger();

    private SurveyChunkServerHandler() {}

    // ---- Payload entry points (main thread) ----

    public static void handleActivate(ActivateSurveyorPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof SeismicRecorderMenu menu
            && menu.getPos().equals(payload.pos())) {
            menu.activateForPlayer(player);
        }
    }

    public static void handleChunkRequest(RequestSurveyChunkPayload payload, IPayloadContext context) {
        INSTANCE.onChunkRequested(context.player(), payload.dimension(), payload.chunkX(), payload.chunkZ());
    }

    public static void handleSelectionRequest(RequestSelectionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player)
            INSTANCE.queueSelectionRequest(new SelectionRequest(player, null));
    }

    public static void handleSelectionUpdate(UpdateSelectionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        try {
            SurveyOreSelection requested =
                SurveyOreSelectionCodec.readSelection(new DataInputStream(new ByteArrayInputStream(payload.data())));
            INSTANCE.queueSelectionRequest(new SelectionRequest(player, requested));
        } catch (IOException | RuntimeException exception) {
            LOG.warn("Rejected malformed survey ore selection from {}", player.getGameProfile().getName(), exception);
        }
    }

    // ---- Tick processing ----

    private void onChunkRequested(net.minecraft.world.entity.player.Player requestingPlayer, String dimension,
        int chunkX, int chunkZ) {
        if (!(requestingPlayer instanceof ServerPlayer player)) return;
        if (!player.level().dimension().location().toString().equals(dimension)) return;
        if (!SurveyChunkNetworkProtocol.isValidChunkCoordinate(chunkX)
            || !SurveyChunkNetworkProtocol.isValidChunkCoordinate(chunkZ)) return;
        requests.offer(player.getUUID(), dimension, chunkX, chunkZ, new Request(player, dimension, chunkX, chunkZ));
    }

    public void processRequests() {
        processSelectionRequests();
        for (int i = 0; i < MAX_REQUESTS_PER_TICK; i++) {
            Request request = requests.poll();
            if (request == null) return;
            sendSnapshot(request);
        }
    }

    private void queueSelectionRequest(SelectionRequest request) {
        int pending = pendingSelectionRequestCount.incrementAndGet();
        if (pending > MAX_PENDING_SELECTION_REQUESTS) {
            pendingSelectionRequestCount.decrementAndGet();
            return;
        }
        selectionRequests.add(request);
    }

    private void processSelectionRequests() {
        for (int i = 0; i < MAX_SELECTION_REQUESTS_PER_TICK; i++) {
            SelectionRequest request = selectionRequests.poll();
            if (request == null) return;
            pendingSelectionRequestCount.decrementAndGet();
            processSelectionRequest(request);
        }
    }

    private void processSelectionRequest(SelectionRequest request) {
        ServerPlayer player = request.player;
        if (!player.isAlive()) return;
        PlayerSurveyData playerData = PlayerSurveyData.get(player.level(), player.getUUID());
        if (request.selection != null) try {
            SurveyOreSelection validated =
                playerData.canonicalizeOreSelection(request.selection, SurveyOreCatalog.getSelectableOreNames(playerData));
            playerData.setOreSelection(validated);
            notifySelectionChanged(player);
        } catch (IllegalArgumentException exception) {
            LOG.warn("Rejected invalid survey ore selection from {}", player.getGameProfile().getName(), exception);
        }
        sendSelectionState(player);
    }

    public void notifySurveyChanged(net.minecraft.server.level.ServerLevel level, UUID ownerId, SurveyArea surveyArea) {
        if (level == null || ownerId == null || surveyArea == null) return;
        ServerPlayer owner = findConnectedPlayer(level, ownerId);
        if (owner == null) return;
        int minChunkX = surveyArea.getMinX() >> 4;
        int minChunkZ = surveyArea.getMinZ() >> 4;
        int maxChunkX = (surveyArea.getMinX() + surveyArea.getWidth() - 1) >> 4;
        int maxChunkZ = (surveyArea.getMinZ() + surveyArea.getHeight() - 1) >> 4;
        try {
            PacketDistributor.sendToPlayer(owner, new InvalidateSurveyChunksPayload(
                surveyArea.getDimension(), minChunkX, minChunkZ, maxChunkX, maxChunkZ));
        } catch (RuntimeException exception) {
            LOG.error("Could not invalidate changed survey chunks", exception);
        }
    }

    public void notifySelectionChanged(ServerPlayer player) {
        if (player == null) return;
        try {
            PacketDistributor.sendToPlayer(player, new ResetSurveyChunksPayload());
        } catch (RuntimeException exception) {
            LOG.error("Could not reset survey chunks after ore selection changed", exception);
        }
    }

    public void sendSelectionState(ServerPlayer player) {
        try {
            PlayerSurveyData playerData = PlayerSurveyData.get(player.level(), player.getUUID());
            SurveyOreSelectionState state = new SurveyOreSelectionState(
                playerData.getOreSelection(), SurveyOreCatalog.getSelectableOreNames(playerData));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            SurveyOreSelectionCodec.writeState(new DataOutputStream(bytes), state);
            PacketDistributor.sendToPlayer(player, new SelectionStatePayload(bytes.toByteArray()));
        } catch (IOException | RuntimeException exception) {
            LOG.error("Could not send survey ore selection state", exception);
        }
    }

    private void sendSnapshot(Request request) {
        ServerPlayer player = request.player;
        if (!player.isAlive() || !player.level().dimension().location().toString().equals(request.dimension)) return;
        try {
            PlayerSurveyData playerData = PlayerSurveyData.get(player.level(), player.getUUID());
            SurveyChunkSnapshot snapshot = SurveyChunkSnapshot.from(
                playerData, request.dimension, request.chunkX, request.chunkZ, playerData.getOreSelection());
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            SurveyChunkSnapshotCodec.write(new DataOutputStream(bytes), snapshot);
            PacketDistributor.sendToPlayer(player, new SurveyChunkPayload(bytes.toByteArray()));
        } catch (IOException | RuntimeException exception) {
            LOG.error("Could not send survey chunk snapshot", exception);
        }
    }

    private static ServerPlayer findConnectedPlayer(net.minecraft.server.level.ServerLevel level, UUID playerId) {
        if (level.getServer() == null) return null;
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers())
            if (playerId.equals(player.getUUID())) return player;
        return null;
    }

    private static final class Request {
        private final ServerPlayer player;
        private final String dimension;
        private final int chunkX;
        private final int chunkZ;

        private Request(ServerPlayer player, String dimension, int chunkX, int chunkZ) {
            this.player = player;
            this.dimension = dimension;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }
    }

    private static final class SelectionRequest {
        private final ServerPlayer player;
        private final SurveyOreSelection selection;

        private SelectionRequest(ServerPlayer player, SurveyOreSelection selection) {
            this.player = player;
            this.selection = selection;
        }
    }
}
