package gcewing.prospecting.block;

import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import gcewing.prospecting.ModBlockEntities;
import gcewing.prospecting.blockentity.SeismicRecorderBlockEntity;
import gcewing.prospecting.survey.SurveyTier;

public class SeismicRecorderBlock extends HorizontalDirectionalBlock implements EntityBlock {

    private final SurveyTier surveyTier;

    public SeismicRecorderBlock(SurveyTier surveyTier, Properties properties) {
        super(properties);
        if (surveyTier == null) throw new IllegalArgumentException("surveyTier must not be null");
        this.surveyTier = surveyTier;
        registerDefaultState(getStateDefinition().any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    public SurveyTier getSurveyTier() { return surveyTier; }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(props -> new SeismicRecorderBlock(surveyTier, props));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SeismicRecorderBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        if (type != ModBlockEntities.SEISMIC_RECORDER.get()) return null;
        return (lvl, pos, st, be) -> ((SeismicRecorderBlockEntity) be).tickServer();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
        boolean movedByPiston) {
        if (!level.isClientSide()) {
            if (level.getBlockEntity(pos) instanceof SeismicRecorderBlockEntity te)
                te.inputSignal(level.hasNeighborSignal(pos));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hitResult) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof SeismicRecorderBlockEntity te)) return InteractionResult.PASS;
        UUID playerId = player.getUUID();
        if (te.getOwnerId() == null) te.setOwnerId(playerId);
        if (!canPlayerAccess(te.getOwnerId(), playerId)) {
            player.sendSystemMessage(Component.translatable("prospectingcraft.surveyor.not_owner"));
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(te, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    public static boolean canPlayerAccess(UUID ownerId, UUID playerId) {
        return ownerId == null || ownerId.equals(playerId);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide() && placer instanceof Player player) {
            if (level.getBlockEntity(pos) instanceof SeismicRecorderBlockEntity te) te.setOwnerId(player.getUUID());
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SeismicRecorderBlockEntity te) {
                te.cancelActiveScan();
                te.dropInventory(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
