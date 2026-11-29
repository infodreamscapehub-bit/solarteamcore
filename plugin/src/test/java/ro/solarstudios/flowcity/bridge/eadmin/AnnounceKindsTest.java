package ro.solarstudios.flowcity.bridge.eadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Dedup;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Kind;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Live;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Section;

class AnnounceKindsTest {
    private static Live live(String creator, String url) {
        Live l = new Live();
        l.creator = creator;
        l.url = url;
        return l;
    }

    @Test
    void suntPatrusprezeceTipuri() {
        assertEquals(14, Kind.values().length);
        int liveCount = 0;
        for (Kind k : Kind.values()) if (k.isLive()) liveCount++;
        assertEquals(4, liveCount);
    }

    @Test
    void fiecareSectiuneAreTipuri() {
        for (Section s : Section.values()) {
            boolean any = false;
            for (Kind k : Kind.values()) any |= k.section == s;
            assertTrue(any, s.name());
        }
    }

    @Test
    void urmatorulParseazaTolerant() {
        assertEquals(Kind.TWITCH_LIVE, Kind.parse(" twitch_live "));
        assertNull(Kind.parse("nimic"));
        assertNull(Kind.parse(""));
        assertNull(Kind.parse(null));
    }

    @Test
    void urlDoarHttpsPeDomeniulPlatformei() {
        List<String> yt = Arrays.asList("youtube.com", "youtu.be");
        assertNull(AnnounceKinds.checkUrl("https://www.youtube.com/watch?v=abc123", yt, "Link"));
        assertNull(AnnounceKinds.checkUrl("https://youtu.be/abc123", yt, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("http://www.youtube.com/watch?v=abc", yt, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://evil.com/youtube.com", yt, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://notyoutube.com/x", yt, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://youtube.com.evil.com/x", yt, "Link"));
    }

    @Test
    void urlRefuzaAdreseInterneSiTrucuri() {
        assertNotNull(AnnounceKinds.checkUrl("https://127.0.0.1/x", null, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://localhost/x", null, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://user:pass@youtube.com/x", null, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://youtube.com:8443/x", null, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("javascript:alert(1)", null, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("https://youtube.com/a b", null, "Link"));
        assertNotNull(AnnounceKinds.checkUrl("", null, "Link"));
        StringBuilder sb = new StringBuilder("https://youtube.com/");
        for (int i = 0; i < 400; i++) sb.append('a');
        assertNotNull(AnnounceKinds.checkUrl(sb.toString(), null, "Link"));
    }

    @Test
    void liveCereCreatorSiLinkPeDomeniulPotrivit() {
        List<String> soc = AnnounceKinds.DEFAULT_SOCIAL;
        assertNotNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, live("", "https://twitch.tv/x"), soc));
        assertNotNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, live("Ana", "https://youtube.com/x"), soc));
        assertNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, live("Ana", "https://www.twitch.tv/ana"), soc));
        assertNull(AnnounceKinds.validate(Kind.KICK_LIVE, live("Ana", "https://kick.com/ana"), soc));
    }

    @Test
    void socialMediaAcceptaLinkPeListaSauFaraLink() {
        List<String> soc = AnnounceKinds.DEFAULT_SOCIAL;
        assertNull(AnnounceKinds.validate(Kind.SOCIAL_MEDIA, live("", ""), soc));
        assertNull(AnnounceKinds.validate(Kind.SOCIAL_MEDIA, live("", "https://www.instagram.com/p/xyz"), soc));
        assertNotNull(AnnounceKinds.validate(Kind.SOCIAL_MEDIA, live("", "https://exemplu.ro/p"), soc));
    }

    @Test
    void tipurileFaraLinkRefuzaUrl() {
        assertNotNull(AnnounceKinds.validate(Kind.MAINTENANCE, live("", "https://youtube.com/x"), AnnounceKinds.DEFAULT_SOCIAL));
        assertNull(AnnounceKinds.validate(Kind.MAINTENANCE, live("", ""), AnnounceKinds.DEFAULT_SOCIAL));
    }

    @Test
    void thumbnailTrebuieHttps() {
        Live l = live("Ana", "https://twitch.tv/ana");
        l.thumb = "http://img.example.com/a.jpg";
        assertNotNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, l, AnnounceKinds.DEFAULT_SOCIAL));
        l.thumb = "https://img.example.com/a.jpg";
        assertNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, l, AnnounceKinds.DEFAULT_SOCIAL));
    }

    @Test
    void trebuieAlesaCelPutOODestinatie() {
        Live l = live("Ana", "https://twitch.tv/ana");
        l.toMc = false;
        l.toDiscord = false;
        assertNotNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, l, AnnounceKinds.DEFAULT_SOCIAL));
        l.toDiscord = true;
        assertNull(AnnounceKinds.validate(Kind.TWITCH_LIVE, l, AnnounceKinds.DEFAULT_SOCIAL));
    }

    @Test
    void cheiaDeDeduplicareNormalizeazaLinkul() {
        Live a = live("Ana", "https://www.twitch.tv/Ana/");
        Live b = live("Alt nume", "https://twitch.tv/ana");
        assertEquals(AnnounceKinds.dedupKey(Kind.TWITCH_LIVE, a), AnnounceKinds.dedupKey(Kind.TWITCH_LIVE, b));
        Live y1 = live("X", "https://www.youtube.com/watch?v=AAA&t=5");
        Live y2 = live("X", "https://youtube.com/watch?v=AAA");
        Live y3 = live("X", "https://youtube.com/watch?v=BBB");
        assertEquals(AnnounceKinds.dedupKey(Kind.YOUTUBE_LIVE, y1), AnnounceKinds.dedupKey(Kind.YOUTUBE_LIVE, y2));
        assertNotEquals(AnnounceKinds.dedupKey(Kind.YOUTUBE_LIVE, y1), AnnounceKinds.dedupKey(Kind.YOUTUBE_LIVE, y3));
    }

    @Test
    void idulTransmisiuniiAreIntaietate() {
        Live a = live("Ana", "https://twitch.tv/ana");
        a.streamId = "123";
        Live b = live("Ana", "https://twitch.tv/altceva");
        b.streamId = "123";
        assertEquals(AnnounceKinds.dedupKey(Kind.TWITCH_LIVE, a), AnnounceKinds.dedupKey(Kind.TWITCH_LIVE, b));
    }

    @Test
    void dedupBlocheazaPanaLaEliberareSauExpirare() {
        Dedup d = new Dedup();
        assertTrue(d.acquire("k", 1000, 5000));
        assertFalse(d.acquire("k", 2000, 5000));
        assertTrue(d.held("k", 2000));
        d.release("k");
        assertTrue(d.acquire("k", 2500, 5000));
        assertFalse(d.acquire("k", 7000, 5000));
        assertTrue(d.acquire("k", 7501, 5000));
    }

    @Test
    void mesajulImplicitDoarLaLive() {
        assertTrue(Kind.TWITCH_LIVE.defaultText("Ana").contains("Ana"));
        assertEquals("", Kind.MAINTENANCE.defaultText("Ana"));
    }

    @Test
    void curataCaracterele() {
        assertFalse(AnnounceKinds.clean("Ana§cMaria", 50).contains("§"));
        assertEquals("Ana Maria", AnnounceKinds.clean("Ana\nMaria", 50));
        assertEquals("abc", AnnounceKinds.clean("abcdef", 3));
    }
}
