package gcewing.prospecting.blockentity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import gcewing.prospecting.ModBlockEntities;
import gcewing.prospecting.ModItems;
import gcewing.prospecting.item.GeologicalSampleItem;
import gcewing.prospecting.menu.GSAKitMenu;
import gcewing.prospecting.survey.OreBlockResolver;

/** Geological Sample Analysis Kit: weighted regional analysis around a taken sample (legacy machine, kept hidden). */
public class GSAKitBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SAMPLE_SLOT = 0;
    public static final int LITMUS_PAPER_SLOT = 1;
    public static final int BOOK_SLOT = 2;
    public static final int NUM_SLOTS = 3;

    public enum State { IDLE, ANALYSING, FINISHED }

    private final ItemStackHandler inventory = new ItemStackHandler(NUM_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    private State state = State.IDLE;
    private BlockPos samplePos;
    private int yMin;
    private int yCurrent;
    private int yMax;
    private List<Bucket> results;
    private BucketCollection buckets;

    public GSAKitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GSA_KIT.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    public State getState() { return state; }
    public BlockPos getSamplePos() { return samplePos; }
    public int getYMin() { return yMin; }
    public int getYCurrent() { return yCurrent; }
    public int getYMax() { return yMax; }
    public List<Bucket> getResults() { return results; }

    @Override
    public Component getDisplayName() { return Component.translatable("block.prospectingcraft.gsa_kit"); }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new GSAKitMenu(windowId, playerInventory, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("state", state.ordinal());
        tag.putInt("yMin", yMin);
        tag.putInt("yMax", yMax);
        tag.putInt("yCurrent", yCurrent);
        if (samplePos != null) tag.putLong("samplePos", samplePos.asLong());
        if (results != null) {
            ListTag weights = new ListTag();
            ListTag names = new ListTag();
            for (Bucket b : results) {
                weights.add(DoubleTag.valueOf(b.weight));
                names.add(StringTag.valueOf(b.name));
            }
            tag.put("resultWeights", weights);
            tag.put("resultNames", names);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("inventory")) inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        State[] states = State.values();
        int ordinal = tag.getInt("state");
        state = ordinal >= 0 && ordinal < states.length ? states[ordinal] : State.IDLE;
        yMin = tag.getInt("yMin");
        yMax = tag.getInt("yMax");
        yCurrent = tag.getInt("yCurrent");
        samplePos = tag.contains("samplePos") ? BlockPos.of(tag.getLong("samplePos")) : null;
        ListTag weights = tag.getList("resultWeights", net.minecraft.nbt.Tag.TAG_DOUBLE);
        ListTag names = tag.getList("resultNames", net.minecraft.nbt.Tag.TAG_STRING);
        int n = Math.min(weights.size(), names.size());
        results = null;
        if (n > 0) {
            results = new ArrayList<Bucket>();
            for (int i = 0; i < n; i++) {
                Bucket b = new Bucket(((StringTag) names.get(i)).getAsString());
                b.weight = ((DoubleTag) weights.get(i)).getAsDouble();
                results.add(b);
            }
        }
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

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        return switch (slot) {
            case SAMPLE_SLOT -> stack.is(ModItems.GEOLOGICAL_SAMPLE.get());
            case LITMUS_PAPER_SLOT -> stack.is(ModItems.LITMUS_PAPER.get());
            case BOOK_SLOT -> stack.is(Items.WRITABLE_BOOK);
            default -> false;
        };
    }

    private boolean getSample() {
        ItemStack stack = inventory.getStackInSlot(SAMPLE_SLOT);
        if (!stack.isEmpty()) {
            samplePos = GeologicalSampleItem.getSamplePosition(stack);
            return samplePos != null;
        }
        return false;
    }

    private boolean hasSample() { return !inventory.getStackInSlot(SAMPLE_SLOT).isEmpty(); }
    private boolean hasLitmusPaper() { return !inventory.getStackInSlot(LITMUS_PAPER_SLOT).isEmpty(); }
    private boolean readyToAnalyse() { return getSample() && hasLitmusPaper(); }

    public void tickServer() {
        if (level == null || level.isClientSide()) return;
        switch (state) {
            case IDLE -> {
                if (readyToAnalyse()) {
                    beginScan();
                    state = State.ANALYSING;
                    setChanged();
                }
            }
            case ANALYSING -> {
                if (buckets != null && samplePos != null && yCurrent <= yMax) {
                    scanLayer(level, yCurrent, samplePos, buckets);
                    yCurrent++;
                } else {
                    endScan();
                    state = State.FINISHED;
                    syncToClient();
                }
                setChanged();
            }
            case FINISHED -> {
                if (!hasSample()) {
                    state = State.IDLE;
                    setChanged();
                    syncToClient();
                }
            }
        }
    }

    private void beginScan() {
        // Damage the sample by one (it has durability 16); consume one litmus paper.
        ItemStack sample = inventory.getStackInSlot(SAMPLE_SLOT);
        if (!sample.isEmpty()) {
            ItemStack damaged = sample.copy();
            int damage = damaged.getDamageValue() + 1;
            if (damage >= damaged.getItem().getMaxDamage(damaged)) inventory.setStackInSlot(SAMPLE_SLOT, ItemStack.EMPTY);
            else {
                damaged.setDamageValue(damage);
                inventory.setStackInSlot(SAMPLE_SLOT, damaged);
            }
        }
        inventory.extractItem(LITMUS_PAPER_SLOT, 1, false);
        int y = samplePos.getY();
        yMin = Math.max(level.getMinBuildHeight(), y - 16);
        yMax = Math.min(level.getMaxBuildHeight() - 1, y + 16);
        yCurrent = yMin;
        buckets = new BucketCollection();
        results = null;
    }

    private void endScan() {
        if (buckets == null) { results = new ArrayList<Bucket>(); return; }
        buckets.scaleWeights();
        results = buckets.sorted();
    }

    public static List<Bucket> scanRegion(Level level, BlockPos pos) {
        int y0 = Math.max(level.getMinBuildHeight(), pos.getY() - 16);
        int y1 = Math.min(level.getMaxBuildHeight() - 1, pos.getY() + 16);
        BucketCollection buckets = new BucketCollection();
        for (int y = y0; y <= y1; y++) scanLayer(level, y, pos, buckets);
        buckets.scaleWeights();
        return buckets.sorted();
    }

    private static void scanLayer(Level level, int y, BlockPos samplePos, BucketCollection buckets) {
        int xc = samplePos.getX();
        int zc = samplePos.getZ();
        int k = y - samplePos.getY();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int i = -16; i <= 16; i++) for (int j = -16; j <= 16; j++) {
            if ((i | j | k) != 0) {
                int x = xc + i;
                int z = zc + j;
                double weight = 1.0 / (i * i + j * j + k * k);
                buckets.totalWeight += weight;
                mutable.set(x, y, z);
                for (String oreName : OreBlockResolver.getCanonicalOreNames(level.getBlockState(mutable))) {
                    Bucket b = buckets.get(oreName);
                    b.weight += weight;
                }
            }
        }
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

    public static final class Bucket implements Comparable<Bucket> {
        public final String name;
        public double weight;

        public Bucket(String name) { this.name = name; }

        @Override
        public int compareTo(Bucket other) { return Double.compare(other.weight, weight); }
    }

    static final class BucketCollection {
        double totalWeight = 0;
        final Map<String, Bucket> map = new HashMap<String, Bucket>();

        Bucket get(String name) {
            Bucket b = map.get(name);
            if (b == null) {
                b = new Bucket(name);
                map.put(name, b);
            }
            return b;
        }

        void scaleWeights() {
            if (totalWeight > 0) for (Bucket b : map.values()) b.weight /= totalWeight;
            totalWeight = 1;
        }

        List<Bucket> sorted() {
            List<Bucket> list = new ArrayList<Bucket>(map.values());
            Collections.sort(list);
            return list;
        }
    }
}
