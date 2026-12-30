package gcewing.prospecting.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import gcewing.prospecting.ModBlockEntities;
import gcewing.prospecting.ModBlocks;
import gcewing.prospecting.ModItems;
import gcewing.prospecting.block.SeismicRecorderBlock;
import gcewing.prospecting.item.InkBottleItem;
import gcewing.prospecting.menu.SeismicRecorderMenu;
import gcewing.prospecting.survey.OreBlockResolver;
import gcewing.prospecting.survey.PlayerSurveyData;
import gcewing.prospecting.survey.SurveyArea;
import gcewing.prospecting.survey.SurveyTier;
import gcewing.prospecting.survey.network.SurveyChunkServerHandler;

/**
 * Server-authoritative Surveyor state machine and inventory. A scan creates an exact 128x128 {@link SurveyArea},
 * then processes one X/Z row per server tick without forcing unloaded chunks to load.
 */
public class SeismicRecorderBlockEntity extends BlockEntity implements MenuProvider {

    public static final int PAPER_SLOT = 0;
    public static final int BLACK_INK_SLOT = 1;
    public static final int MAGENTA_INK_SLOT = 2;
    public static final int YELLOW_INK_SLOT = 3;
    public static final int CYAN_INK_SLOT = 4;
    public static final int GUNPOWDER_SLOT = 5;
    public static final int NUM_SLOTS = 7;
    // Keep the old seventh slot loadable so legacy survey results are recoverable by breaking the block.
    public static final int LEGACY_RESULT_SLOT = 6;
    private static final int LINK_CHECK_INTERVAL = 100;

    public enum ReadyStatus {
        RDY(false, "Ready"),
        RUN(false, "Analyzing..."),
        NEG(true, "Too few geophones"),
        GTC(true, "Geophones too close"),
        OOP(true, "Out of Paper"),
        OOG(true, "Out of Gunpowder"),
        OOI0(true, "Out of Black Ink"),
        OOI1(true, "Out of Magenta Ink"),
        OOI2(true, "Out of Yellow Ink"),
        OOI3(true, "Out of Cyan Ink"),
        OWN(true, "Open Surveyor to claim ownership");

        public final boolean error;
        public final String message;

        ReadyStatus(boolean error, String message) { this.error = error; this.message = message; }
    }

    private static final ReadyStatus[] OOI = { ReadyStatus.OOI0, ReadyStatus.OOI1, ReadyStatus.OOI2, ReadyStatus.OOI3 };

