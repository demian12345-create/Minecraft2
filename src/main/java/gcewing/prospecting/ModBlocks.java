package gcewing.prospecting;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import gcewing.prospecting.block.GeophoneBlock;
import gcewing.prospecting.block.GSAKitBlock;
import gcewing.prospecting.block.SeismicRecorderBlock;
import gcewing.prospecting.survey.SurveyTier;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ProspectingCraft.MODID);

    public static final DeferredBlock<SeismicRecorderBlock> SEISMIC_RECORDER = BLOCKS.register(
        "seismic_recorder",
        () -> new SeismicRecorderBlock(
            SurveyTier.BASE,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD)
                .requiresCorrectToolForDrops()));

    public static final DeferredBlock<SeismicRecorderBlock> SEISMIC_RECORDER_STEEL = BLOCKS.register(
        "seismic_recorder_steel",
        () -> new SeismicRecorderBlock(
            SurveyTier.STEEL,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.WOOD)
                .requiresCorrectToolForDrops()));

    public static final DeferredBlock<SeismicRecorderBlock> SEISMIC_RECORDER_DESH = BLOCKS.register(
        "seismic_recorder_desh",
        () -> new SeismicRecorderBlock(
            SurveyTier.DESH,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(4.0F, 8.0F).sound(SoundType.WOOD)
                .requiresCorrectToolForDrops()));

    public static final DeferredBlock<GeophoneBlock> GEOPHONE = BLOCKS.register(
        "geophone",
        () -> new GeophoneBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F, 2.0F).sound(SoundType.WOOD)
                .noOcclusion()));

    public static final DeferredBlock<GSAKitBlock> GSA_KIT = BLOCKS.register(
        "gsa_kit",
        () -> new GSAKitBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F, 2.0F).sound(SoundType.WOOD)
                .noOcclusion()));

    private ModBlocks() {}
}
