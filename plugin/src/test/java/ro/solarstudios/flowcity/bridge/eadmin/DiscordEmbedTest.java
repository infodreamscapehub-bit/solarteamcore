package ro.solarstudios.flowcity.bridge.eadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Kind;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Live;

class DiscordEmbedTest {
    private static Live live() {
        Live l = new Live();
        l.creator = "Ana";
        l.url = "https://www.twitch.tv/ana";
        l.thumb = "https://img.example.com/t.jpg";
        l.game = "GTA V";
        l.confirmed = true;
        return l;
    }

    private static JsonObject embed(JsonObject p) {
        return p.getAsJsonArray("embeds").get(0).getAsJsonObject();
    }

    @Test
    void embedLiveAreToatePartile() {
        JsonObject p = DiscordEmbed.payload(Kind.TWITCH_LIVE, "Server roleplay", "Intră!", "Fondatorii", live(), 0L, "");
        JsonObject e = embed(p);
        assertTrue(e.get("title").getAsString().startsWith("LIVE"));
        assertEquals("https://www.twitch.tv/ana", e.get("url").getAsString());
        assertEquals("1970-01-01T00:00:00Z", e.get("timestamp").getAsString());
        assertEquals("https://img.example.com/t.jpg", e.getAsJsonObject("image").get("url").getAsString());
        assertEquals(DiscordEmbed.color(Kind.TWITCH_LIVE), e.get("color").getAsInt());
        assertTrue(e.toString().contains("LINK TO STREAM"));
        assertTrue(e.toString().contains("Creator"));
    }

    @Test
    void faraConfirmareNuScrieLive() {
        Live l = live();
        l.confirmed = false;
        String title = embed(DiscordEmbed.payload(Kind.TWITCH_LIVE, "T", "m", "F", l, 0L, "")).get("title").getAsString();
        assertFalse(title.startsWith("LIVE"));
        assertTrue(title.startsWith("Transmisiune"));
    }

    @Test
    void mentiunileSuntDezactivate() {
        JsonObject p = DiscordEmbed.payload(Kind.FOUNDER, "@everyone", "salut @here", "F", new Live(), 0L, "");
        assertEquals(0, p.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
        assertFalse(embed(p).get("title").getAsString().contains("@everyone"));
        assertFalse(embed(p).get("description").getAsString().contains("@here"));
    }

    @Test
    void respectaLimiteleDiscord() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6000; i++) sb.append('x');
        Live l = new Live();
        l.desc = sb.toString();
        JsonObject e = embed(DiscordEmbed.payload(Kind.COMMUNITY, sb.toString(), sb.toString(), sb.toString(), l, 0L, ""));
        assertTrue(e.get("title").getAsString().length() <= 256);
        assertTrue(e.get("description").getAsString().length() <= 4096);
        assertTrue(e.getAsJsonObject("footer").get("text").getAsString().length() <= 2048);
    }

    @Test
    void tipurileFaraLinkNuAuCampLink() {
        JsonObject e = embed(DiscordEmbed.payload(Kind.MAINTENANCE, "Restart", "La 22:00", "Staff", new Live(), 0L, ""));
        assertFalse(e.has("url"));
        assertFalse(e.has("fields"));
        assertFalse(e.has("image"));
    }
}
