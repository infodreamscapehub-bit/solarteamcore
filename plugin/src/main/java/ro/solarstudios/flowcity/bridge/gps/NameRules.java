package ro.solarstudios.flowcity.bridge.gps;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tabelul „cuvant din nume -> categorie" folosit la importul de waypoint-uri si la sugestia din ADMIN EDIT.
 * Fiecare regula e un text {@code cuvant=ID_CATEGORIE} (ID din catalogul GPS, ex. {@code hotel=HOTEL}).
 * Regulile din {@code gps.yml} (cheia {@code import-rules}) se verifica primele, apoi cele implicite de mai jos.
 * Un cuvant simplu se potriveste cu inceputul oricarui cuvant din nume ({@code bloc} prinde „Blocuri RO");
 * un cuvant cu spatiu se potriveste oriunde in nume. Prima regula care se potriveste castiga.
 */
final class NameRules {
    /** Regulile implicite; ordinea conteaza (garaj inainte de gara, supermarket inainte de market). */
    static final String[] DEFAULTS = {
        "spital=SPITAL", "ambulanta=AMBULANTA", "politi=POLITIE", "pompieri=POMPIERI", "primarie=PRIMARIE",
        "tribunal=TRIBUNAL", "inchisoare=INCHISOARE", "ambasada=AMBASADA", "armata=ARMATA",
        "banca=BANCA", "bank=BANCA", "atm=ATM", "posta=POSTA",
        "benzinar=BENZINARIE", "pompa=BENZINARIE", "incarcare=INCARCARE_EV",
        "dealer=DEALERSHIP", "mecanic=MECANIC", "vulcaniz=ANVELOPE", "service=SERVICE", "spalatorie=SPALATORIE",
        "parcare=PARCARE", "parking=PARCARE", "garaj=GARAJ",
        "aeroport=AEROPORT", "heliport=HELIPORT", "gara=GARA", "autobuz=AUTOBUZ", "metro=METROU", "taxi=TAXI",
        "feribot=FERIBOT", "port=DOCURI",
        "kfc=FASTFOOD", "mcdonald=FASTFOOD", "burger=FASTFOOD", "restaurant=RESTAURANT", "cafenea=CAFENEA", "cafe=CAFENEA",
        "pizza=PIZZERIE", "bar=BAR", "club=CLUB", "kebab=KEBAB", "shaorma=KEBAB",
        "supermarket=SUPERMARKET", "market=SUPERMARKET", "ikea=MOBILA", "mobila=MOBILA", "petshop=PETSHOP",
        "pet shop=PETSHOP", "farmacie=FARMACIE", "haine=HAINE", "istyle=ELECTRONICE", "electronice=ELECTRONICE",
        "magazin=MAGAZIN", "shop=MAGAZIN", "depozit=DEPOZIT_MARFA",
        "hotel=HOTEL", "motel=MOTEL", "cazino=CAZINO", "parc=PARC", "scoala=SCOALA", "stadion=STADION",
        "office=BIROURI", "birou=BIROURI",
        "bloc=APARTAMENT", "apartament=APARTAMENT", "penthouse=APARTAMENT", "penhouse=APARTAMENT",
        "vila=VILA", "casa=CASA", "case=CASA", "conac=VILA",
    };

    private final List<String[]> rules = new ArrayList<>();

    /** Regulile proprii (din gps.yml) primele, apoi cele implicite. Liniile gresite se ignora. */
    static NameRules of(List<String> custom) {
        NameRules r = new NameRules();
        if (custom != null) for (String s : custom) r.add(s);
        for (String s : DEFAULTS) r.add(s);
        return r;
    }

    private void add(String line) {
        if (line == null) return;
        int eq = line.lastIndexOf('=');
        if (eq <= 0 || eq >= line.length() - 1) return;
        String kw = fold(line.substring(0, eq));
        String id = line.substring(eq + 1).trim().toUpperCase(Locale.ROOT);
        if (kw.isEmpty() || id.isEmpty() || id.length() > 40) return;
        rules.add(new String[] {kw, id});
    }

    /** Textul rezultat: regulile in ordinea in care se aplica (se trimite adminilor ca sugestie in ADMIN EDIT). */
    List<String> lines() {
        List<String> out = new ArrayList<>();
        for (String[] r : rules) out.add(r[0] + "=" + r[1]);
        return out;
    }

    /** ID-ul categoriei potrivite sau {@code ""} daca nicio regula nu se potriveste. */
    String match(String name) {
        String n = fold(name);
        if (n.isEmpty()) return "";
        String[] tokens = n.split("[^a-z0-9]+");
        for (String[] r : rules) {
            if (r[0].indexOf(' ') >= 0) {
                if (n.contains(r[0])) return r[1];
                continue;
            }
            for (String t : tokens) if (t.startsWith(r[0])) return r[1];
        }
        return "";
    }

    /** Litere mici, fara diacritice si fara literele „small caps" din numele de pe unele servere. */
    static String fold(String s) {
        return WaypointImport.normalize(s == null ? "" : s).toLowerCase(Locale.ROOT).trim();
    }
}
