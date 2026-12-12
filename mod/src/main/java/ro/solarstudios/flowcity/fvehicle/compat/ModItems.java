package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Itemele medicale EGK pentru ambulanta (trepied de transfuzii, punga de sange) nu exista in FlowCity. */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ModItems {
    private ModItems() {}
    // itemele medicale sunt inregistrate de FlowCityCore (namespace egk); fara el raman "goale"
    public static final Supplier<Item> TREPIED_TRANSFUZII = () -> item("trepied_transfuzii");
    public static final Supplier<Item> PUNGA_SANGE = () -> item("punga_sange");

    private static Item item(String id) {
        Item i = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("egk", id));
        return i == null ? Items.AIR : i;
    }
}
