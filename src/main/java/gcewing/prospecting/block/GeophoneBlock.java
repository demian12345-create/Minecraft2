package gcewing.prospecting.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

public class GeophoneBlock extends Block {

    private static final VoxelShape SHAPE = Shapes.or(
        Shapes.box(0.25, 0.0, 0.25, 0.75, 0.5, 0.75),
        Shapes.box(0.375, 0.5, 0.375, 0.625, 1.0, 0.625));

    public GeophoneBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
