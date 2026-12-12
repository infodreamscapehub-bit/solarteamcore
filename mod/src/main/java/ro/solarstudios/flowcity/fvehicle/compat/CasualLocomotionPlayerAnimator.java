package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** In EGK indoia cotul/genunchiul (bendylib); aici bratele raman drepte. */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class CasualLocomotionPlayerAnimator {
    private CasualLocomotionPlayerAnimator() {}
    public static void applyLimbBend(ModelPart part, float axis, float angle) {}
    public static void resetAllLimbBends(PlayerModel<?> model) {}
    public static float getActiveArmElbowBend(LivingEntity e, HumanoidArm arm) { return 0; }
    public static boolean isHoldingWeapon(Player p) { return false; }
    public static boolean isWeaponStack(ItemStack s) { return false; }
}
