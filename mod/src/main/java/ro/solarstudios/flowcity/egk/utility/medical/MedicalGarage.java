package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.compat.ActiveVehicleTracker;
import ro.solarstudios.flowcity.fvehicle.compat.FactionGarageManager;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.fvehicle.compat.VehicleData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalFleet;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalOperations;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;

public final class MedicalGarage {
    private static final String FACTION = "medic";

    static List<VehicleData> vehicles() {
        return FactionGarageManager.getFactionVehicles((String)FACTION);
    }

    public static boolean canEnroll(ServerPlayer p, Entity vehicle) {
        AmbulanceEntity van;
        return p.hasPermissions(2) && vehicle instanceof AmbulanceEntity && (van = (AmbulanceEntity)vehicle).isAlive() && van.getControllingPassenger() == p && van.getPassengers().size() == 1 && !van.isAdminLocked() && !GarageManager.isVehiclePendingDespawn((Entity)van) && !van.getPersistentData().hasUUID("GarageOwner") && !van.getPersistentData().hasUUID("GarageId") && ActiveVehicleTracker.getVehicle((UUID)van.getUUID()) == null && (double)Math.abs(van.getSpeed()) < 0.05 && van.getDeltaMovement().horizontalDistanceSqr() < 0.0025 && !MedicalTransport.storesPatient(van) && !MedicalFleet.inUse(p.server, van.getUUID()) && MedicalGarage.vehicles().stream().noneMatch(data -> van.getUUID().equals(data.getEntityUUID()));
    }

    static void view(ServerPlayer p, MedicalService.Session s, MedicalPackets.View v) {
        List<VehicleData> vehicles = MedicalGarage.vehicles();
        v.fleetSize = vehicles.size();
        v.title = "Flota medicala";
        MedicalOperations.page(s, v, vehicles, data -> v.row("vehicle/" + String.valueOf(data.getGarageId()), data.getPlate()));
        Entity mounted = p.getVehicle();
        if (MedicalGarage.canEnroll(p, mounted)) {
            v.button("enroll/" + String.valueOf(mounted.getUUID()), "Inscrie ambulanta condusa");
        }
        if (vehicles.isEmpty()) {
            v.lines.add("Flota nu are vehicule.");
            if (p.hasPermissions(2)) {
                v.lines.add("Pentru inscriere, urca la volanul unei ambulante libere.");
            }
            return;
        }
        VehicleData data2 = vehicles.stream().filter(d -> d.getGarageId().equals(s.vehicle)).findFirst().orElse(null);
        if (data2 == null) {
            v.lines.add("Selecteaza un vehicul dupa numarul de inmatriculare.");
            return;
        }
        UUID id = data2.getGarageId();
        v.selected = "vehicle/" + String.valueOf(id);
        v.title = data2.getPlate();
        v.lines.add(data2.getCustomName());
        v.lines.add(data2.isStored() ? "In garaj" : "Pe teren");
        if (MedicalService.medicalMember(p) && MedicalService.working(p, MedicalRoster.Right.TRANSPORT)) {
            if (data2.isStored()) {
                v.button("deploy/" + String.valueOf(id), "Scoate din garaj");
            } else if (MedicalGarage.canPark(p, data2)) {
                v.button("park/" + String.valueOf(id), "Depoziteaza");
            } else {
                v.lines.add("Pentru depozitare, coboara langa ambulanta goala si incarca targa.");
            }
            if (!data2.isStored()) {
                v.button((data2.isLocked() ? "unlock/" : "lock/") + String.valueOf(id), data2.isLocked() ? "Descuie" : "Incuie");
            }
        }
        if (p.hasPermissions(2) && data2.isStored() && !MedicalFleet.inUse(p.server, data2.getEntityUUID())) {
            MedicalOperations.removeButton(s, v, "retire/" + String.valueOf(id), "Retrage din flota");
        }
    }

    static void action(ServerPlayer p, MedicalService.Session s, String key) {
        String[] parts = key.split("/");
        UUID id = UUID.fromString(parts[1]);
        if (parts[0].equals("enroll")) {
            Entity vehicle = p.getVehicle();
            if (!MedicalGarage.canEnroll(p, vehicle) || !vehicle.getUUID().equals(id)) {
                throw new IllegalArgumentException();
            }
            FactionGarageManager.enrollVehicle((Entity)vehicle, (ResourceLocation)ForgeRegistries.ENTITY_TYPES.getKey(vehicle.getType()), (String)FACTION, (String)"");
            MedicalGarage.sync(p);
            return;
        }
        VehicleData data = MedicalGarage.vehicles().stream().filter(d -> d.getGarageId().equals(id)).findFirst().orElseThrow(IllegalArgumentException::new);
        if (parts[0].equals("vehicle")) {
            s.vehicle = id;
            s.pendingRemoval = "";
            return;
        }
        if (!id.equals(s.vehicle)) {
            throw new IllegalArgumentException();
        }
        if (parts[0].equals("retire")) {
            if (!p.hasPermissions(2) || !data.isStored() || MedicalFleet.inUse(p.server, data.getEntityUUID())) {
                throw new IllegalArgumentException();
            }
            if (MedicalOperations.confirm(s, key) && FactionGarageManager.removeFactionVehicle((String)FACTION, (UUID)id)) {
                s.vehicle = null;
                MedicalGarage.sync(p);
            }
            return;
        }
        if (!MedicalService.medicalMember(p) || !MedicalService.working(p, MedicalRoster.Right.TRANSPORT)) {
            throw new IllegalArgumentException();
        }
        switch (parts[0]) {
            case "deploy": {
                GarageManager.spawnVehicle((ServerPlayer)p, (UUID)p.getUUID(), (UUID)id, (String)FACTION);
                break;
            }
            case "park": {
                if (!MedicalGarage.canPark(p, data)) {
                    throw new IllegalArgumentException();
                }
                GarageManager.storeVehicle((ServerPlayer)p, (UUID)p.getUUID(), (UUID)id, (String)FACTION);
                break;
            }
            case "lock": 
            case "unlock": {
                if (data.isStored() || data.isLocked() != parts[0].equals("unlock")) {
                    throw new IllegalArgumentException();
                }
                GarageManager.toggleVehicleLock((UUID)p.getUUID(), (UUID)id, (String)FACTION, (ServerPlayer)p);
                break;
            }
            default: {
                throw new IllegalArgumentException();
            }
        }
    }

    private static boolean canPark(ServerPlayer p, VehicleData data) {
        AmbulanceEntity van;
        Entity entity;
        return !data.isStored() && data.getEntityUUID() != null && (entity = p.serverLevel().getEntity(data.getEntityUUID())) instanceof AmbulanceEntity && p.distanceToSqr((Entity)(van = (AmbulanceEntity)entity)) <= 144.0 && van.getPassengers().isEmpty() && !MedicalTransport.storesPatient(van) && !MedicalFleet.inUse(p.server, van.getUUID());
    }

    private static void sync(ServerPlayer p) {
        p.server.getPlayerList().getPlayers().forEach(GarageManager::syncFactionGarages);
    }
}
