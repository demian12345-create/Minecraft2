package gcewing.prospecting.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import gcewing.prospecting.ModBlocks;
import gcewing.prospecting.ModMenus;
import gcewing.prospecting.block.SeismicRecorderBlock;
import gcewing.prospecting.blockentity.SeismicRecorderBlockEntity;

public class SeismicRecorderMenu extends AbstractContainerMenu {

    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 176;
    public static final int MACHINE_SLOT_COUNT = 6;

    private final BlockPos pos;
    private final SeismicRecorderBlockEntity te;
    private final ContainerData data;

    public SeismicRecorderMenu(int windowId, Inventory playerInventory, BlockPos pos) {
        super(ModMenus.SEISMIC_RECORDER.get(), windowId);
        this.pos = pos;
        SeismicRecorderBlockEntity resolved =
            playerInventory.player.level().getBlockEntity(pos) instanceof SeismicRecorderBlockEntity found ? found : null;
        this.te = resolved;
        this.data = new SimpleContainerData(3);
        // Slot 2 mirrors the server-computed readiness status for the client GUI.
        if (resolved != null) this.data.set(2, resolved.getReadyStatus().ordinal());
        addDataSlots(this.data);

        ItemStackHandler handler = te != null ? te.getInventory() : new ItemStackHandler(SeismicRecorderBlockEntity.NUM_SLOTS);
        addSlot(new MachineSlot(handler, SeismicRecorderBlockEntity.PAPER_SLOT, 16, 24));
        for (int i = 0; i < 4; i++)
            addSlot(new MachineSlot(handler, SeismicRecorderBlockEntity.BLACK_INK_SLOT + i, 38 + 18 * i, 24));
        addSlot(new MachineSlot(handler, SeismicRecorderBlockEntity.GUNPOWDER_SLOT, 140, 67));

        // Player inventory (original texture layout: x=8, y=94, hotbar at y+58=152)
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new net.minecraft.world.inventory.Slot(playerInventory, 9 + row * 9 + col, 8 + col * 18, 94 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new net.minecraft.world.inventory.Slot(playerInventory, col, 8 + col * 18, 152));
    }

    private class MachineSlot extends SlotItemHandler {
        MachineSlot(ItemStackHandler handler, int index, int x, int y) { super(handler, index, x, y); }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isActivated() && (te == null || te.isItemValidForSlot(getSlotIndex(), stack));
        }

        @Override
        public boolean mayPickup(Player player) { return !isActivated(); }
    }

    public boolean isActivated() {
        return data.get(0) != 0 || te != null && te.isActivated();
    }

    @Override
    public void broadcastChanges() {
        if (te != null) {
            data.set(0, te.isActivated() ? 1 : 0);
            data.set(1, te.getPhase());
            data.set(2, te.getReadyStatus().ordinal());
        }
        super.broadcastChanges();
    }

    public ContainerData getSyncData() { return data; }
    public BlockPos getPos() { return pos; }
    public SeismicRecorderBlockEntity getBlockEntity() { return te; }

    public boolean tryActivateFor(Player player) {
        return isValidActivationContext(
            player instanceof ServerPlayer && !player.isRemoved(),
            player != null && player.containerMenu == this,
            te != null && te.getLevel() != null && !te.getLevel().isClientSide(),
            player != null && te != null && player.level() == te.getLevel(),
            hasCurrentTileEntity(),
            hasSurveyorBlock(),
            player != null && te != null && SeismicRecorderBlock.canPlayerAccess(te.getOwnerId(), player.getUUID()),
            getDistanceSquared(player));
        // Note: te.tryBeginScan() is invoked by the caller when this returns true.
    }

    public boolean activateForPlayer(Player player) {
        if (!tryActivateFor(player) || te == null) return false;
        return te.tryBeginScan();
    }

    private boolean hasCurrentTileEntity() {
        if (te == null || te.getLevel() == null) return false;
        return te.getLevel().getBlockEntity(te.getBlockPos()) == te;
    }

    private boolean hasSurveyorBlock() {
        return te != null && te.getLevel() != null
            && te.getLevel().getBlockState(te.getBlockPos()).getBlock() instanceof SeismicRecorderBlock;
    }

    private double getDistanceSquared(Player player) {
        if (player == null) return Double.POSITIVE_INFINITY;
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    static boolean isValidActivationContext(boolean activePlayer, boolean currentContainer, boolean validWorld,
        boolean sameWorld, boolean currentTileEntity, boolean surveyorBlock, boolean ownerMatches,
        double distanceSquared) {
        return activePlayer && currentContainer && validWorld && sameWorld && currentTileEntity && surveyorBlock
            && ownerMatches && distanceSquared <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (isActivated()) return ItemStack.EMPTY;
        net.minecraft.world.inventory.Slot slot = slots.get(index);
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
        return player.level().getBlockEntity(pos) == te && player.distanceToSqr(
            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0
            && player.level().getBlockState(pos).getBlock() instanceof SeismicRecorderBlock;
    }
}
