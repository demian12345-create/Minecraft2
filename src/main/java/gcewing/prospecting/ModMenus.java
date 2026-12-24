package gcewing.prospecting;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import gcewing.prospecting.menu.GSAKitMenu;
import gcewing.prospecting.menu.SeismicRecorderMenu;

public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ProspectingCraft.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<SeismicRecorderMenu>> SEISMIC_RECORDER = MENUS.register(
        "seismic_recorder",
        () -> IMenuTypeExtension.create((windowId, inv, data) -> new SeismicRecorderMenu(windowId, inv, data.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<GSAKitMenu>> GSA_KIT = MENUS.register(
        "gsa_kit",
        () -> IMenuTypeExtension.create((windowId, inv, data) -> new GSAKitMenu(windowId, inv, data.readBlockPos())));

    private ModMenus() {}
}
