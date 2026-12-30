package gcewing.prospecting;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import gcewing.prospecting.blockentity.GSAKitBlockEntity;
import gcewing.prospecting.blockentity.SeismicRecorderBlockEntity;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, ProspectingCraft.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeismicRecorderBlockEntity>> SEISMIC_RECORDER =
        BLOCK_ENTITIES.register(
            "seismic_recorder",
            () -> BlockEntityType.Builder
                .of(
                    SeismicRecorderBlockEntity::new, ModBlocks.SEISMIC_RECORDER.get(),
                    ModBlocks.SEISMIC_RECORDER_STEEL.get(), ModBlocks.SEISMIC_RECORDER_DESH.get())
                .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GSAKitBlockEntity>> GSA_KIT =
        BLOCK_ENTITIES.register(
            "gsa_kit",
            () -> BlockEntityType.Builder.of(GSAKitBlockEntity::new, ModBlocks.GSA_KIT.get()).build(null));

    private ModBlockEntities() {}
}
