package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;

/**
 * Legatura ambulanta (fVehicle) -> sistemul medical EGK din FlowCityCore. fVehicle nu are voie sa depinda de
 * FlowCityCore, asa ca FlowCityCore completeaza aceste carlige la pornire (EMedical.init). Fara FlowCityCore raman inactive.
 */
public final class MedicalHooks {
    public static volatile Predicate<Player> downed = p -> p.getPersistentData().getBoolean("eutility.is_downed");
    public static volatile Predicate<Player> handcuffed = p -> p.getTags().contains("flowcity.handcuffed") || p.getPersistentData().getBoolean("eutility.is_handcuffed");
    public static volatile BiPredicate<ServerPlayer, String> working = (p, right) -> Perms.hasRawPermission(p, "flowcity.vehicle.medic");
    public static volatile Consumer<Entity> fleetObserve = e -> {};
    public static volatile BiPredicate<ServerPlayer, AmbulanceEntity> atRear = (p, a) -> false;
    public static volatile BiPredicate<ServerPlayer, AmbulanceEntity> extract = (p, a) -> false;
    public static volatile BiPredicate<ServerPlayer, AmbulanceEntity> dock = (p, a) -> false;
    public static volatile Predicate<UUID> clientDowned = u -> false;

    private MedicalHooks() {}
}
