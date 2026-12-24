package gcewing.prospecting.item;

import java.util.Locale;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import gcewing.prospecting.survey.OreBlockResolver;

/** Base class for hand-held weighted detector items (Magnetometer / Naquadah Detector). */
public class DetectorItem extends Item {

    protected static final int SCAN_RANGE_H = 16;
    protected static final int SCAN_RANGE_V = 64;

    private final Set<String> targetOreNames;

    protected DetectorItem(Properties properties, Set<String> targetOreNames) {
        super(properties);
        this.targetOreNames = targetOreNames;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            BlockPos pos = player.blockPosition();
            player.sendSystemMessage(Component.literal(scanRegion(level, pos, stack)));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    protected String scanRegion(Level level, BlockPos center, ItemStack stack) {
        int xc = center.getX();
        int yc = center.getY();
        int zc = center.getZ();
        int y0 = Math.max(level.getMinBuildHeight(), yc - SCAN_RANGE_V);
        int y1 = Math.min(level.getMaxBuildHeight() - 1, yc + SCAN_RANGE_V);
        double weight = 0;
        double totalWeight = 0;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int i = -SCAN_RANGE_H; i <= SCAN_RANGE_H; i++) for (int j = -SCAN_RANGE_H; j <= SCAN_RANGE_H; j++) {
            int x = xc + i;
            int z = zc + j;
            for (int y = y0; y <= y1; y++) {
                int k = y - yc;
                if ((i | j | k) != 0) {
                    double w = 1.0 / (i * i + j * j + k * k);
                    totalWeight += w;
                    mutable.set(x, y, z);
                    if (isTarget(level, mutable)) weight += w;
                }
            }
        }
        String name = getName(stack).getString();
        return String.format(Locale.ROOT, "%s reads %.2f", name, totalWeight == 0 ? 0 : 1000 * weight / totalWeight);
    }

    protected boolean isTarget(Level level, BlockPos pos) {
        for (String oreName : OreBlockResolver.getCanonicalOreNames(level.getBlockState(pos)))
            if (targetOreNames.contains(oreName)) return true;
        return false;
    }
}
