package ro.solarstudios.flowcity.bridge.notify;

import java.util.Locale;

/**
 * Categoriile de notificari FlowCity: fiecare are grup, pictograma (desenata pe client), culoare, pozitia implicita pe ecran,
 * prioritate, durata, sunetul si animatia proprie. Valorile de aici sunt DOAR implicitele: administratorii le pot schimba
 * din FAdmin (vezi {@link NotifyConfig}), iar jucatorii isi pot ajusta o parte din ele (vezi {@link NotifyPrefs}).
 * Clasa nu foloseste Bukkit, ca sa poata fi testata.
 */
public enum NotifyCategory {
    // ---- generice
    SUCCESS(Group.SUCCESS, "Operațiune reușită", "check", 0x4FCB7A, Pos.RIGHT, Prio.NORMAL, 3600, "money", 1.2f, Anim.POP),
    ERROR(Group.ERROR, "Operațiune eșuată", "cross", 0xE5484D, Pos.RIGHT, Prio.HIGH, 4800, "alert", 0.9f, Anim.SNAP),
    WARNING(Group.WARNING, "Atenționare", "warn", 0xF5C451, Pos.RIGHT, Prio.IMPORTANT, 5200, "alert", 1.2f, Anim.FLASH),
    INFO(Group.INFO, "Informare", "info", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4200, "notify", 1.0f, Anim.SLIDE),
    CONFIRM(Group.INFO, "Confirmare", "question", 0xFF8A2A, Pos.CENTER, Prio.IMPORTANT, 15000, "notify", 1.0f, Anim.POP),
    ALERT_CENTER(Group.WARNING, "Atenționare critică", "warn", 0xE5484D, Pos.CENTER, Prio.CRITICAL, 12000, "alert", 0.8f, Anim.SNAP),
    // ---- bancă
    MONEY(Group.BANKING, "Bani", "wallet", 0xF5C451, Pos.RIGHT, Prio.NORMAL, 4600, "money", 1.0f, Anim.RISE),
    BANK_DEPOSIT(Group.BANKING, "Depunere", "bill-in", 0x4FCB7A, Pos.RIGHT, Prio.NORMAL, 4600, "money", 1.1f, Anim.RISE),
    BANK_WITHDRAW(Group.BANKING, "Retragere", "bill-out", 0xFF8A2A, Pos.RIGHT, Prio.NORMAL, 4600, "money", 0.9f, Anim.RISE),
    BANK_IN(Group.BANKING, "Transfer primit", "transfer-in", 0x4FCB7A, Pos.RIGHT, Prio.IMPORTANT, 5400, "money", 1.15f, Anim.RISE),
    BANK_OUT(Group.BANKING, "Transfer trimis", "transfer-out", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4600, "money", 0.95f, Anim.RISE),
    BANK_CARD(Group.BANKING, "Card blocat", "card", 0xE5484D, Pos.RIGHT, Prio.HIGH, 5600, "alert", 0.95f, Anim.SNAP),
    PAYDAY(Group.BANKING, "Salariu", "bank", 0x4FCB7A, Pos.RIGHT, Prio.IMPORTANT, 6200, "payday", 1.0f, Anim.RISE),
    PAY_REQUEST(Group.BANKING, "Cerere de bani", "wallet", 0x5BA8FF, Pos.RIGHT, Prio.IMPORTANT, 6000, "message", 1.0f, Anim.RISE),
    PAY_BILL_DUE(Group.BANKING, "Factură scadentă", "bell", 0xF5C451, Pos.RIGHT, Prio.IMPORTANT, 6000, "alert", 1.1f, Anim.FLASH),
    PAY_BILL_PAID(Group.BANKING, "Factură plătită", "check", 0x4FCB7A, Pos.RIGHT, Prio.NORMAL, 4600, "money", 1.1f, Anim.POP),
    PAY_RECURRING(Group.BANKING, "Plată recurentă", "clock", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4800, "money", 1.0f, Anim.RISE),
    PAY_CARD_OK(Group.BANKING, "Card activat", "card", 0x4FCB7A, Pos.RIGHT, Prio.NORMAL, 4600, "money", 1.1f, Anim.POP),
    PAY_FUNDS(Group.BANKING, "Fonduri insuficiente", "warn", 0xE5484D, Pos.RIGHT, Prio.HIGH, 5200, "alert", 0.95f, Anim.SNAP),
    // ---- joburi
    JOB(Group.JOBS, "Job", "briefcase", 0xA78BFA, Pos.RIGHT, Prio.NORMAL, 4400, "notify", 1.1f, Anim.SLIDE),
    JOB_NEW(Group.JOBS, "Contract nou", "briefcase-plus", 0xA78BFA, Pos.RIGHT, Prio.IMPORTANT, 5200, "message", 1.0f, Anim.SLIDE),
    JOB_DONE(Group.JOBS, "Misiune completată", "flag", 0x4FCB7A, Pos.RIGHT, Prio.NORMAL, 4600, "money", 1.1f, Anim.POP),
    JOB_LEVEL(Group.JOBS, "Nivel profesional", "star-up", 0xFFC83D, Pos.RIGHT, Prio.IMPORTANT, 5600, "payday", 1.2f, Anim.STAR),
    // ---- vehicule și garaje
    VEHICLE(Group.VEHICLES, "Vehicul", "car", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4200, "notify", 1.0f, Anim.SLIDE),
    VEH_STORED(Group.VEHICLES, "Vehicul depozitat", "car-in", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4000, "notify", 0.9f, Anim.SLIDE),
    VEH_OUT(Group.VEHICLES, "Vehicul scos din garaj", "car-out", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4000, "notify", 1.1f, Anim.SLIDE),
    GARAGE(Group.VEHICLES, "Garaj", "garage", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4200, "notify", 1.0f, Anim.SLIDE),
    GARAGE_ACCESS(Group.VEHICLES, "Acces la garaj", "key", 0xFF8A2A, Pos.RIGHT, Prio.NORMAL, 4600, "message", 1.0f, Anim.POP),
    VEH_DAMAGE(Group.VEHICLES, "Vehicul avariat", "wrench", 0xF5C451, Pos.RIGHT, Prio.IMPORTANT, 5000, "alert", 1.1f, Anim.FLASH),
    VEH_SEIZED(Group.VEHICLES, "Vehicul confiscat", "car-x", 0xE5484D, Pos.RIGHT, Prio.HIGH, 6000, "alert", 0.9f, Anim.SNAP),
    VEH_REPAIR(Group.VEHICLES, "Reparație finalizată", "wrench-check", 0x4FCB7A, Pos.RIGHT, Prio.NORMAL, 4400, "money", 1.1f, Anim.POP),
    // ---- HUD compact
    HUD_FUEL(Group.HUD, "Combustibil redus", "fuel", 0xF5C451, Pos.COMPACT, Prio.IMPORTANT, 3600, "alert", 1.3f, Anim.FLASH),
    HUD_SEATBELT(Group.HUD, "Centură", "belt", 0xF5C451, Pos.COMPACT, Prio.NORMAL, 2600, "notify", 1.3f, Anim.SLIDE),
    HUD_RADIO(Group.HUD, "Stație", "radio", 0xFF8A2A, Pos.COMPACT, Prio.LOW, 2400, "notify", 1.4f, Anim.SLIDE),
    HUD_GPS(Group.HUD, "GPS", "pin", 0x5BA8FF, Pos.COMPACT, Prio.LOW, 2600, "notify", 1.4f, Anim.SLIDE),
    HUD_VEHICLE(Group.HUD, "Vehicul (HUD)", "car", 0x9AA3B2, Pos.COMPACT, Prio.LOW, 2400, "notify", 1.4f, Anim.SLIDE),
    // ---- Battle Pass și deblocări (stânga)
    BP_XP(Group.BATTLEPASS, "XP primit", "star", 0xFFC83D, Pos.LEFT, Prio.LOW, 3600, "notify", 1.3f, Anim.STAR),
    BP_MISSION(Group.BATTLEPASS, "Misiune Battle Pass", "flag", 0xFFC83D, Pos.LEFT, Prio.NORMAL, 4800, "money", 1.2f, Anim.STAR),
    BP_LEVEL(Group.BATTLEPASS, "Nivel nou", "star-up", 0xFFC83D, Pos.LEFT, Prio.IMPORTANT, 6400, "payday", 1.15f, Anim.STAR),
    BP_REWARD(Group.BATTLEPASS, "Recompensă disponibilă", "gift", 0xFFC83D, Pos.LEFT, Prio.IMPORTANT, 6400, "message", 1.2f, Anim.STAR),
    BP_CLAIMED(Group.BATTLEPASS, "Recompensă colectată", "gift-check", 0x4FCB7A, Pos.LEFT, Prio.NORMAL, 4400, "money", 1.2f, Anim.POP),
    BP_SEASON(Group.BATTLEPASS, "Sezon Battle Pass", "calendar", 0xFFC83D, Pos.LEFT, Prio.IMPORTANT, 7000, "notify", 0.9f, Anim.STAR),
    UNLOCK(Group.BATTLEPASS, "Deblocare", "unlock", 0xA78BFA, Pos.LEFT, Prio.NORMAL, 5000, "message", 1.1f, Anim.STAR),
    SPECIAL_EVENT(Group.BATTLEPASS, "Eveniment special", "calendar", 0xFF8A2A, Pos.LEFT, Prio.IMPORTANT, 6000, "notify", 1.0f, Anim.STAR),
    // ---- anunțuri oficiale (sus)
    FOUNDER(Group.ANNOUNCE, "Founder", "megaphone-badge", 0xFFC83D, Pos.TOP, Prio.HIGH, 9000, "notify", 0.75f, Anim.DROP),
    NEWS(Group.ANNOUNCE, "Știri importante", "news", 0x5BA8FF, Pos.TOP, Prio.IMPORTANT, 8000, "notify", 0.9f, Anim.DROP),
    COMMUNITY(Group.ANNOUNCE, "Comunitate", "megaphone", 0xFF8A2A, Pos.TOP, Prio.NORMAL, 7000, "notify", 1.0f, Anim.DROP),
    EVENT_SOON(Group.ANNOUNCE, "Eveniment următor", "calendar", 0xFF8A2A, Pos.TOP, Prio.IMPORTANT, 8000, "notify", 1.0f, Anim.DROP),
    EVENT_NOW(Group.ANNOUNCE, "Eveniment acum", "calendar", 0x4FCB7A, Pos.TOP, Prio.HIGH, 9000, "message", 1.1f, Anim.DROP),
    EVENT_RESULT(Group.ANNOUNCE, "Rezultate eveniment", "trophy", 0xFFC83D, Pos.TOP, Prio.NORMAL, 8000, "payday", 1.0f, Anim.DROP),
    EMERGENCY(Group.ANNOUNCE, "Alertă urgentă", "siren", 0xE5484D, Pos.TOP, Prio.CRITICAL, 12000, "alert", 0.8f, Anim.SIREN),
    // ---- LIVE (sus)
    LIVE_YOUTUBE(Group.LIVE, "YouTube LIVE", "play", 0xE5484D, Pos.TOP, Prio.HIGH, 10000, "message", 1.2f, Anim.LIVE),
    LIVE_TIKTOK(Group.LIVE, "TikTok LIVE", "play", 0x2DD4BF, Pos.TOP, Prio.HIGH, 10000, "message", 1.2f, Anim.LIVE),
    LIVE_TWITCH(Group.LIVE, "Twitch LIVE", "play", 0xA78BFA, Pos.TOP, Prio.HIGH, 10000, "message", 1.2f, Anim.LIVE),
    LIVE_KICK(Group.LIVE, "Kick LIVE", "play", 0x6EE06E, Pos.TOP, Prio.HIGH, 10000, "message", 1.2f, Anim.LIVE),
    LIVE_EVENT(Group.LIVE, "Eveniment LIVE", "play", 0xFF8A2A, Pos.TOP, Prio.HIGH, 10000, "message", 1.2f, Anim.LIVE),
    // ---- poliție / EMS / pompieri
    DISPATCH(Group.SERVICES, "Dispecerat", "radio", 0xFF8A2A, Pos.RIGHT, Prio.HIGH, 7000, "alert", 1.0f, Anim.SNAP),
    CALL_POLICE(Group.SERVICES, "Apel de urgență - poliție", "shield", 0x3B82F6, Pos.RIGHT, Prio.HIGH, 7000, "alert", 1.0f, Anim.SIREN),
    CALL_EMS(Group.SERVICES, "Apel de urgență - EMS", "medcross", 0xFF5C6C, Pos.RIGHT, Prio.HIGH, 7000, "alert", 1.0f, Anim.SIREN),
    CALL_FIRE(Group.SERVICES, "Apel de urgență - pompieri", "flame", 0xFF7A1A, Pos.RIGHT, Prio.HIGH, 7000, "alert", 1.0f, Anim.SIREN),
    SERVICE_REQUEST(Group.SERVICES, "Solicitare de intervenție", "siren", 0xF5C451, Pos.RIGHT, Prio.IMPORTANT, 6400, "alert", 1.1f, Anim.SNAP),
    REPORT(Group.SERVICES, "Raport nou", "doc", 0x5BA8FF, Pos.RIGHT, Prio.NORMAL, 4600, "notify", 1.0f, Anim.SLIDE),
    FACTION_ALERT(Group.SERVICES, "Alertă de facțiune", "bell", 0xFF8A2A, Pos.RIGHT, Prio.HIGH, 6000, "alert", 1.0f, Anim.SNAP),
    COMM_IMPORTANT(Group.SERVICES, "Comunicare importantă", "megaphone", 0xFF8A2A, Pos.RIGHT, Prio.IMPORTANT, 6400, "notify", 0.9f, Anim.SLIDE),
    // ---- sistem
    SYS_MAINT(Group.SYSTEM, "Mentenanță server", "gear", 0xF5C451, Pos.TOP, Prio.HIGH, 9000, "alert", 1.0f, Anim.DROP),
    SYS_UPDATE(Group.SYSTEM, "Update disponibil", "update", 0x5BA8FF, Pos.RIGHT, Prio.IMPORTANT, 6000, "notify", 1.0f, Anim.SLIDE),
    SYS_RESTART(Group.SYSTEM, "Restart server", "clock", 0xE5484D, Pos.TOP, Prio.CRITICAL, 12000, "alert", 0.85f, Anim.SIREN),
    SYS_SYNC(Group.SYSTEM, "Eroare de sincronizare", "sync", 0xF5C451, Pos.RIGHT, Prio.IMPORTANT, 5200, "alert", 1.1f, Anim.FLASH),
    SYS_DISCONNECT(Group.SYSTEM, "Conexiune întreruptă", "plug", 0xE5484D, Pos.RIGHT, Prio.HIGH, 6000, "alert", 0.9f, Anim.SNAP);

