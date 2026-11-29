package ro.solarstudios.flowcity.bridge.auto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Regulile de personalizare/upgrade: ce e permis pe un vehicul (dupa {@link VehCaps}), ce costa diferenta fata de starea curenta
 * si ce nivel are fiecare componenta. Nivelul motorului e treapta REALA din mod (iron=1, gold=2, diamond=3, netherite=4).
 */
public final class UpgradeRules {
    private UpgradeRules() {}

    public static final String[] ENGINE_ORDER = {"iron", "gold", "diamond", "netherite"};

    public interface Prices {
        double paint();

        double rim();

        double engine(String tier);

        double wheels(String type);

        double cosmetic(String slot, String model);

        double plate();
    }

    public static int engineLevel(String tier) {
        for (int i = 0; i < ENGINE_ORDER.length; i++) if (ENGINE_ORDER[i].equals(tier)) return i + 1;
        return 0;
    }

    public static final class Line {
        public final String kind;
        public final String label;
        public final double cost;
        public final boolean advanced;

        Line(String kind, String label, double cost, boolean advanced) {
            this.kind = kind;
            this.label = label;
            this.cost = cost;
            this.advanced = advanced;
        }
    }

    public static final class Result {
        public String error;
        public final List<Line> lines = new ArrayList<>();
        public double parts;
        public boolean advanced;

        public boolean empty() {
            return lines.isEmpty();
        }
    }

    /**
     * Valideaza dorinta fata de capabilitati si starea curenta si calculeaza costul pieselor. "advanced" = motor (cere mecanic
     * autorizat daca serverul o impune). Coborarea treptei motorului e permisa dar nu se ramburseaza (nu exista cumpara-vinde).
     */
    public static Result evaluate(VehCaps caps, VehCfg now, VehCfg want, Prices pr) {
        Result r = new Result();
        if (want.color >= 0 && want.color != now.color) {
            if (!caps.canPaint) return err(r, "Acest vehicul nu poate fi vopsit.");
            add(r, "paint", "Vopsea", pr.paint(), false);
        }
        if (want.rim >= 0 && want.rim != now.rim) {
            if (!caps.canWheels) return err(r, "Acest vehicul nu are jante personalizabile.");
            add(r, "rim", "Culoare jante", pr.rim(), false);
        }
        if (!want.wheels.isEmpty() && !want.wheels.equals(now.wheels)) {
            if (!caps.canWheels) return err(r, "Acest vehicul nu isi poate schimba rotile.");
            if (!caps.wheelTypes.contains(want.wheels)) return err(r, "Tip de roti indisponibil pe acest vehicul.");
            add(r, "wheels", "Roti " + want.wheels, pr.wheels(want.wheels), false);
        }
        if (!want.engine.isEmpty() && !want.engine.equals(now.engine)) {
            if (!caps.supportsEngineUpgrade()) return err(r, "Acest vehicul nu accepta upgrade de motor.");
            if (engineLevel(want.engine) == 0 || !caps.tiers.contains(want.engine)) return err(r, "Treapta de motor invalida.");
            int a = engineLevel(now.engine);
            int b = engineLevel(want.engine);
            double cost = b > a ? Math.max(0, pr.engine(want.engine) - (a > 0 ? pr.engine(now.engine) : 0)) : 0;
            add(r, "engine", "Motor nivel " + b, cost, true);
        }
        for (Map.Entry<String, String> e : want.cosm.entrySet()) {
            String slot = e.getKey();
            String model = e.getValue();
            String cur = now.cosm.containsKey(slot) ? now.cosm.get(slot) : "";
            if (model.equals(cur)) continue;
            List<String> valid = caps.cosmetics.get(slot);
            if (valid == null) return err(r, "Acest vehicul nu are accesoriul " + slot + ".");
            if (!model.isEmpty() && !valid.contains(model)) return err(r, "Model de accesoriu invalid.");
            add(r, "cosm:" + slot, "Accesoriu " + slot.substring(slot.indexOf(':') + 1), model.isEmpty() ? 0 : pr.cosmetic(slot, model), false);
        }
        if (!want.plate.isEmpty() && !want.plate.equals(now.plate)) {
            if (!AutoRules.validPlate(want.plate)) return err(r, "Numar de inmatriculare invalid (format: FC-12-ABC).");
            add(r, "plate", "Numar personalizat " + want.plate, pr.plate(), false);
        }
        r.parts = AutoRules.round(r.parts);
        return r;
    }

    private static Result err(Result r, String msg) {
        r.error = msg;
        return r;
    }

    private static void add(Result r, String kind, String label, double cost, boolean advanced) {
        double c = AutoRules.round(Math.max(0, cost));
        r.lines.add(new Line(kind, label, c, advanced));
        r.parts += c;
        r.advanced |= advanced;
    }

    // ------------------------------------------------------------------ factura de atelier

    public static final class Invoice {
        public double parts;
        public double labour;
        public double tax;
        public double total;
    }

    public static Invoice invoice(double parts, double labour, double taxPct) {
        Invoice i = new Invoice();
        i.parts = AutoRules.round(parts);
        i.labour = AutoRules.round(Math.max(0, labour));
        double pct = Math.max(0, Math.min(100, taxPct));
        i.tax = AutoRules.round((i.parts + i.labour) * pct / 100.0);
        i.total = AutoRules.round(i.parts + i.labour + i.tax);
        return i;
    }

    /** Manopera: un procent din piese + un fix per linie de lucru (configurabil). */
    public static double labour(Result r, double perLine, double pctOfParts) {
        if (r == null || r.lines.isEmpty()) return 0;
        return AutoRules.round(r.lines.size() * Math.max(0, perLine) + r.parts * Math.max(0, pctOfParts) / 100.0);
    }
}
