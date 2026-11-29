package ro.solarstudios.flowcity.bridge.eadmin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Kind;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Live;

/**
 * Construieste payload-ul de webhook Discord (embed) pentru un anunt. Pur (fara retea): trimiterea o face {@link DiscordPublisher}.
 * Respecta limitele Discord (titlu 256, descriere 4096, camp 1024) si dezactiveaza mentiunile (@everyone/@here nu functioneaza).
 * Atentie: webhook-urile obisnuite nu pot avea butoane; linkul catre transmisiune e titlul embed-ului (link) si un camp "LINK TO STREAM".
 */
public final class DiscordEmbed {
    private DiscordEmbed() {}

    /** Culoarea laterala a embed-ului, per tip. */
    public static int color(Kind k) {
        if (k == null) return 0xFF8A1F;
        switch (k) {
            case YOUTUBE_LIVE:
                return 0xE5322D;
            case TIKTOK_LIVE:
                return 0x25F4EE;
            case TWITCH_LIVE:
                return 0x9146FF;
            case KICK_LIVE:
                return 0x53FC18;
            case FOUNDER:
                return 0xE9B949;
            case EMERGENCY:
                return 0xEF4444;
            case MAINTENANCE:
                return 0xF59E0B;
            case SERVER_UPDATE:
                return 0x38BDF8;
            case UPCOMING_EVENT:
            case EVENT_STARTING:
            case EVENT_RESULTS:
                return 0xEC4899;
            case IMPORTANT_NEWS:
                return 0xFACC15;
            case SOCIAL_MEDIA:
                return 0x60A5FA;
            default:
                return 0xFF8A1F;
        }
    }

    static String clip(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, Math.max(0, max - 1)) + "…";
    }

    /** Opreste mentiunile in text: @ urmat de un caracter de latime zero. */
    static String safe(String s) {
        return s == null ? "" : s.replace("@", "@​");
    }

    /**
     * @param from   eticheta expeditorului ("Fondatorii FlowCity")
     * @param iconUrl url https optional pentru iconita platformei (author.icon_url); gol = fara
     */
    public static JsonObject payload(Kind k, String title, String text, String from, Live l, long tsMs, String iconUrl) {
        JsonObject e = new JsonObject();
        boolean live = k != null && k.isLive();
        String head = k == null ? "Anunț" : k.isLive() ? (l.confirmed ? "LIVE" : "Transmisiune") + " · " + k.platform.label : k.label;
        e.addProperty("title", clip(safe(live ? head + ": " + title : title), 256));
        if (!l.url.isEmpty()) e.addProperty("url", l.url);
        StringBuilder d = new StringBuilder(safe(text));
        if (!l.desc.isEmpty()) d.append("\n\n").append(safe(l.desc));
        e.addProperty("description", clip(d.toString(), 4096));
        e.addProperty("color", color(k));
        e.addProperty("timestamp", java.time.Instant.ofEpochMilli(tsMs).toString());
        JsonObject footer = new JsonObject();
        footer.addProperty("text", clip(safe(from.isEmpty() ? "FlowCity" : from), 2048));
        e.add("footer", footer);
        if (!iconUrl.isEmpty() || live) {
            JsonObject a = new JsonObject();
            a.addProperty("name", clip(safe(k == null ? "FlowCity" : k.isLive() ? k.platform.label : k.label), 256));
            if (!iconUrl.isEmpty()) a.addProperty("icon_url", iconUrl);
            e.add("author", a);
        }
        if (!l.thumb.isEmpty()) {
            JsonObject img = new JsonObject();
            img.addProperty("url", l.thumb);
            e.add("image", img);
        }
        JsonArray fields = new JsonArray();
        if (!l.creator.isEmpty()) fields.add(field("Creator", safe(l.creator), true));
        if (live) fields.add(field("Platformă", k.platform.label, true));
        if (!l.game.isEmpty()) fields.add(field("Categorie", safe(l.game), true));
        if (!l.url.isEmpty()) fields.add(field(live ? "LINK TO STREAM" : "Link", "[Deschide](" + l.url + ")", false));
        if (fields.size() > 0) e.add("fields", fields);
        JsonArray embeds = new JsonArray();
        embeds.add(e);
        JsonObject root = new JsonObject();
        root.addProperty("username", "FlowCity");
        root.add("embeds", embeds);
        JsonObject am = new JsonObject();
        am.add("parse", new JsonArray());
        root.add("allowed_mentions", am);
        return root;
    }

    private static JsonObject field(String name, String value, boolean inline) {
        JsonObject f = new JsonObject();
        f.addProperty("name", clip(name, 256));
        f.addProperty("value", clip(value.isEmpty() ? "-" : value, 1024));
        f.addProperty("inline", inline);
        return f;
    }
}
