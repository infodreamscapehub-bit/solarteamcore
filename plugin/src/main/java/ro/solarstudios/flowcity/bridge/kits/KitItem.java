package ro.solarstudios.flowcity.bridge.kits;

import com.google.gson.JsonObject;
import java.util.Locale;

/**
 * Un rand dintr-un kit. Tipurile:
 * <ul>
 *   <li>ITEM: orice item din registrul serverului (vanilla/moduri), {@code id} = "namespace:path"; "@backpack.small|medium|large" se rezolva la
 *       rulare cu primul item de rucsac gasit in registru (altfel kitul e marcat indisponibil);</li>
 *   <li>GUN / AMMO / ATTACH: arma, munitia sau atasamentul TaCZ dupa id-ul din gunpack (ex. "tacz:glock_17"); se construiesc cu API-ul TaCZ;</li>
 *   <li>FCITEM: item functional FlowCity (cu serial) emis de framework-ul de iteme (ex. "radio", "catuse").</li>
 * </ul>
 * Banii nu sunt rand de item: sunt campul {@code money} al kitului. Clasa nu foloseste Bukkit (testabila).
 */
public final class KitItem {
    public static final String ITEM = "ITEM";
    public static final String GUN = "GUN";
    public static final String AMMO = "AMMO";
    public static final String ATTACH = "ATTACH";
    public static final String FCITEM = "FCITEM";

    public String type = ITEM;
    public String id = "";
    public int count = 1;
    /** Doar GUN: gloante in incarcator la primire (-1 = incarcator plin dupa datele armei). */
    public int ammo = -1;

    public KitItem() {}

    public KitItem(String type, String id, int count) {
        this.type = normType(type);
        this.id = id == null ? "" : id.trim();
        if (FCITEM.equals(this.type)) this.id = this.id.toLowerCase(Locale.ROOT);
        this.count = count;
    }

    public static String normType(String t) {
        String u = t == null ? "" : t.trim().toUpperCase(Locale.ROOT);
        switch (u) {
            case GUN:
            case AMMO:
            case ATTACH:
            case FCITEM:
                return u;
            default:
                return ITEM;
        }
    }

    public boolean isModStack() {
        return !FCITEM.equals(type);
    }

    public boolean isToken() {
        return ITEM.equals(type) && id.startsWith("@");
    }

    /** Cheia unica a randului, pentru comparatii si pentru raportul de itemuri lipsa. */
    public String key() {
        return type + ":" + id;
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.addProperty("id", id);
        o.addProperty("count", count);
        if (GUN.equals(type)) o.addProperty("ammo", ammo);
        return o;
    }

    public static KitItem fromJson(JsonObject o) {
        KitItem k = new KitItem();
        k.type = normType(o.has("type") ? o.get("type").getAsString() : ITEM);
        k.id = o.has("id") ? o.get("id").getAsString().trim() : "";
        if (FCITEM.equals(k.type)) k.id = k.id.toLowerCase(Locale.ROOT);
        k.count = o.has("count") ? o.get("count").getAsInt() : 1;
        k.ammo = o.has("ammo") ? o.get("ammo").getAsInt() : -1;
        return k;
    }

    /** Cantitatea e limitata ca o greseala de configurare sa nu goleasca economia sau inventarul. */
    public void clamp() {
        if (count < 1) count = 1;
        if (count > 2304) count = 2304;
        if (ammo < -1) ammo = -1;
        if (ammo > 9999) ammo = 9999;
        if (GUN.equals(type) || FCITEM.equals(type)) count = Math.min(count, 16);
    }
}
