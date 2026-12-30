package gcewing.prospecting.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import gcewing.prospecting.ModBlockEntities;
import gcewing.prospecting.ModMenus;
import gcewing.prospecting.blockentity.GSAKitBlockEntity;

public class GSAKitMenu extends AbstractContainerMenu {

    public static final int GUI_WIDTH = 224;
    public static final int GUI_HEIGHT = 192;
    public static final int MACHINE_SLOT_COUNT = 3;

    private final BlockPos pos;
    private final GSAKitBlockEntity te;
    private final ContainerData data;

    public GSAKitMenu(int windowId, Inventory playerInventory, BlockPos pos) {
        super(ModMenus.GSA_KIT.get(), windowId);
        this.pos = pos;
        this.te = playerInventory.player.level().getBlockEntity(pos) instanceof GSAKitBlockEntity found ? found : null;
        this.data = new SimpleContainerData(4);
        addDataSlots(this.data);

        ItemStackHandler handler = te != null ? te.getInventory() : new ItemStackHandler(GSAKitBlockEntity.NUM_SLOTS);
        addSlot(new ValidatedSlot(handler, GSAKitBlockEntity.SAMPLE_SLOT, 98, 23));
        addSlot(new ValidatedSlot(handler, GSAKitBlockEntity.LITMUS_PAPER_SLOT, 116, 23));
        addSlot(new ValidatedSlot(handler, GSAKitBlockEntity.BOOK_SLOT, 171, 23));

        // Rotated player inventory, matching the original GSA Kit layout
        // (addPlayerSlotsRotated(player, 9, 23): main columns at x=67,49,31, hotbar column at x=9).
        for (int col = 0; col < 3; col++)
            for (int row = 0; row < 9; row++)
                addSlot(new Slot(playerInventory, 9 + col * 9 + row, 67 - col * 18, 23 + row * 18));
        for (int row = 0; row < 9; row++)
            addSlot(new Slot(playerInventory, row, 9, 23 + row * 18));
    }

    private class ValidatedSlot extends SlotItemHandler {
        ValidatedSlot(ItemStackHandler handler, int index, int x, int y) { super(handler, index, x, y); }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return te == null || te.isItemValidForSlot(getSlotIndex(), stack);
        }
    }

    @Override
    public void broadcastChanges() {
        if (te != null) {
            data.set(0, te.getState().ordinal());
            data.set(1, te.getYCurrent());
            data.set(2, te.getYMin());
            data.set(3, te.getYMax());
        }
        super.broadcastChanges();
    }

    public ContainerData getSyncData() { return data; }
    public BlockPos getPos() { return pos; }
    public GSAKitBlockEntity getBlockEntity() { return te; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int totalSlots = MACHINE_SLOT_COUNT + 36;
        if (index < MACHINE_SLOT_COUNT) {
            if (!moveItemStackTo(stack, MACHINE_SLOT_COUNT, totalSlots, false)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, MACHINE_SLOT_COUNT, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (te == null) return false;
        return player.level().getBlockEntity(pos) == te
            && player.level().getBlockState(pos).getBlock() == gcewing.prospecting.ModBlocks.GSA_KIT.get()
            && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
