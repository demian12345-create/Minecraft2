package gcewing.prospecting;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProspectingCraft.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ALL = TABS.register(
        "all",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.prospectingcraft"))
            .icon(() -> ModBlocks.SEISMIC_RECORDER.get().asItem().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ModItems.SEISMIC_RECORDER.get());
                output.accept(ModItems.SEISMIC_RECORDER_STEEL.get());
                output.accept(ModItems.SEISMIC_RECORDER_DESH.get());
                output.accept(ModItems.GEOPHONE.get());
                output.accept(ModItems.SEISMIC_SURVEY.get());
                output.accept(ModItems.INK_BOTTLE_BLACK.get());
                output.accept(ModItems.INK_BOTTLE_MAGENTA.get());
                output.accept(ModItems.INK_BOTTLE_YELLOW.get());
                output.accept(ModItems.INK_BOTTLE_CYAN.get());
            })
            .build());

    private ModCreativeTabs() {}
}
