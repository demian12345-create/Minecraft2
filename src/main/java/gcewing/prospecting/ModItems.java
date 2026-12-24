package gcewing.prospecting;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import gcewing.prospecting.item.DetectorItem;
import gcewing.prospecting.item.EyeglassItem;
import gcewing.prospecting.item.GeologicalSampleItem;
import gcewing.prospecting.item.InkBottleItem;
import gcewing.prospecting.item.MagnetometerItem;
import gcewing.prospecting.item.NaquadahDetectorItem;
import gcewing.prospecting.item.ProspectingPickItem;
import gcewing.prospecting.item.SeismicSurveyItem;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ProspectingCraft.MODID);

    public static final DeferredItem<net.minecraft.world.item.BlockItem> SEISMIC_RECORDER =
        ITEMS.registerSimpleBlockItem("seismic_recorder", ModBlocks.SEISMIC_RECORDER);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SEISMIC_RECORDER_STEEL =
        ITEMS.registerSimpleBlockItem("seismic_recorder_steel", ModBlocks.SEISMIC_RECORDER_STEEL);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SEISMIC_RECORDER_DESH =
        ITEMS.registerSimpleBlockItem("seismic_recorder_desh", ModBlocks.SEISMIC_RECORDER_DESH);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> GEOPHONE =
        ITEMS.registerSimpleBlockItem("geophone", ModBlocks.GEOPHONE);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> GSA_KIT =
        ITEMS.registerSimpleBlockItem("gsa_kit", ModBlocks.GSA_KIT);

    public static final DeferredItem<InkBottleItem> INK_BOTTLE_BLACK =
        ITEMS.register("ink_bottle_black", () -> new InkBottleItem(new Item.Properties().durability(16)));
    public static final DeferredItem<InkBottleItem> INK_BOTTLE_MAGENTA =
        ITEMS.register("ink_bottle_magenta", () -> new InkBottleItem(new Item.Properties().durability(16)));
    public static final DeferredItem<InkBottleItem> INK_BOTTLE_YELLOW =
        ITEMS.register("ink_bottle_yellow", () -> new InkBottleItem(new Item.Properties().durability(16)));
    public static final DeferredItem<InkBottleItem> INK_BOTTLE_CYAN =
        ITEMS.register("ink_bottle_cyan", () -> new InkBottleItem(new Item.Properties().durability(16)));

    public static final DeferredItem<Item> SOWS_EAR = ITEMS.registerSimpleItem("sows_ear");
    public static final DeferredItem<Item> LITMUS_PAPER = ITEMS.registerSimpleItem("litmus_paper");
    public static final DeferredItem<Item> REDTOOTH_TRANSMITTER = ITEMS.registerSimpleItem("redtooth_transmitter");
    public static final DeferredItem<Item> REDTOOTH_RECEIVER = ITEMS.registerSimpleItem("redtooth_receiver");
    public static final DeferredItem<Item> TEST_TUBE = ITEMS.registerSimpleItem("test_tube");

    public static final DeferredItem<GeologicalSampleItem> GEOLOGICAL_SAMPLE =
        ITEMS.register("geological_sample", () -> new GeologicalSampleItem(new Item.Properties().durability(16)));
    public static final DeferredItem<ProspectingPickItem> PROSPECTING_PICK =
        ITEMS.register("prospecting_pick", () -> new ProspectingPickItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<EyeglassItem> EYEGLASS = ITEMS.register("eyeglass", EyeglassItem::new);
    public static final DeferredItem<MagnetometerItem> MAGNETOMETER =
        ITEMS.register("magnetometer", MagnetometerItem::new);
    public static final DeferredItem<NaquadahDetectorItem> NAQUADAH_DETECTOR =
        ITEMS.register("naquadah_detector", NaquadahDetectorItem::new);
    public static final DeferredItem<SeismicSurveyItem> SEISMIC_SURVEY =
        ITEMS.register("seismic_survey", () -> new SeismicSurveyItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}

    /** Expected ink item for Surveyor slots 0..3 (black, magenta, yellow, cyan). */
    public static Item inkItem(int index) {
        return switch (index) {
            case 0 -> INK_BOTTLE_BLACK.get();
            case 1 -> INK_BOTTLE_MAGENTA.get();
            case 2 -> INK_BOTTLE_YELLOW.get();
            case 3 -> INK_BOTTLE_CYAN.get();
            default -> throw new IllegalArgumentException("Invalid ink index: " + index);
        };
    }
}
