package ro.solarstudios.flowcity.mdt.flow;

import java.util.UUID;

/**
 * Cererile din FlowMDT (interfata preluata din EGK). Nu sunt pachete de retea adevarate: {@link ModMessages}
 * le traduce in actiunile modulului MDT FlowCity (plugin), care tine datele, amenzile din banca etc.
 */
public final class Packets {
    private Packets() {}

    public static final class ServerboundAddFinePacket {
        final UUID target; final int amount; final String reason;
        public ServerboundAddFinePacket(UUID target, int amount, String reason, String date) { this.target = target; this.amount = amount; this.reason = reason; }
    }
    public static final class ServerboundAddPropertyPacket {
        final UUID target; final String address;
        public ServerboundAddPropertyPacket(UUID target, String address) { this.target = target; this.address = address; }
    }
    public static final class ServerboundAddRecordPacket {
        final UUID target; final String record;
        public ServerboundAddRecordPacket(UUID target, String record) { this.target = target; this.record = record; }
    }
    public static final class ServerboundAddVehiclePacket {
        final UUID target; final String model; final String plate;
        public ServerboundAddVehiclePacket(UUID target, String model, String plate) { this.target = target; this.model = model; this.plate = plate; }
    }
    public static final class ServerboundCreateUnitPacket {
        final String name; final String type;
        public ServerboundCreateUnitPacket(String name, String type) { this.name = name; this.type = type; }
    }
    public static final class ServerboundDeleteFinePacket {
        final UUID target; final int index;
        public ServerboundDeleteFinePacket(UUID target, int index) { this.target = target; this.index = index; }
    }
    public static final class ServerboundDeletePropertyPacket {
        final UUID target; final int index;
        public ServerboundDeletePropertyPacket(UUID target, int index) { this.target = target; this.index = index; }
    }
    public static final class ServerboundDeleteRecordPacket {
        final UUID target; final int index;
        public ServerboundDeleteRecordPacket(UUID target, int index) { this.target = target; this.index = index; }
    }
    public static final class ServerboundDeleteVehiclePacket {
        final UUID target; final int index;
        public ServerboundDeleteVehiclePacket(UUID target, int index) { this.target = target; this.index = index; }
    }
    public static final class ServerboundFireOfficerPacket {
        final UUID target;
        public ServerboundFireOfficerPacket(UUID target) { this.target = target; }
    }
    public static final class ServerboundJoinUnitPacket {
        final String unitId;
        public ServerboundJoinUnitPacket(String unitId) { this.unitId = unitId; }
    }
    public static final class ServerboundLeaveUnitPacket {
        public ServerboundLeaveUnitPacket() {}
    }
    public static final class ServerboundPayFinePacket {
        final UUID target; final int index;
        public ServerboundPayFinePacket(UUID target, int index) { this.target = target; this.index = index; }
    }
    public static final class ServerboundRequestBackupPacket {
        final int code;
        public ServerboundRequestBackupPacket(int code) { this.code = code; }
    }
    public static final class ServerboundResolveBackupPacket {
        final String id;
        public ServerboundResolveBackupPacket(String id) { this.id = id; }
    }
    public static final class ServerboundSaveRankConfigsPacket {
        final int rank; final String up; final String down; final String name;
        public ServerboundSaveRankConfigsPacket(int rank, String up, String down, String name) { this.rank = rank; this.up = up; this.down = down; this.name = name; }
    }
    public static final class ServerboundSetOfficerRankPacket {
        final UUID target; final int rank; final String name;
        public ServerboundSetOfficerRankPacket(UUID target, int rank) { this(target, rank, null); }
        /** Ofiter nou, cautat dupa nume (nu trebuie sa fie in lista incarcata in MDT). */
        public ServerboundSetOfficerRankPacket(UUID target, int rank, String name) { this.target = target; this.rank = rank; this.name = name; }
    }
    public static final class ServerboundSetUnitStatusPacket {
        final String status;
        public ServerboundSetUnitStatusPacket(String status) { this.status = status; }
    }
    public static final class ServerboundSetVehicleStatusPacket {
        final UUID target; final String plate; final String status;
        public ServerboundSetVehicleStatusPacket(UUID target, String plate, String status) { this.target = target; this.plate = plate; this.status = status; }
    }
    public static final class ServerboundToggleWantedPacket {
        final UUID target; final boolean wanted; final String reason;
        public ServerboundToggleWantedPacket(UUID target, boolean wanted, String reason) { this.target = target; this.wanted = wanted; this.reason = reason; }
    }
    public static final class ServerboundTriggerPanicPacket {
        public ServerboundTriggerPanicPacket() {}
    }
}
