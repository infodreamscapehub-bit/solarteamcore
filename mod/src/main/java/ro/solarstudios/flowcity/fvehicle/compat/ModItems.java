package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Itemele medicale EGK pentru ambulanta (trepied de transfuzii, punga de sange) nu exista in FlowCity. */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ModItems {
    private ModItems() {}
    public static final Supplier<Item> TREPIED_TRANSFUZII = () -> Items.STRUCTURE_VOID;
    public static final Supplier<Item> PUNGA_SANGE = () -> Items.STRUCTURE_VOID;
}
