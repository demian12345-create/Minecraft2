package gcewing.prospecting.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import gcewing.prospecting.ProspectingCraft;
import gcewing.prospecting.client.map.SurveyChunkClientHandler;
import gcewing.prospecting.survey.network.SurveyChunkServerHandler;

public final class ProspectingNetwork {

    private ProspectingNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(ProspectingCraft.MODID);
        registrar.playToServer(ActivateSurveyorPayload.TYPE, ActivateSurveyorPayload.STREAM_CODEC,
            SurveyChunkServerHandler::handleActivate);
        registrar.playToServer(RequestSurveyChunkPayload.TYPE, RequestSurveyChunkPayload.STREAM_CODEC,
            SurveyChunkServerHandler::handleChunkRequest);
        registrar.playToServer(RequestSelectionPayload.TYPE, RequestSelectionPayload.STREAM_CODEC,
            SurveyChunkServerHandler::handleSelectionRequest);
        registrar.playToServer(UpdateSelectionPayload.TYPE, UpdateSelectionPayload.STREAM_CODEC,
            SurveyChunkServerHandler::handleSelectionUpdate);
        registrar.playToClient(SurveyChunkPayload.TYPE, SurveyChunkPayload.STREAM_CODEC,
            SurveyChunkClientHandler::handleChunk);
        registrar.playToClient(InvalidateSurveyChunksPayload.TYPE, InvalidateSurveyChunksPayload.STREAM_CODEC,
            SurveyChunkClientHandler::handleInvalidate);
        registrar.playToClient(ResetSurveyChunksPayload.TYPE, ResetSurveyChunksPayload.STREAM_CODEC,
            SurveyChunkClientHandler::handleReset);
        registrar.playToClient(SelectionStatePayload.TYPE, SelectionStatePayload.STREAM_CODEC,
            SurveyChunkClientHandler::handleSelectionState);
    }

    private static StreamCodec<RegistryFriendlyByteBuf, byte[]> byteArrayCodec() {
        return StreamCodec.of(
            (buf, bytes) -> buf.writeByteArray(bytes == null ? new byte[0] : bytes),
            buf -> buf.readByteArray());
    }

    public record ActivateSurveyorPayload(BlockPos pos) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<ActivateSurveyorPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "activate_surveyor"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ActivateSurveyorPayload> STREAM_CODEC =
            StreamCodec.of(
                (buf, payload) -> buf.writeBlockPos(payload.pos()),
                buf -> new ActivateSurveyorPayload(buf.readBlockPos()));

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record RequestSurveyChunkPayload(String dimension, int chunkX, int chunkZ) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<RequestSurveyChunkPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "request_survey_chunk"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestSurveyChunkPayload> STREAM_CODEC =
            StreamCodec.of(
                (buf, payload) -> {
                    buf.writeUtf(payload.dimension());
                    buf.writeInt(payload.chunkX());
                    buf.writeInt(payload.chunkZ());
                },
                buf -> new RequestSurveyChunkPayload(buf.readUtf(), buf.readInt(), buf.readInt()));

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SurveyChunkPayload(byte[] data) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SurveyChunkPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "survey_chunk"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SurveyChunkPayload> STREAM_CODEC =
            StreamCodec.of(
                (buf, payload) -> buf.writeByteArray(payload.data() == null ? new byte[0] : payload.data()),
                buf -> new SurveyChunkPayload(buf.readByteArray()));

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record InvalidateSurveyChunksPayload(String dimension, int minChunkX, int minChunkZ, int maxChunkX,
        int maxChunkZ) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<InvalidateSurveyChunksPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "invalidate_survey_chunks"));
        public static final StreamCodec<RegistryFriendlyByteBuf, InvalidateSurveyChunksPayload> STREAM_CODEC =
            StreamCodec.of(
                (buf, payload) -> {
                    buf.writeUtf(payload.dimension());
                    buf.writeInt(payload.minChunkX());
                    buf.writeInt(payload.minChunkZ());
                    buf.writeInt(payload.maxChunkX());
                    buf.writeInt(payload.maxChunkZ());
                },
                buf -> new InvalidateSurveyChunksPayload(
                    buf.readUtf(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()));

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ResetSurveyChunksPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<ResetSurveyChunksPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "reset_survey_chunks"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ResetSurveyChunksPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {}, buf -> new ResetSurveyChunksPayload());

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record RequestSelectionPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<RequestSelectionPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "request_survey_ore_selection"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestSelectionPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {}, buf -> new RequestSelectionPayload());

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record UpdateSelectionPayload(byte[] data) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<UpdateSelectionPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "update_survey_ore_selection"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UpdateSelectionPayload> STREAM_CODEC =
            StreamCodec.of(
                (buf, payload) -> buf.writeByteArray(payload.data() == null ? new byte[0] : payload.data()),
                buf -> new UpdateSelectionPayload(buf.readByteArray()));

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SelectionStatePayload(byte[] data) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SelectionStatePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ProspectingCraft.MODID, "survey_ore_selection"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectionStatePayload> STREAM_CODEC =
            StreamCodec.of(
                (buf, payload) -> buf.writeByteArray(payload.data() == null ? new byte[0] : payload.data()),
                buf -> new SelectionStatePayload(buf.readByteArray()));

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
