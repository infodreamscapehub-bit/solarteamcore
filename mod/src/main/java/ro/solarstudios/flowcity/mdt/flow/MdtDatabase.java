package ro.solarstudios.flowcity.mdt.flow;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Modelele de date afisate de FlowMDT (completate pe client din MDT-ul FlowCity, vezi {@link ClientDatabase}). */
public final class MdtDatabase {
    private MdtDatabase() {}

    public static class Officer {
        public UUID uuid;
        public String username;
        public int rankNum;

        public Officer(UUID uuid, String username, int rankNum) {
            this.uuid = uuid;
            this.username = username;
            this.rankNum = rankNum;
        }
    }

    public static class RankConfig {
        public int rankNum;
        public String promoteCmd;
        public String demoteCmd;
        public String rankName;

        public RankConfig(int rankNum, String promoteCmd, String demoteCmd, String rankName) {
            this.rankNum = rankNum;
            this.promoteCmd = promoteCmd != null ? promoteCmd : "";
            this.demoteCmd = demoteCmd != null ? demoteCmd : "";
            this.rankName = rankName != null ? rankName : "";
        }
    }

    public static class BackupRequest {
        public String id;
        public String officerName;
        public int code;
        public double x;
        public double y;
        public double z;
        public int waypointId;
        public long timestamp;

        public BackupRequest(String id, String officerName, int code, double x, double y, double z, int waypointId) {
            this.id = id;
            this.officerName = officerName;
            this.code = code;
            this.x = x;
            this.y = y;
            this.z = z;
            this.waypointId = waypointId;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static class Citizen {
        public UUID uuid;
        public String username;
        public boolean wanted;
        public String warrantReason;
        public String warrantIssuerName = "";
        public UUID warrantIssuerUuid = null;
        public List<RecordEntry> records;
        public List<Fine> fines;
        public List<Vehicle> vehicles;
        public List<String> properties;
        /** Id-urile din baza FlowCity, in aceeasi ordine ca listele de mai sus. */
        public List<Long> recordIds = new ArrayList<Long>();
        public List<Long> fineIds = new ArrayList<Long>();
        public List<Long> vehicleIds = new ArrayList<Long>();
        public List<Long> propertyIds = new ArrayList<Long>();
        /** True cand avem si dosarul complet (nu doar numele din lista). */
        public boolean detailed;

        public Citizen(UUID uuid, String username) {
            this.uuid = uuid;
            this.username = username;
            this.wanted = false;
            this.warrantReason = "";
            this.warrantIssuerName = "";
            this.warrantIssuerUuid = null;
            this.records = new ArrayList<RecordEntry>();
            this.fines = new ArrayList<Fine>();
            this.vehicles = new ArrayList<Vehicle>();
            this.properties = new ArrayList<String>();
        }

        /*
         * WARNING - Removed try catching itself - possible behaviour change.
         */
        public Citizen copy() {
            Citizen c = new Citizen(this.uuid, this.username);
            c.wanted = this.wanted;
            c.warrantReason = this.warrantReason;
            c.warrantIssuerName = this.warrantIssuerName;
            c.warrantIssuerUuid = this.warrantIssuerUuid;
            Citizen citizen = this;
            synchronized (citizen) {
                if (this.records != null) {
                    c.records = new ArrayList<RecordEntry>(this.records);
                }
                if (this.fines != null) {
                    c.fines = new ArrayList<Fine>(this.fines);
                }
                if (this.vehicles != null) {
                    c.vehicles = new ArrayList<Vehicle>(this.vehicles);
                }
                if (this.properties != null) {
                    c.properties = new ArrayList<String>(this.properties);
                }
            }
            return c;
        }
    }

    public static class PatrolUnit {
        public String id;
        public String name;
        public String type;
        public String status;
        public List<String> memberNames;
        public List<UUID> memberUuids;

        public PatrolUnit(String id, String name, String type) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.status = "Available";
            this.memberNames = new ArrayList<String>();
            this.memberUuids = new ArrayList<UUID>();
        }

        /*
         * WARNING - Removed try catching itself - possible behaviour change.
         */
        public PatrolUnit copy() {
            PatrolUnit copy = new PatrolUnit(this.id, this.name, this.type);
            copy.status = this.status;
            PatrolUnit patrolUnit = this;
            synchronized (patrolUnit) {
                if (this.memberNames != null) {
                    copy.memberNames = new ArrayList<String>(this.memberNames);
                }
                if (this.memberUuids != null) {
                    copy.memberUuids = new ArrayList<UUID>(this.memberUuids);
                }
            }
            return copy;
        }
    }

    public static class RecordEntry {
        public String description;
        public String issuerName;
        public UUID issuerUuid;
        public String date;

        public RecordEntry(String description, String issuerName, UUID issuerUuid, String date) {
            this.description = description;
            this.issuerName = issuerName;
            this.issuerUuid = issuerUuid;
            this.date = date;
        }
    }

    public static class Fine {
        public int amount;
        public String reason;
        public String date;
        public boolean paid;
        public String issuerName;
        public UUID issuerUuid;

        public Fine(int amount, String reason, String date, String issuerName, UUID issuerUuid) {
            this.amount = amount;
            this.reason = reason;
            this.date = date;
            this.paid = false;
            this.issuerName = issuerName;
            this.issuerUuid = issuerUuid;
        }
    }

    public static class Vehicle {
        public String model;
        public String plate;
        public String status;

        public Vehicle(String model, String plate, String status) {
            this.model = model;
            this.plate = plate.toUpperCase().trim();
            this.status = status;
        }
    }
}
