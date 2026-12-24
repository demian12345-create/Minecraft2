package gcewing.prospecting.item;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import gcewing.prospecting.blockentity.GSAKitBlockEntity;

public class EyeglassItem extends Item {

    public EyeglassItem() { super(new Item.Properties()); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null || !level.getBlockState(pos).is(Blocks.STONE) && !level.getBlockState(pos).is(Blocks.GRAVEL))
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            List<GSAKitBlockEntity.Bucket> results = GSAKitBlockEntity.scanRegion(level, pos);
            player.sendSystemMessage(Component.literal(reportResult(pos, results)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    protected String reportResult(BlockPos pos, List<GSAKitBlockEntity.Bucket> results) {
        String report = "Nothing obvious";
        if (!results.isEmpty()) {
            GSAKitBlockEntity.Bucket b = results.get(0);
            double pc = 100 * b.weight;
            if (pc >= 0.1) {
                if (pc >= 3.0) report = "Strong signs";
                else if (pc >= 0.5) report = "Signs";
                else report = "Faint signs";
                report = report + " of " + b.name;
            }
        }
        return String.format("%s at X=%s, Y=%s, Z=%s", report, pos.getX(), pos.getY(), pos.getZ());
    }
}