    public enum Group {
        SUCCESS("Succes"), ERROR("Erori"), WARNING("Atenționări"), INFO("Informații"), BANKING("Bancă"), JOBS("Joburi"),
        VEHICLES("Vehicule și garaje"), BATTLEPASS("Battle Pass"), ANNOUNCE("Anunțuri oficiale"), LIVE("LIVE"),
        SERVICES("Poliție / EMS / Pompieri"), SYSTEM("Sistem"), HUD("HUD compact");

        public final String label;

        Group(String label) {
            this.label = label;
        }
    }

    /** Pozitiile de pe ecran (vezi spec): sus, dreapta-centru, stanga, centru si compact langa HUD. */
    public enum Pos { TOP, RIGHT, LEFT, CENTER, COMPACT }

    /** Prioritati: cu cat mai mari, cu atat trec inaintea celorlalte in coada si nu pot fi ascunse/dezactivate. */
    public enum Prio {
        LOW, NORMAL, IMPORTANT, HIGH, CRITICAL;

        public boolean atLeast(Prio p) {
            return ordinal() >= p.ordinal();
        }
    }

    /** Stilul animatiei de intrare/pictograma (interpretat pe client). */
    public enum Anim { SLIDE, POP, SNAP, FLASH, RISE, STAR, DROP, LIVE, SIREN }

