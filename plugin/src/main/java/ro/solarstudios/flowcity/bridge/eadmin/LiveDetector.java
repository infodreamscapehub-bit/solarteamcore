package ro.solarstudios.flowcity.bridge.eadmin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Platform;

/**
 * Detectarea AUTOMATA (optionala) a transmisiunilor, doar prin API-uri oficiale:
 * <ul>
 *   <li>Twitch: Helix Get Streams (token de aplicatie, client credentials);</li>
 *   <li>YouTube: Data API v3 search.list cu eventType=live (cheie API; are cota mica, de aceea intervalul minim e mare).</li>
 * </ul>
 * Kick si TikTok nu sunt detectate automat (nu am un API oficial verificat si fiabil pentru statusul LIVE): se publica manual.
 * Fara scraping. Parserele sunt pure (testate); {@link #poll} face reteaua si trebuie apelat dintr-un thread asincron.
 */
final class LiveDetector {
    /** O transmisiune gasita live. */
    static final class Found {
        Platform platform;
        String streamId = "";
        String creator = "";
        String title = "";
        String game = "";
        String url = "";
        String thumb = "";
    }

    interface Cfg {
        String twitchClientId();

        String twitchClientSecret();

        String youtubeKey();
    }

    static final Pattern TWITCH_LOGIN = Pattern.compile("[A-Za-z0-9_]{3,25}");
    static final Pattern YT_CHANNEL = Pattern.compile("UC[A-Za-z0-9_-]{22}");

    private final Cfg cfg;
    private String twitchToken = "";
    private long twitchTokenUntil;
    /** Cate verificari consecutive au spus "offline" (nu declaram sfarsitul dintr-o singura raspuns). */
    private final Map<Platform, Integer> misses = new HashMap<Platform, Integer>();

    LiveDetector(Cfg cfg) {
        this.cfg = cfg;
    }

    static boolean validAccount(Platform p, String account) {
        if (account == null) return false;
        if (p == Platform.TWITCH) return TWITCH_LOGIN.matcher(account).matches();
        if (p == Platform.YOUTUBE) return YT_CHANNEL.matcher(account).matches();
        return false;
    }

    /** Platformele pe care stim sa le detectam automat. */
    static boolean supported(Platform p) {
        return p == Platform.TWITCH || p == Platform.YOUTUBE;
    }

    static boolean configured(Platform p, Cfg c) {
        if (p == Platform.TWITCH) return !c.twitchClientId().isEmpty() && !c.twitchClientSecret().isEmpty();
        if (p == Platform.YOUTUBE) return !c.youtubeKey().isEmpty();
        return false;
    }

    // ---- parsere pure ----

    static String parseTwitchToken(String json, long nowMs, long[] untilOut) {
        JsonObject o = new JsonParser().parse(json).getAsJsonObject();
        if (!o.has("access_token")) return "";
        long ttl = o.has("expires_in") ? o.get("expires_in").getAsLong() : 3600;
        untilOut[0] = nowMs + Math.max(60, ttl - 120) * 1000L;
        return o.get("access_token").getAsString();
    }

    /** null = nu e live (data goala sau tip != live). */
    static Found parseTwitch(String json, String login) {
        JsonElement root = new JsonParser().parse(json);
        if (!root.isJsonObject() || !root.getAsJsonObject().has("data")) return null;
        JsonArray data = root.getAsJsonObject().getAsJsonArray("data");
        if (data.size() == 0) return null;
        JsonObject s = data.get(0).getAsJsonObject();
        if (s.has("type") && !"live".equals(str(s, "type"))) return null;
        Found f = new Found();
        f.platform = Platform.TWITCH;
        f.streamId = str(s, "id");
        f.creator = str(s, "user_name");
        if (f.creator.isEmpty()) f.creator = login;
        f.title = str(s, "title");
        f.game = str(s, "game_name");
        String lg = str(s, "user_login");
        f.url = "https://www.twitch.tv/" + (lg.isEmpty() ? login.toLowerCase() : lg);
        f.thumb = str(s, "thumbnail_url").replace("{width}", "320").replace("{height}", "180");
        return f.streamId.isEmpty() ? null : f;
    }

