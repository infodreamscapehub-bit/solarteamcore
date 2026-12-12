package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.level.block.Block;

/** Usa glisanta EGK (nu exista in FlowCity). */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public abstract class SupermarketSlidingDoorBlock extends Block {
    private SupermarketSlidingDoorBlock(Block.Properties p) { super(p); }
}
