package ro.solarstudios.flowcity.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** Datele Serviciilor Primariei pe client. Vin de la server (singura sursa de adevar); clientul doar le afiseaza. */
public final class CityState {
    private CityState() {}

    public static final class Hist {
        public long at;
        public String action = "";
        public String by = "";
        public String note = "";
    }

    public static final class Type {
        public String id = "";
        public String name = "";
        public String desc = "";
        public String issuer = "";
        public String icon = "";
        public String theme = "slate";
        public double fee;
        public double renewFee;
        public double dupFee;
        public int validDays;
        public int renewWindow;
        public int theoryQ;
        public int passPct;
        public boolean practical;
        public boolean manual;
        public boolean canEdit;
        public final List<String> requires = new ArrayList<>();
        public final List<String> missing = new ArrayList<>();
    }

    public static final class Doc {
        public String id = "";
        public String serie = "";
        public String type = "";
        public String name = "";
        public String issuer = "";
        public String theme = "slate";
        public String owner = "";
        public String status = "ACTIVE";
        public long issued;
        public long expires;
        public int daysLeft;
        public int renewals;
        public int duplicates;
        public String reason = "";
        public final List<Hist> history = new ArrayList<>();
    }

    public static final class App {
        public String id = "";
        public String type = "";
        public String typeName = "";
        public String kind = "NEW";
        public String state = "";
        public String owner = "";
        public double fee;
        public boolean theoryNeeded;
        public boolean theoryDone;
        public int theoryScore = -1;
        public boolean practicalNeeded;
        public boolean practicalDone;
        public boolean routeAvailable;
        public String note = "";
        public long created;
    }

    public static final class Audit {
        public long at;
        public String by = "";
        public String action = "";
        public String target = "";
        public String reason = "";
    }

    // ------------------------------------------------------------------ cont jucator
    public static final List<Type> types = new ArrayList<>();
    public static final List<Doc> docs = new ArrayList<>();
    public static final List<App> apps = new ArrayList<>();
    public static double cash;
    public static double bank;
    public static boolean card;
    public static boolean buletin;
    public static boolean loaded;
    public static long stamp;

    // ------------------------------------------------------------------ mesaje / examen / traseu
    public static String msg = "";
    public static boolean msgOk;
    public static long msgAt;
    public static JsonObject exam;
    public static JsonObject examResult;
    public static JsonObject route;

    // ------------------------------------------------------------------ verificare (MDT / FAdmin)
    public static final List<Doc> verify = new ArrayList<>();
    public static String verifyQ = "";
    public static long verifyAt;

    // ------------------------------------------------------------------ admin
    public static boolean admLoaded;
    public static boolean admFull;
    public static final List<App> admApps = new ArrayList<>();
    public static final List<Doc> admDocs = new ArrayList<>();
    public static final List<Type> admTypes = new ArrayList<>();
    public static final List<Audit> admAudit = new ArrayList<>();

    public static void applyState(JsonObject d) {
        types.clear();
        docs.clear();
        apps.clear();
        for (JsonElement e : arr(d, "types")) types.add(type(e.getAsJsonObject()));
        for (JsonElement e : arr(d, "docs")) docs.add(doc(e.getAsJsonObject()));
        for (JsonElement e : arr(d, "apps")) apps.add(app(e.getAsJsonObject()));
        cash = num(d, "cash");
        bank = num(d, "bank");
        card = bool(d, "card");
        buletin = bool(d, "buletin");
        loaded = true;
        stamp = System.currentTimeMillis();
    }

    public static void applyVerify(JsonObject d) {
        verify.clear();
        for (JsonElement e : arr(d, "results")) verify.add(doc(e.getAsJsonObject()));
        verifyQ = str(d, "q");
        verifyAt = System.currentTimeMillis();
    }

    public static void applyAdmin(JsonObject d) {
        admApps.clear();
        admDocs.clear();
        admTypes.clear();
        admAudit.clear();
        admFull = bool(d, "admin");
        for (JsonElement e : arr(d, "apps")) admApps.add(app(e.getAsJsonObject()));
        for (JsonElement e : arr(d, "docs")) admDocs.add(doc(e.getAsJsonObject()));
        for (JsonElement e : arr(d, "types")) admTypes.add(type(e.getAsJsonObject()));
        for (JsonElement e : arr(d, "audit")) {
            JsonObject o = e.getAsJsonObject();
            Audit a = new Audit();
            a.at = lng(o, "at");
            a.by = str(o, "by");
            a.action = str(o, "action");
            a.target = str(o, "target");
            a.reason = str(o, "reason");
            admAudit.add(a);
        }
        admLoaded = true;
    }

    public static void message(boolean ok, String m) {
        msg = m;
        msgOk = ok;
        msgAt = System.currentTimeMillis();
    }

    public static Doc docOfType(String type) {
        Doc best = null;
        for (Doc d : docs) if (d.type.equals(type) && (best == null || d.issued > best.issued)) best = d;
        return best;
    }

    public static App openApp(String type) {
        for (App a : apps) {
            if (a.type.equals(type) && ("PENDING_EXAM".equals(a.state) || "PENDING_APPROVAL".equals(a.state))) return a;
        }
        return null;
    }

