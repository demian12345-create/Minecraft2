package gcewing.prospecting.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import gcewing.prospecting.ModItems;

public class ProspectingPickItem extends Item {

    public ProspectingPickItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null) return InteractionResult.PASS;
        if (!level.getBlockState(pos).is(Blocks.STONE) && !level.getBlockState(pos).is(Blocks.GRAVEL))
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            ItemStack sample = new ItemStack(ModItems.GEOLOGICAL_SAMPLE.get());
            GeologicalSampleItem.setSamplePosition(sample, pos);
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sample);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
