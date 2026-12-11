package ro.solarstudios.flowcity.mdt.flow;

import java.util.UUID;
import ro.solarstudios.flowcity.mdt.MdtClient;
import ro.solarstudios.flowcity.mdt.flow.Packets.*;

/** Traduce cererile FlowMDT in actiunile modulului MDT FlowCity (indexuri -> id-urile din baza de date). */
public final class ModMessages {
    private ModMessages() {}

    private static long id(java.util.List<Long> ids, int index) {
        return ids != null && index >= 0 && index < ids.size() ? ids.get(index) : -1L;
    }

    private static MdtDatabase.Citizen c(UUID u) {
        return ClientDatabase.getCitizens().get(u);
    }

    public static void sendToServer(Object m) {
        if (m instanceof ServerboundAddFinePacket p) {
            MdtClient.act("fine_add", "u", p.target.toString(), "amount", p.amount, "reason", p.reason);
        } else if (m instanceof ServerboundAddPropertyPacket p) {
            MdtClient.act("prop_add", "u", p.target.toString(), "addr", p.address);
        } else if (m instanceof ServerboundAddRecordPacket p) {
            MdtClient.act("record_add", "u", p.target.toString(), "text", p.record);
        } else if (m instanceof ServerboundAddVehiclePacket p) {
            MdtClient.act("veh_add", "u", p.target.toString(), "model", p.model, "plate", p.plate);
        } else if (m instanceof ServerboundCreateUnitPacket p) {
            MdtClient.act("unit_create", "name", p.name, "type", p.type);
        } else if (m instanceof ServerboundDeleteFinePacket p) {
            MdtDatabase.Citizen ct = c(p.target);
            if (ct != null) MdtClient.act("fine_del", "u", p.target.toString(), "id", id(ct.fineIds, p.index));
        } else if (m instanceof ServerboundDeletePropertyPacket p) {
            MdtDatabase.Citizen ct = c(p.target);
            if (ct != null) MdtClient.act("prop_del", "u", p.target.toString(), "id", id(ct.propertyIds, p.index));
        } else if (m instanceof ServerboundDeleteRecordPacket p) {
            MdtDatabase.Citizen ct = c(p.target);
            if (ct != null) MdtClient.act("record_del", "u", p.target.toString(), "id", id(ct.recordIds, p.index));
        } else if (m instanceof ServerboundDeleteVehiclePacket p) {
            MdtDatabase.Citizen ct = c(p.target);
            if (ct != null) MdtClient.act("veh_del", "u", p.target.toString(), "id", id(ct.vehicleIds, p.index));
        } else if (m instanceof ServerboundFireOfficerPacket p) {
            MdtClient.act("officer_fire", "u", p.target.toString());
        } else if (m instanceof ServerboundJoinUnitPacket p) {
            MdtClient.act("unit_join", "id", p.unitId);
        } else if (m instanceof ServerboundLeaveUnitPacket) {
            MdtClient.act("unit_leave");
        } else if (m instanceof ServerboundPayFinePacket p) {
            // marcata platita de ofiter (fara retragere din banca); plata reala o face cetateanul din telefon / banca
            MdtDatabase.Citizen ct = c(p.target);
            if (ct != null) MdtClient.act("fine_pay", "u", p.target.toString(), "id", id(ct.fineIds, p.index), "charge", false);
        } else if (m instanceof ServerboundRequestBackupPacket p) {
            MdtClient.act("backup", "code", p.code);
        } else if (m instanceof ServerboundResolveBackupPacket p) {
            MdtClient.act("backup_resolve", "id", p.id);
        } else if (m instanceof ServerboundSaveRankConfigsPacket p) {
            MdtClient.act("rank_save", "rank", p.rank, "name", p.name, "up", p.up, "down", p.down);
        } else if (m instanceof ServerboundSetOfficerRankPacket p) {
            if (p.target != null && ClientDatabase.getOfficers().containsKey(p.target)) {
                MdtClient.act("officer_set", "u", p.target.toString(), "rank", p.rank);
            } else if (p.name != null && !p.name.isEmpty()) {
                MdtClient.act("officer_add", "name", p.name, "rank", p.rank);
            } else if (p.target != null) {
                MdtDatabase.Citizen ct = c(p.target);
                if (ct != null) MdtClient.act("officer_add", "name", ct.username, "rank", p.rank);
            }
        } else if (m instanceof ServerboundSetUnitStatusPacket p) {
            MdtClient.act("unit_status", "status", p.status);
        } else if (m instanceof ServerboundSetVehicleStatusPacket p) {
            MdtDatabase.Citizen ct = c(p.target);
            if (ct == null) return;
            for (int i = 0; i < ct.vehicles.size(); i++) {
                if (ct.vehicles.get(i).plate.equalsIgnoreCase(p.plate.trim())) {
                    MdtClient.act("veh_status", "u", p.target.toString(), "id", id(ct.vehicleIds, i));
                    return;
                }
            }
        } else if (m instanceof ServerboundToggleWantedPacket p) {
            MdtClient.act("wanted", "u", p.target.toString(), "on", p.wanted, "reason", p.reason == null ? "" : p.reason);
        } else if (m instanceof ServerboundTriggerPanicPacket) {
            MdtClient.act("panic");
        }
    }
}