    // ------------------------------------------------------------------ parsare

    private static Type type(JsonObject o) {
        Type t = new Type();
        t.id = str(o, "id");
        t.name = str(o, "name");
        t.desc = str(o, "desc");
        t.issuer = str(o, "issuer");
        t.icon = str(o, "icon");
        t.theme = str(o, "theme");
        t.fee = num(o, "fee");
        t.renewFee = num(o, "renewFee");
        t.dupFee = num(o, "duplicateFee");
        t.validDays = (int) num(o, "validDays");
        t.renewWindow = (int) num(o, "renewWindowDays");
        t.theoryQ = (int) num(o, "theoryQuestions");
        t.passPct = (int) num(o, "theoryPassPct");
        t.practical = bool(o, "practical");
        t.manual = "MANUAL".equals(str(o, "approval"));
        t.canEdit = bool(o, "canEdit");
        for (JsonElement e : arr(o, "requires")) t.requires.add(e.getAsString());
        for (JsonElement e : arr(o, "missing")) t.missing.add(e.getAsString());
        return t;
    }

    public static Doc doc(JsonObject o) {
        Doc d = new Doc();
        d.id = str(o, "id");
        d.serie = str(o, "serie");
        d.type = str(o, "type");
        d.name = str(o, "name");
        d.issuer = str(o, "issuer");
        d.theme = str(o, "theme");
        d.owner = str(o, "owner");
        d.status = str(o, "status");
        d.issued = lng(o, "issued");
        d.expires = lng(o, "expires");
        d.daysLeft = (int) num(o, "daysLeft");
        d.renewals = (int) num(o, "renewals");
        d.duplicates = (int) num(o, "duplicates");
        d.reason = str(o, "reason");
        for (JsonElement e : arr(o, "history")) {
            JsonObject h = e.getAsJsonObject();
            Hist x = new Hist();
            x.at = lng(h, "at");
            x.action = str(h, "action");
            x.by = str(h, "by");
            x.note = str(h, "note");
            d.history.add(x);
        }
        return d;
    }

    private static App app(JsonObject o) {
        App a = new App();
        a.id = str(o, "id");
        a.type = str(o, "type");
        a.typeName = str(o, "typeName");
        a.kind = str(o, "kind");
        a.state = str(o, "state");
        a.owner = str(o, "owner");
        a.fee = num(o, "fee");
        a.theoryNeeded = bool(o, "theoryNeeded");
        a.theoryDone = bool(o, "theoryDone");
        a.theoryScore = (int) num(o, "theoryScore");
        a.practicalNeeded = bool(o, "practicalNeeded");
        a.practicalDone = bool(o, "practicalDone");
        a.routeAvailable = bool(o, "routeAvailable");
        a.note = str(o, "note");
        a.created = lng(o, "created");
        return a;
    }

    private static JsonArray arr(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    static double num(JsonObject o, String k) {
        try {
            JsonElement e = o.get(k);
            return e != null && e.isJsonPrimitive() ? e.getAsDouble() : 0;
        } catch (RuntimeException ex) {
            return 0;
        }
    }

    static long lng(JsonObject o, String k) {
        return (long) num(o, k);
    }

    static boolean bool(JsonObject o, String k) {
        JsonElement e = o.get(k);
        try {
            return e != null && e.isJsonPrimitive() && e.getAsBoolean();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    // ------------------------------------------------------------------ prezentare comuna

    public static int statusColor(String s) {
        switch (s) {
            case "ACTIVE": return 0xFF22C55E;
            case "EXPIRING": return 0xFFF59E0B;
            case "SUSPENDED": return 0xFFFB923C;
            case "REVOKED": return 0xFFEF4444;
            case "EXPIRED": return 0xFFEF4444;
            default: return 0xFF38BDF8;
        }
    }

    public static String statusLabel(String s) {
        switch (s) {
            case "ACTIVE": return "ACTIV";
            case "EXPIRING": return "EXPIRĂ CURÂND";
            case "EXPIRED": return "EXPIRAT";
            case "SUSPENDED": return "SUSPENDAT";
            case "REVOKED": return "REVOCAT";
            default: return "ÎN AȘTEPTARE";
        }
    }

    public static boolean valid(Doc d) {
        return "ACTIVE".equals(d.status) || "EXPIRING".equals(d.status);
    }

    public static String actionLabel(String a) {
        switch (a) {
            case "issued": return "Emis";
            case "renewed": return "Reînnoit";
            case "duplicate": return "Duplicat";
            case "suspended": return "Suspendat";
            case "revoked": return "Revocat";
            case "reinstated": return "Reactivat";
            default: return a;
        }
    }

    public static int theme(String t) {
        switch (t) {
            case "blue": return 0xFF3B82F6;
            case "green": return 0xFF22C55E;
            case "amber": return 0xFFF59E0B;
            case "red": return 0xFFEF4444;
            case "violet": return 0xFF8B5CF6;
            case "teal": return 0xFF14B8A6;
            default: return 0xFF64748B;
        }
    }
}