    public final Group group;
    public final String label;
    public final String icon;
    public final int color;
    public final Pos pos;
    public final Prio prio;
    public final int durMs;
    public final String sound;
    public final float pitch;
    public final Anim anim;

    NotifyCategory(Group group, String label, String icon, int color, Pos pos, Prio prio, int durMs, String sound, float pitch, Anim anim) {
        this.group = group;
        this.label = label;
        this.icon = icon;
        this.color = color;
        this.pos = pos;
        this.prio = prio;
        this.durMs = durMs;
        this.sound = sound;
        this.pitch = pitch;
        this.anim = anim;
    }

    /** Anunturile oficiale, LIVE si sistemul nu pot fi falsificate din comenzi fara permisiune (vezi /notify). */
    public boolean restricted() {
        return group == Group.ANNOUNCE || group == Group.LIVE || group == Group.SYSTEM || group == Group.SERVICES;
    }

    /** Alertele critice obligatorii ale serverului: jucatorul nu le poate dezactiva. */
    public boolean mandatory() {
        return prio == Prio.CRITICAL;
    }

    public static NotifyCategory parse(String s) {
        if (s == null) return null;
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Tipul vechi (INFO/OK/WARN/BAD/MONEY/JOB/NEWS/PAYDAY) al apelurilor existente -> categoria noua. */
    public static NotifyCategory fromLegacy(String type) {
        if (type == null) return INFO;
        switch (type.toUpperCase(Locale.ROOT)) {
            case "OK": return SUCCESS;
            case "WARN": return WARNING;
            case "BAD": return ERROR;
            case "MONEY": return MONEY;
            case "JOB": return JOB;
            case "NEWS": return NEWS;
            case "PAYDAY": return PAYDAY;
            default: return INFO;
        }
    }

    /** Cuvantul de tip vechi pentru o categorie (telefonul si istoricul vechi inca il folosesc). */
    public String legacyType() {
        switch (group) {
            case SUCCESS: return "OK";
            case ERROR: return "BAD";
            case WARNING: return "WARN";
            case BANKING: return this == PAYDAY ? "PAYDAY" : "MONEY";
            case JOBS: return "JOB";
            case ANNOUNCE: return this == NEWS ? "NEWS" : "INFO";
            default: return "INFO";
        }
    }
}
