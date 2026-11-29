package ro.solarstudios.flowcity.bridge.cityservices;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Modelul de date al Serviciilor Primariei (fara Bukkit, ca sa fie testabil). */
public final class CityModel {
    private CityModel() {}

    /** Starea AFISATA a unui document. PENDING = exista cerere deschisa si inca nu e emis. */
    public enum Status { ACTIVE, EXPIRING, EXPIRED, SUSPENDED, REVOKED, PENDING }

    /** Starea memorata a documentului (EXPIRED/EXPIRING se deduc din data). */
    public enum Stored { ACTIVE, SUSPENDED, REVOKED }

    public enum Kind { NEW, RENEW, DUPLICATE }

    public enum AppState { PENDING_EXAM, PENDING_APPROVAL, APPROVED, REJECTED, CANCELLED }

    public enum Approval { AUTO, MANUAL }

    /** Definitia unui tip de document (din cityservices.yml). */
    public static final class Def {
        public String id;
        public String name;
        public String desc = "";
        public String issuer = "Primaria FlowCity";
        public String icon = "minecraft:paper";
        public String theme = "slate";
        public String code = "DOC";
        public double fee;
        public double renewFee;
        public double duplicateFee;
        public int validDays = 90;
        public int warnDays = 7;
        public int renewWindowDays = 14;
        public int theoryQuestions;
        public int theoryPassPct = 70;
        public int theorySeconds = 300;
        public boolean practical;
        public Approval approval = Approval.AUTO;
        public List<String> requires = new ArrayList<>();
        /** Permisul din PermitsModule (LuckPerms) care se acorda cat timp documentul e ACTIVE. Gol = niciunul. */
        public String permit = "";
        public int cooldownHours;
    }

    public static final class Hist {
        public long at;
        public String action;
        public String by;
        public String note;

        public Hist(long at, String action, String by, String note) {
            this.at = at;
            this.action = action;
            this.by = by == null ? "sistem" : by;
            this.note = note == null ? "" : note;
        }
    }

    public static final class License {
        public String id;
        public String serie;
        public UUID owner;
        public String ownerName;
        public String type;
        public long issued;
        public long expires;
        public Stored stored = Stored.ACTIVE;
        public String reason = "";
        public int renewals;
        public int duplicates;
        /** 0 = nimic trimis, 1 = "expira curand" trimis, 2 = "expirat" trimis. */
        public int notified;
        public List<Hist> history = new ArrayList<>();
    }

    public static final class Application {
        public String id;
        public UUID owner;
        public String ownerName;
        public String type;
        public Kind kind = Kind.NEW;
        public AppState state = AppState.PENDING_EXAM;
        public long created;
        public long updated;
        public double fee;
        public boolean theoryDone;
        public boolean practicalDone;
        public int theoryScore = -1;
        public String note = "";
        public String decidedBy = "";
        public String licenseId = "";
        /** Taxa s-a platit cu cardul (returnarea merge pe acelasi drum). */
        public boolean card;
    }

    public static final class Audit {
        public long at;
        public String by;
        public String action;
        public String target;
        public String reason;

        public Audit(long at, String by, String action, String target, String reason) {
            this.at = at;
            this.by = by;
            this.action = action;
            this.target = target;
            this.reason = reason == null ? "" : reason;
        }
    }
}
