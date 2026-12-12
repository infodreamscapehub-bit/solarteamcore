package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.Collections;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** EGK platea cu bancnote fizice; FlowCity nu are bancnote, deci plata cash la pompa e oprita (se plateste cu cardul). */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class MoneyHelper {
    private MoneyHelper() {}
    public static final Map<Integer, Item> LEI_VALUES = Collections.emptyMap();
    public static boolean takeSingleBill(Player p, Item bill) { return false; }
    public static Map<Item, Integer> breakdownAmount(double amount) { return Collections.emptyMap(); }
    public static boolean canPlayerFitMoney(Player p, Map<Item, Integer> m) { return false; }
    public static Map<Integer, Integer> getInventoryBills(Player p) { return Collections.emptyMap(); }
}
