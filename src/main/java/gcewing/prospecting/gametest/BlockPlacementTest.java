package gcewing.prospecting.gametest;

import java.lang.reflect.Field;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import gcewing.prospecting.ModBlocks;
import gcewing.prospecting.ModItems;
import gcewing.prospecting.blockentity.GSAKitBlockEntity;
import gcewing.prospecting.blockentity.SeismicRecorderBlockEntity;
import gcewing.prospecting.survey.PlayerSurveyData;

/** Regression tests for block placement crashes reported for the Surveyor blocks. */
public final class BlockPlacementTest {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    private BlockPlacementTest() {}

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = "prospectingcraft", template = "empty3x3x3", timeoutTicks = 100)
    public static void placeBaseRecorder(GameTestHelper helper) {
        placeRecorderAndTick(helper, ModBlocks.SEISMIC_RECORDER.get().defaultBlockState());
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = "prospectingcraft", template = "empty3x3x3", timeoutTicks = 100)
    public static void placeSteelRecorder(GameTestHelper helper) {
        placeRecorderAndTick(helper, ModBlocks.SEISMIC_RECORDER_STEEL.get().defaultBlockState());
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = "prospectingcraft", template = "empty3x3x3", timeoutTicks = 100)
    public static void placeDeshRecorder(GameTestHelper helper) {
        placeRecorderAndTick(helper, ModBlocks.SEISMIC_RECORDER_DESH.get().defaultBlockState());
    }

    private static void placeRecorderAndTick(GameTestHelper helper, net.minecraft.world.level.block.state.BlockState state) {
        helper.setBlock(CENTER, state);
        helper.runAfterDelay(10, () -> {
            Level level = helper.getLevel();
            BlockPos abs = helper.absolutePos(CENTER);
            Object be = level.getBlockEntity(abs);
            if (!(be instanceof SeismicRecorderBlockEntity)) {
                throw new IllegalStateException(
                    "Expected SeismicRecorderBlockEntity at " + abs + " but got " + be);
            }
            helper.succeed();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = "prospectingcraft", template = "empty3x3x3", timeoutTicks = 100)
    public static void placeGeophoneAndGsaKit(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 1, 1), ModBlocks.GEOPHONE.get().defaultBlockState());
        helper.setBlock(new BlockPos(2, 1, 1), ModBlocks.GSA_KIT.get().defaultBlockState());
        helper.runAfterDelay(10, () -> {
            Level level = helper.getLevel();
            Object be = level.getBlockEntity(helper.absolutePos(new BlockPos(2, 1, 1)));
            if (!(be instanceof GSAKitBlockEntity)) {
                throw new IllegalStateException("Expected GSAKitBlockEntity but got " + be);
            }
            helper.assertBlockState(
                new BlockPos(0, 1, 1), s -> s.is(ModBlocks.GEOPHONE.get()), () -> "Geophone missing");
            helper.succeed();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(templateNamespace = "prospectingcraft", template = "empty3x3x3", timeoutTicks = 400)
    public static void recorderScanRuns(GameTestHelper helper) throws Exception {
        helper.setBlock(CENTER, ModBlocks.SEISMIC_RECORDER.get().defaultBlockState());
        Level level = helper.getLevel();
        BlockPos abs = helper.absolutePos(CENTER);
        if (!(level.getBlockEntity(abs) instanceof SeismicRecorderBlockEntity be)) {
            throw new IllegalStateException("Recorder BE missing right after placement");
        }
        UUID owner = UUID.randomUUID();
        be.setOwnerId(owner);
        be.getInventory().setStackInSlot(SeismicRecorderBlockEntity.PAPER_SLOT, new ItemStack(Items.PAPER));
        for (int i = 0; i < 4; i++)
            be.getInventory().setStackInSlot(
                SeismicRecorderBlockEntity.BLACK_INK_SLOT + i, new ItemStack(ModItems.inkItem(i)));
        be.getInventory().setStackInSlot(SeismicRecorderBlockEntity.GUNPOWDER_SLOT, new ItemStack(Items.GUNPOWDER));
        setIntField(be, "numGeophones", 3);
        setBooleanField(be, "geophonesOkay", true);

        if (!be.tryBeginScan()) throw new IllegalStateException("Scan did not start; status=" + be.getReadyStatus());

        helper.runAfterDelay(160, () -> {
            if (be.isActivated()) throw new IllegalStateException("Scan still active after 160 ticks");
            PlayerSurveyData data = PlayerSurveyData.get(level, owner);
            if (data.getSurveyAreaCount() < 1) throw new IllegalStateException("No survey area stored");
            helper.succeed();
        });
    }

    private static void setIntField(Object target, String name, int value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.setInt(target, value);
    }

    private static void setBooleanField(Object target, String name, boolean value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.setBoolean(target, value);
    }

    @GameTest(templateNamespace = "prospectingcraft", template = "empty3x3x3", timeoutTicks = 100)
    @PrefixGameTestTemplate(false)
    public static void recorderSyncsOwnerToClient(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.SEISMIC_RECORDER.get().defaultBlockState());
        Level level = helper.getLevel();
        BlockPos abs = helper.absolutePos(CENTER);
        if (!(level.getBlockEntity(abs) instanceof SeismicRecorderBlockEntity be)) {
            throw new IllegalStateException("Recorder BE missing after placement");
        }
        UUID owner = UUID.randomUUID();
        be.setOwnerId(owner);
        if (be.getUpdatePacket() == null) {
            throw new IllegalStateException("getUpdatePacket() is null: client GUI would never see the owner");
        }
        String syncedOwner = be.getUpdateTag(level.registryAccess()).getString("ownerId");
        if (!owner.toString().equals(syncedOwner)) {
            throw new IllegalStateException("Update tag does not contain ownerId (got: " + syncedOwner + ")");
        }
        helper.succeed();
    }
}