    private final ItemStackHandler inventory = new ItemStackHandler(NUM_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncToClient();
        }
    };

    private boolean signalled;
    private boolean activated;
    private int phase;
    private int numGeophones;
    private boolean geophonesOkay;
    private int linkTimer;
    private UUID ownerId;
    private UUID activeSurveyId;

    public SeismicRecorderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEISMIC_RECORDER.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }

    @Override
    public Component getDisplayName() { return Component.translatable("block.prospectingcraft.seismic_recorder"); }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new SeismicRecorderMenu(windowId, playerInventory, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putBoolean("signalled", signalled);
        tag.putBoolean("activated", activated);
        tag.putInt("phase", phase);
        tag.putInt("numGeophones", numGeophones);
        tag.putBoolean("geophonesOkay", geophonesOkay);
        if (ownerId != null) tag.putString("ownerId", ownerId.toString());
        if (activeSurveyId != null) tag.putString("activeSurveyId", activeSurveyId.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("inventory")) inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        signalled = tag.getBoolean("signalled");
        activated = tag.getBoolean("activated");
        phase = tag.getInt("phase");
        numGeophones = tag.getInt("numGeophones");
        geophonesOkay = tag.getBoolean("geophonesOkay");
        ownerId = readUuid(tag, "ownerId");
        activeSurveyId = readUuid(tag, "activeSurveyId");
    }

    private static UUID readUuid(CompoundTag tag, String key) {
        if (!tag.contains(key)) return null;
        try { return UUID.fromString(tag.getString(key)); } catch (IllegalArgumentException e) { return null; }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // NOTE: super.getUpdateTag() does not include saveAdditional() fields in 1.21.1,
        // so write them explicitly or the client copy never sees owner/inventory/state.
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection,
                             net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,
                             HolderLookup.Provider registries) {
        super.onDataPacket(connection, packet, registries);
    }

    public void syncToClient() {
        Level lvl = getLevel();
        if (lvl != null && !lvl.isClientSide()) {
            BlockState state = getBlockState();
            lvl.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    public UUID getOwnerId() { return ownerId; }

    public void setOwnerId(UUID ownerId) {
        this.ownerId = ownerId;
        setChanged();
        syncToClient();
    }

    public boolean isActivated() { return activated; }
    public int getPhase() { return phase; }

    public void inputSignal(boolean signal) {
        if (signal && !signalled) tryBeginScan();
        signalled = signal;
        setChanged();
    }

    private boolean hasPaper() {
        ItemStack stack = inventory.getStackInSlot(PAPER_SLOT);
        return !stack.isEmpty() && stack.is(Items.PAPER);
    }

    private int emptyInkNo() {
        for (int i = BLACK_INK_SLOT; i <= CYAN_INK_SLOT; i++)
            if (!isExpectedInkBottle(i, inventory.getStackInSlot(i))) return i - BLACK_INK_SLOT;
        return -1;
    }

    private boolean hasGunpowder() {
        ItemStack stack = inventory.getStackInSlot(GUNPOWDER_SLOT);
        return !stack.isEmpty() && stack.is(Items.GUNPOWDER);
    }

    public boolean isReadyToActivate() { return getReadyStatus() == ReadyStatus.RDY; }

    public ReadyStatus getReadyStatus() {
        if (ownerId == null) return ReadyStatus.OWN;
        if (activated) return ReadyStatus.RUN;
        if (numGeophones < 3) return ReadyStatus.NEG;
        if (!geophonesOkay) return ReadyStatus.GTC;
        if (!hasPaper()) return ReadyStatus.OOP;
        if (!hasGunpowder()) return ReadyStatus.OOG;
        int i = emptyInkNo();
        if (i >= 0) return OOI[i];
        return ReadyStatus.RDY;
    }

    public boolean blink() { return (phase & 8) != 0; }

    private boolean isExpectedInkBottle(int slot, ItemStack stack) {
        int inkIndex = slot - BLACK_INK_SLOT;
        return inkIndex >= 0 && inkIndex < 4 && !stack.isEmpty() && stack.getItem() == ModItems.inkItem(inkIndex);
    }

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        if (slot == PAPER_SLOT) return item == Items.PAPER;
        if (slot >= BLACK_INK_SLOT && slot <= CYAN_INK_SLOT) return isExpectedInkBottle(slot, stack);
        if (slot == GUNPOWDER_SLOT) return item == Items.GUNPOWDER;
        return false;
    }

    private void damageInkBottles() {
        for (int i = BLACK_INK_SLOT; i <= CYAN_INK_SLOT; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() instanceof InkBottleItem) {
                ItemStack damaged = stack.copy();
                int damage = damaged.getDamageValue() + 1;
                damaged.setDamageValue(damage);
                if (damage >= damaged.getItem().getMaxDamage(damaged))
                    inventory.setStackInSlot(i, new ItemStack(Items.GLASS_BOTTLE));
                else inventory.setStackInSlot(i, damaged);
            }
        }
    }

    private void consumeSurveySupplies() {
        inventory.extractItem(PAPER_SLOT, 1, false);
        damageInkBottles();
        inventory.extractItem(GUNPOWDER_SLOT, 1, false);
    }

    public boolean tryBeginScan() {
        if (level == null || level.isClientSide() || !isReadyToActivate()) return false;
        beginScan();
        return true;
    }

    private void beginScan() {
        if (ownerId == null || level == null) return;
        String dimension = level.dimension().location().toString();
        SurveyArea surveyArea = new SurveyArea(
            getSurveyTier(), dimension, worldPosition.getX() - 64, worldPosition.getZ() - 64, 128, 128);
        PlayerSurveyData.get(level, ownerId).addSurveyArea(surveyArea);
        activeSurveyId = surveyArea.getSurveyId();
        consumeSurveySupplies();
        level.explode(
            null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 0.0F, false,
            Level.ExplosionInteraction.NONE);
        activated = true;
        phase = 0;
        setChanged();
        syncToClient();
    }

    private SurveyTier getSurveyTier() {
        if (getBlockState().getBlock() instanceof SeismicRecorderBlock block) return block.getSurveyTier();
        return SurveyTier.BASE;
    }

    public void tickServer() {
        if (level == null || level.isClientSide()) return;
        if (linkTimer++ >= LINK_CHECK_INTERVAL) {
            linkTimer = 0;
            checkForLink();
        }
        if (activated) updateActiveScan();
    }

    private void updateActiveScan() {
        PlayerSurveyData playerSurveyData = getPlayerSurveyData();
        SurveyArea activeSurvey = playerSurveyData == null ? null : playerSurveyData.getSurveyArea(activeSurveyId);
        if (activeSurvey == null) {
            activated = false;
            phase = 0;
            activeSurveyId = null;
            setChanged();
            syncToClient();
            return;
        }
        if (phase < 128) {
            scanRow(phase, playerSurveyData, activeSurvey);
            phase += 1;
        } else {
            activated = false;
            phase = 0;
            notifySurveyChanged(activeSurvey);
            activeSurveyId = null;
            syncToClient();
        }
        setChanged();
    }

    public void cancelActiveScan() {
        if (!activated || activeSurveyId == null || level != null && level.isClientSide()) return;
        PlayerSurveyData playerSurveyData = getPlayerSurveyData();
        SurveyArea removedSurvey = playerSurveyData == null ? null : playerSurveyData.removeSurveyArea(activeSurveyId);
        activated = false;
        phase = 0;
        activeSurveyId = null;
        setChanged();
        syncToClient();
        if (removedSurvey != null) notifySurveyChanged(removedSurvey);
    }

    private void notifySurveyChanged(SurveyArea surveyArea) {
        SurveyChunkServerHandler.INSTANCE.notifySurveyChanged((net.minecraft.server.level.ServerLevel) level, ownerId, surveyArea);
    }

    private void checkForLink() {
        List<BlockPos> geophonePositions = findNearbyGeophonePositions(worldPosition);
        int ng = geophonePositions.size();
        boolean ok = hasWellSeparatedTrio(worldPosition, geophonePositions);
        if (numGeophones != ng || geophonesOkay != ok) {
            numGeophones = ng;
            geophonesOkay = ok;
            setChanged();
            syncToClient();
        }
    }

    private List<BlockPos> findNearbyGeophonePositions(BlockPos recorderPos) {
        List<BlockPos> positions = new ArrayList<BlockPos>();
        if (level == null) return positions;
        for (int dx = -15; dx <= 15; dx++) for (int dz = -15; dz <= 15; dz++) {
            BlockPos p = recorderPos.offset(dx, 0, dz);
            if (!level.hasChunkAt(p)) continue;
            if (level.getBlockState(p).is(ModBlocks.GEOPHONE.get())) positions.add(p.immutable());
        }
        return positions;
    }

    static boolean hasWellSeparatedTrio(BlockPos recorderPos, List<BlockPos> geophonePositions) {
        for (int first = 0; first < geophonePositions.size(); first++) {
            BlockPos firstPos = geophonePositions.get(first);
            if (!isWellSeparated(recorderPos, firstPos)) continue;
            for (int second = first + 1; second < geophonePositions.size(); second++) {
                BlockPos secondPos = geophonePositions.get(second);
                if (!isWellSeparated(recorderPos, secondPos) || !isWellSeparated(firstPos, secondPos)) continue;
                for (int third = second + 1; third < geophonePositions.size(); third++) {
                    BlockPos thirdPos = geophonePositions.get(third);
                    if (isWellSeparated(recorderPos, thirdPos) && isWellSeparated(firstPos, thirdPos)
                        && isWellSeparated(secondPos, thirdPos)) return true;
                }
            }
        }
        return false;
    }

    private static boolean isWellSeparated(BlockPos first, BlockPos second) {
        long dx = first.getX() - second.getX();
        long dy = first.getY() - second.getY();
        long dz = first.getZ() - second.getZ();
        return dx * dx + dy * dy + dz * dz >= 7.5 * 7.5;
    }

    private void scanRow(int j, PlayerSurveyData playerSurveyData, SurveyArea surveyArea) {
        int r = 64;
        int x0 = worldPosition.getX();
        int z0 = worldPosition.getZ();
        int z = z0 - r + j;
        if (level == null) return;
        for (int i = 0; i < 128; i++) {
            int x = x0 - r + i;
            if (level.hasChunkAt(x, z)) scanCoords(x, z, surveyArea);
        }
        playerSurveyData.markDirty();
    }

    private void scanCoords(int x, int z, SurveyArea surveyArea) {
        if (level == null) return;
        surveyArea.markSurveyed(x, z);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        int yMax = Math.min(worldPosition.getY(), level.getMaxBuildHeight());
        for (int y = level.getMinBuildHeight(); y < yMax; y++) {
            mutable.set(x, y, z);
            for (String oreName : OreBlockResolver.getCanonicalOreNames(level.getBlockState(mutable)))
                surveyArea.recordOre(x, z, oreName, 1);
        }
    }

    private PlayerSurveyData getPlayerSurveyData() {
        if (ownerId == null || level == null) return null;
        return PlayerSurveyData.get(level, ownerId);
    }

    public void dropInventory(Level lvl, BlockPos pos) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.extractItem(i, 64, false);
            if (!stack.isEmpty()) {
                ItemEntity entity = new ItemEntity(lvl, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
                entity.setDefaultPickUpDelay();
                lvl.addFreshEntity(entity);
            }
        }
    }
}