    static Found parseYoutube(String json) {
        JsonElement root = new JsonParser().parse(json);
        if (!root.isJsonObject() || !root.getAsJsonObject().has("items")) return null;
        JsonArray items = root.getAsJsonObject().getAsJsonArray("items");
        if (items.size() == 0) return null;
        JsonObject it = items.get(0).getAsJsonObject();
        JsonObject id = it.has("id") && it.get("id").isJsonObject() ? it.getAsJsonObject("id") : new JsonObject();
        String vid = str(id, "videoId");
        if (vid.isEmpty()) return null;
        JsonObject sn = it.has("snippet") && it.get("snippet").isJsonObject() ? it.getAsJsonObject("snippet") : new JsonObject();
        Found f = new Found();
        f.platform = Platform.YOUTUBE;
        f.streamId = vid;
        f.creator = str(sn, "channelTitle");
        f.title = str(sn, "title");
        f.url = "https://www.youtube.com/watch?v=" + vid;
        String thumb = "";
        if (sn.has("thumbnails") && sn.get("thumbnails").isJsonObject()) {
            JsonObject th = sn.getAsJsonObject("thumbnails");
            for (String k : new String[] {"medium", "high", "default"}) {
                if (th.has(k) && th.get(k).isJsonObject()) {
                    thumb = str(th.getAsJsonObject(k), "url");
                    if (!thumb.isEmpty()) break;
                }
            }
        }
        f.thumb = thumb;
        return f;
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    // ---- retea (doar async) ----

    /** Intoarce transmisiunea live sau null (offline). Arunca IOException daca raspunsul nu poate fi obtinut. */
    Found poll(Platform p, String account, long nowMs) throws IOException {
        if (p == Platform.TWITCH) return pollTwitch(account, nowMs);
        if (p == Platform.YOUTUBE) return pollYoutube(account);
        return null;
    }

    private Found pollTwitch(String login, long nowMs) throws IOException {
        if (twitchToken.isEmpty() || nowMs >= twitchTokenUntil) {
            String body = "client_id=" + URLEncoder.encode(cfg.twitchClientId(), "UTF-8") + "&client_secret=" + URLEncoder.encode(cfg.twitchClientSecret(), "UTF-8")
                + "&grant_type=client_credentials";
            StringBuilder resp = new StringBuilder();
            int code = AnnounceNet.post("https://id.twitch.tv/oauth2/token", "application/x-www-form-urlencoded", body, null, resp);
            if (code != 200) throw new IOException("Twitch token HTTP " + code);
            long[] until = new long[1];
            twitchToken = parseTwitchToken(resp.toString(), nowMs, until);
            twitchTokenUntil = until[0];
            if (twitchToken.isEmpty()) throw new IOException("Twitch token lipsa");
        }
        Map<String, String> h = new HashMap<String, String>();
        h.put("Client-Id", cfg.twitchClientId());
        h.put("Authorization", "Bearer " + twitchToken);
        try {
            return parseTwitch(AnnounceNet.getText("https://api.twitch.tv/helix/streams?type=live&user_login=" + URLEncoder.encode(login, "UTF-8"), h), login);
        } catch (IOException e) {
            if (String.valueOf(e.getMessage()).contains("401")) twitchToken = "";
            throw e;
        }
    }

    private Found pollYoutube(String channelId) throws IOException {
        String url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&eventType=live&maxResults=1&channelId="
            + URLEncoder.encode(channelId, "UTF-8") + "&key=" + URLEncoder.encode(cfg.youtubeKey(), "UTF-8");
        return parseYoutube(AnnounceNet.getText(url, null));
    }

    /** Actualizeaza contorul de "offline" si spune daca sfarsitul transmisiunii e confirmat (2 verificari consecutive). */
    boolean confirmEnded(Platform p, boolean offlineNow) {
        if (!offlineNow) {
            misses.put(p, 0);
            return false;
        }
        int n = (misses.containsKey(p) ? misses.get(p) : 0) + 1;
        misses.put(p, n);
        return n >= 2;
    }

    void resetMisses(Platform p) {
        misses.put(p, 0);
    }
}
