package gcewing.prospecting.item;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

public class GeologicalSampleItem extends Item {

    public GeologicalSampleItem(Properties properties) { super(properties); }

    @Nullable
    public static BlockPos getSamplePosition(ItemStack stack) {
        if (!(stack.getItem() instanceof GeologicalSampleItem)) return null;
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains("xCoord")) return null;
        return new BlockPos(tag.getInt("xCoord"), tag.getInt("yCoord"), tag.getInt("zCoord"));
    }

    public static void setSamplePosition(ItemStack stack, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("xCoord", pos.getX());
        tag.putInt("yCoord", pos.getY());
        tag.putInt("zCoord", pos.getZ());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlockPos pos = getSamplePosition(stack);
        if (pos != null)
            tooltip.add(Component.literal(String.format("From X=%s Y=%s Z=%s", pos.getX(), pos.getY(), pos.getZ())));
    }
}
