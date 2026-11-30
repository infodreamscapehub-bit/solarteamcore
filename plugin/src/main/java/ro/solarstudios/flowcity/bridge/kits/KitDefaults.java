package ro.solarstudios.flowcity.bridge.kits;

import java.util.ArrayList;
import java.util.List;

/**
 * Kiturile de pornire (create O SINGURA DATA, cand nu exista kits-defs.json). Dupa aceea administratorii le editeaza din FAdmin &gt; Kituri.
 * Toate id-urile sunt reale: vanilla, FlowCity (registrul modului) si TaCZ (gunpack-ul implicit al jar-ului 1.1.8). Rucsacul (@backpack.*) se
 * rezolva la rulare; fara modul de rucsaci kitul e afisat ca indisponibil. Nimic nu se inventeaza.
 */
public final class KitDefaults {
    private KitDefaults() {}

    private static int order;

    public static List<KitDef> all() {
        order = 0;
        List<KitDef> l = new ArrayList<>();

        // ---------------------------------------------------------------- GENERAL
        l.add(k("starter", "Kit Starter", "Primul ajutor pentru un cetățean nou: mâncare, lanternă și bani de început.", KitDef.GENERAL, "minecraft:bread",
            KitDef.Cd.ONCE, 0, "", item("minecraft:bread", 8), item("minecraft:cooked_beef", 4), item("flowcity:lanterna", 1), item("minecraft:clock", 1)).money(250));
        l.add(k("daily", "Kit Zilnic", "Provizii proaspete, o dată pe zi (se resetează la ora 06:00).", KitDef.GENERAL, "minecraft:cooked_chicken",
            KitDef.Cd.DAILY, 0, "", item("minecraft:cooked_chicken", 3), item("minecraft:bread", 4), item("minecraft:golden_carrot", 2)).reset(6).money(100));
        l.add(k("weekly", "Kit Săptămânal", "Recompensa de săptămână, se resetează lunea la 06:00.", KitDef.GENERAL, "minecraft:golden_apple",
            KitDef.Cd.WEEKLY, 0, "", item("minecraft:golden_apple", 2), item("minecraft:cooked_beef", 16), item("minecraft:iron_ingot", 8)).reset(6).money(750));
        l.add(k("community", "Kit Comunitate", "Mulțumire pentru membrii activi ai comunității (o dată la 3 zile).", KitDef.GENERAL, "minecraft:cake",
            KitDef.Cd.HOURS, 72, "flowcity.kit.community", item("minecraft:cake", 1), item("minecraft:golden_carrot", 8), item("minecraft:experience_bottle", 4)).money(300));
        l.add(k("discord", "Kit Discord", "Pentru cine și-a legat contul de Discord (o singură dată).", KitDef.GENERAL, "minecraft:name_tag",
            KitDef.Cd.ONCE, 0, "flowcity.kit.discord", item("minecraft:name_tag", 2), item("minecraft:golden_apple", 1)).money(500));
        l.add(k("special_event", "Kit Eveniment", "Activat de administrație pe durata unui eveniment (o singură dată).", KitDef.GENERAL, "minecraft:firework_rocket",
            KitDef.Cd.ONCE, 0, "flowcity.kit.event", item("minecraft:firework_rocket", 16), item("minecraft:cake", 2)).rarity("rare").money(400));
        l.add(k("premium", "Kit Premium", "Pentru susținătorii serverului, în fiecare săptămână.", KitDef.GENERAL, "minecraft:diamond",
            KitDef.Cd.WEEKLY, 0, "flowcity.kit.premium", item("minecraft:diamond", 3), item("minecraft:golden_apple", 4), item("minecraft:cooked_beef", 32)).rarity("epic").reset(6).money(1500));
        l.add(k("backpack_pack", "Pachet Rucsac", "Rucsac + provizii (necesită modul de rucsaci pe server).", KitDef.GENERAL, "@backpack.small",
            KitDef.Cd.ONCE, 0, "", item("@backpack.small", 1), item("minecraft:bread", 8)));

        // ---------------------------------------------------------------- DEPARTAMENT: Poliție (grade MDT)
        l.add(k("police_recruit", "Poliție · Recrut", "Echipament de bază pentru agenți (grad MDT 1).", KitDef.DEPARTMENT, "flowcity:vesta_reflect",
            KitDef.Cd.HOURS, 24, "", item("flowcity:vesta_reflect", 1), item("flowcity:lanterna", 1), item("minecraft:bread", 6), fc("radio"), fc("bodycam")).rank(1, 1).money(150));
        l.add(k("police_officer", "Poliție · Ofițer", "Pistol de serviciu TaCZ cu muniție (grade MDT 2-3).", KitDef.DEPARTMENT, "tacz:modern_kinetic_gun",
            KitDef.Cd.HOURS, 24, "", gun("tacz:glock_17"), ammo("tacz:9mm", 60), item("flowcity:vesta_reflect", 1), item("flowcity:lanterna", 1), fc("radio"), fc("catuse"), fc("bodycam")).rank(2, 3).money(300));
        l.add(k("police_supervisor", "Poliție · Supervizor", "Armă de serviciu, atașament și muniție (grade MDT 4-5).", KitDef.DEPARTMENT, "tacz:modern_kinetic_gun",
            KitDef.Cd.HOURS, 24, "", gun("tacz:hk_mp5a5"), ammo("tacz:9mm", 120), attach("tacz:laser_peq15", 1), item("flowcity:vesta_reflect", 1), fc("radio"), fc("catuse"), fc("bodycam")).rank(4, 5).rarity("rare").money(500));
        l.add(k("police_command", "Poliție · Comandă", "Pachet pentru comanda departamentului (grad MDT 6).", KitDef.DEPARTMENT, "tacz:modern_kinetic_gun",
            KitDef.Cd.HOURS, 24, "", gun("tacz:m4a1"), ammo("tacz:556x45", 120), gun("tacz:glock_17"), ammo("tacz:9mm", 60), item("flowcity:vesta_reflect", 1), fc("radio"), fc("catuse"), fc("bodycam")).rank(6, 6).rarity("epic").money(900));

        // ---------------------------------------------------------------- DEPARTAMENT: EMS (permisiuni LuckPerms)
        l.add(k("ems_basic", "EMS · Paramedic", "Provizii pentru intervenții de bază.", KitDef.DEPARTMENT, "minecraft:golden_apple",
            KitDef.Cd.HOURS, 24, "flowcity.kit.ems", item("minecraft:golden_apple", 2), item("minecraft:honey_bottle", 6), item("flowcity:lanterna", 1), item("flowcity:vesta_reflect", 1), fc("radio")).money(150));
        l.add(k("ems_advanced", "EMS · Avansat", "Provizii extinse pentru echipajele de urgență.", KitDef.DEPARTMENT, "minecraft:enchanted_golden_apple",
            KitDef.Cd.HOURS, 24, "flowcity.kit.ems.advanced", item("minecraft:golden_apple", 4), item("minecraft:honey_bottle", 12), item("minecraft:milk_bucket", 1), item("flowcity:vesta_reflect", 1), fc("radio")).rarity("rare").money(300));
        l.add(k("ems_command", "EMS · Comandă", "Pachet pentru comanda EMS.", KitDef.DEPARTMENT, "minecraft:enchanted_golden_apple",
            KitDef.Cd.HOURS, 24, "flowcity.kit.ems.command", item("minecraft:enchanted_golden_apple", 1), item("minecraft:golden_apple", 6), item("minecraft:honey_bottle", 16), fc("radio")).rarity("epic").money(600));

        // ---------------------------------------------------------------- DEPARTAMENT: Pompieri
        l.add(k("fire_recruit", "Pompieri · Recrut", "Echipament de pornire pentru pompieri.", KitDef.DEPARTMENT, "minecraft:water_bucket",
            KitDef.Cd.HOURS, 24, "flowcity.kit.fire", item("minecraft:water_bucket", 1), item("flowcity:vesta_reflect", 1), item("flowcity:lanterna", 1), fc("radio")).money(100));
        l.add(k("firefighter", "Pompieri · Pompier", "Echipament pentru pompierii în serviciu.", KitDef.DEPARTMENT, "minecraft:water_bucket",
            KitDef.Cd.HOURS, 24, "flowcity.kit.fire.firefighter", item("minecraft:water_bucket", 2), item("minecraft:golden_apple", 1), item("flowcity:vesta_reflect", 1), item("flowcity:lanterna", 1), fc("radio")).money(200));
        l.add(k("fire_senior", "Pompieri · Senior", "Pachet pentru pompierii seniori.", KitDef.DEPARTMENT, "minecraft:water_bucket",
            KitDef.Cd.HOURS, 24, "flowcity.kit.fire.senior", item("minecraft:water_bucket", 3), item("minecraft:golden_apple", 2), item("minecraft:iron_axe", 1), fc("radio")).rarity("rare").money(350));
        l.add(k("fire_chief", "Pompieri · Șef", "Pachet pentru șeful de tură.", KitDef.DEPARTMENT, "minecraft:water_bucket",
            KitDef.Cd.HOURS, 24, "flowcity.kit.fire.chief", item("minecraft:water_bucket", 4), item("minecraft:golden_apple", 4), item("minecraft:diamond_axe", 1), fc("radio")).rarity("epic").money(600));

        // ---------------------------------------------------------------- DEPARTAMENT: meserii
        l.add(k("mechanic", "Mecanic", "Unelte de atelier FlowCity.", KitDef.DEPARTMENT, "flowcity:me_trusa",
            KitDef.Cd.HOURS, 24, "flowcity.kit.mechanic", item("flowcity:me_trusa", 1), item("flowcity:me_cheie", 1), item("flowcity:me_ciocan", 1), item("flowcity:me_cric", 1), item("flowcity:me_piese", 8), fc("radio")).money(200));
        l.add(k("electrician", "Electrician", "Trusa și uneltele electricianului.", KitDef.DEPARTMENT, "flowcity:el_trusa",
            KitDef.Cd.HOURS, 24, "", item("flowcity:el_trusa", 1), item("flowcity:el_surubelnita", 1), item("flowcity:el_cleste", 1), item("flowcity:el_multimetru", 1), item("flowcity:el_manusi", 1), item("flowcity:el_cablu", 8)).job("electrician").money(200));
        l.add(k("farmer", "Fermier", "Unelte și semințe pentru fermă.", KitDef.DEPARTMENT, "flowcity:fe_secera",
            KitDef.Cd.HOURS, 24, "", item("flowcity:fe_secera", 1), item("flowcity:fe_lada", 1), item("flowcity:fe_ingrasamant", 8), item("minecraft:wheat_seeds", 32)).job("farmer").money(150));
        l.add(k("taxi", "Taxi", "Aparatul și permisul de taxi.", KitDef.DEPARTMENT, "flowcity:tx_aparat",
            KitDef.Cd.HOURS, 24, "", item("flowcity:tx_aparat", 1), item("flowcity:tx_permis", 1), item("flowcity:vesta_reflect", 1), fc("radio")).job("taxi").money(100));
        l.add(k("cnn", "CNN · Presă", "Echipament de reporter.", KitDef.DEPARTMENT, "flowcity:lanterna",
            KitDef.Cd.HOURS, 24, "flowcity.kit.cnn", item("flowcity:lanterna", 1), item("minecraft:writable_book", 1), item("minecraft:clock", 1), fc("radio")).money(150));

        // ---------------------------------------------------------------- SPECIAL
        l.add(k("new_citizen", "Cetățean Nou", "Bun venit în FlowCity! O singură dată, după ce ai primit ID-ul.", KitDef.SPECIAL, "minecraft:emerald",
            KitDef.Cd.ONCE, 0, "", item("minecraft:bread", 12), item("minecraft:cooked_beef", 8), item("minecraft:emerald", 3), item("flowcity:lanterna", 1)).requireId().money(1000));
        l.add(k("veteran", "Veteran", "Pentru cetățenii care sunt aici de la început.", KitDef.SPECIAL, "minecraft:netherite_ingot",
            KitDef.Cd.ONCE, 0, "flowcity.kit.veteran", item("minecraft:diamond", 5), item("minecraft:golden_apple", 5), item("minecraft:cooked_beef", 32)).rarity("epic").money(2500));
        l.add(k("event_reward", "Recompensă Eveniment", "Acordată de administrație după un eveniment.", KitDef.SPECIAL, "minecraft:firework_star",
            KitDef.Cd.ONCE, 0, "flowcity.kit.eventreward", item("minecraft:firework_rocket", 24), item("minecraft:diamond", 2)).rarity("rare").money(1000));
        l.add(k("season_reward", "Recompensă Sezon", "Recompensa de la finalul sezonului.", KitDef.SPECIAL, "minecraft:nether_star",
            KitDef.Cd.ONCE, 0, "flowcity.kit.season", item("minecraft:diamond", 6), item("minecraft:golden_apple", 6), item("minecraft:experience_bottle", 16)).rarity("legendary").money(3000));
        KitDef founder = k("founder", "Fondator", "Rezervat fondatorilor: adaugă UUID-urile autorizate în FAdmin și activează kitul.", KitDef.SPECIAL, "minecraft:nether_star",
            KitDef.Cd.ONCE, 0, "flowcity.kit.founder", item("minecraft:diamond", 16), item("minecraft:golden_apple", 16), item("minecraft:netherite_ingot", 1)).rarity("legendary").money(10000);
        founder.enabled = false;
        l.add(founder);
        for (KitDef d : l) d.sanitize();
        return l;
    }

    // ------------------------------------------------------------------ constructori scurti

    private static KitItem item(String id, int n) {
        return new KitItem(KitItem.ITEM, id, n);
    }

    /** Item FlowCity cu serial (radio, catuse, bodycam...), emis la claim prin framework-ul de iteme. */
    private static KitItem fc(String id) {
        return new KitItem(KitItem.FCITEM, id, 1);
    }

    private static KitItem gun(String id) {
        return new KitItem(KitItem.GUN, id, 1);
    }

    private static KitItem ammo(String id, int n) {
        return new KitItem(KitItem.AMMO, id, n);
    }

    private static KitItem attach(String id, int n) {
        return new KitItem(KitItem.ATTACH, id, n);
    }

    private static KitDef k(String id, String name, String desc, String cat, String icon, KitDef.Cd cd, int hours, String perm, KitItem... items) {
        KitDef d = new KitDef();
        d.id = id;
        d.name = name;
        d.desc = desc;
        d.category = cat;
        d.icon = icon;
        d.cd = cd;
        d.hours = hours <= 0 ? 24 : hours;
        d.permission = perm;
        d.order = (order += 10);
        for (KitItem i : items) d.items.add(i);
        return d;
    }
}
