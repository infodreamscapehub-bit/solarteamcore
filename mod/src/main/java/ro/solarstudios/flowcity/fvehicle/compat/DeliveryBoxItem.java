package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.item.Item;

/** Cutia de livrare EGK (nu exista in FlowCity). */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public abstract class DeliveryBoxItem extends Item {
    private DeliveryBoxItem(Item.Properties p) { super(p); }
}
