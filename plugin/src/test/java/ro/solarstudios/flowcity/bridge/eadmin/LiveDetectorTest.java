package ro.solarstudios.flowcity.bridge.eadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Platform;

class LiveDetectorTest {
    @Test
    void twitchLiveEParsat() {
        String json = "{\"data\":[{\"id\":\"4242\",\"user_login\":\"ana\",\"user_name\":\"Ana\",\"game_name\":\"GTA V\",\"type\":\"live\","
            + "\"title\":\"Roleplay\",\"thumbnail_url\":\"https://static-cdn.jtvnw.net/previews-ttv/live_user_ana-{width}x{height}.jpg\"}]}";
        LiveDetector.Found f = LiveDetector.parseTwitch(json, "ana");
        assertNotNull(f);
        assertEquals("4242", f.streamId);
        assertEquals("Ana", f.creator);
        assertEquals("https://www.twitch.tv/ana", f.url);
        assertEquals("https://static-cdn.jtvnw.net/previews-ttv/live_user_ana-320x180.jpg", f.thumb);
        assertEquals(Platform.TWITCH, f.platform);
    }

    @Test
    void twitchOfflineSauGol() {
        assertNull(LiveDetector.parseTwitch("{\"data\":[]}", "ana"));
        assertNull(LiveDetector.parseTwitch("{}", "ana"));
        assertNull(LiveDetector.parseTwitch("{\"data\":[{\"id\":\"1\",\"type\":\"\"}]}", "ana"));
    }

    @Test
    void youtubeLiveEParsat() {
        String json = "{\"items\":[{\"id\":{\"kind\":\"youtube#video\",\"videoId\":\"abc123\"},\"snippet\":{\"title\":\"Live acum\","
            + "\"channelTitle\":\"Canal\",\"thumbnails\":{\"medium\":{\"url\":\"https://i.ytimg.com/vi/abc123/mqdefault_live.jpg\"}}}}]}";
        LiveDetector.Found f = LiveDetector.parseYoutube(json);
        assertNotNull(f);
        assertEquals("abc123", f.streamId);
        assertEquals("https://www.youtube.com/watch?v=abc123", f.url);
        assertEquals("Canal", f.creator);
        assertTrue(f.thumb.startsWith("https://i.ytimg.com/"));
    }

    @Test
    void youtubeFaraRezultate() {
        assertNull(LiveDetector.parseYoutube("{\"items\":[]}"));
        assertNull(LiveDetector.parseYoutube("{\"error\":{}}"));
        assertNull(LiveDetector.parseYoutube("{\"items\":[{\"id\":{}}]}"));
    }

    @Test
    void tokenulTwitchAreExpirare() {
        long[] until = new long[1];
        String t = LiveDetector.parseTwitchToken("{\"access_token\":\"tok\",\"expires_in\":3600}", 1000, until);
        assertEquals("tok", t);
        assertTrue(until[0] > 1000 && until[0] < 1000 + 3600_000L);
        assertEquals("", LiveDetector.parseTwitchToken("{}", 0, new long[1]));
    }

    @Test
    void conturileSuntValidate() {
        assertTrue(LiveDetector.validAccount(Platform.TWITCH, "ana_stream"));
        assertFalse(LiveDetector.validAccount(Platform.TWITCH, "a b"));
        assertFalse(LiveDetector.validAccount(Platform.TWITCH, "../x"));
        assertTrue(LiveDetector.validAccount(Platform.YOUTUBE, "UCabcdefghijklmnopqrstuv"));
        assertFalse(LiveDetector.validAccount(Platform.YOUTUBE, "canalulmeu"));
        assertFalse(LiveDetector.validAccount(Platform.KICK, "ana"));
    }

    @Test
    void doarTwitchSiYoutubeSuntDetectateAutomat() {
        assertTrue(LiveDetector.supported(Platform.TWITCH));
        assertTrue(LiveDetector.supported(Platform.YOUTUBE));
        assertFalse(LiveDetector.supported(Platform.TIKTOK));
        assertFalse(LiveDetector.supported(Platform.KICK));
    }

    @Test
    void sfarsitulSeConfirmaLaDouaVerificari() {
        LiveDetector d = new LiveDetector(new LiveDetector.Cfg() {
            public String twitchClientId() {
                return "";
            }

            public String twitchClientSecret() {
                return "";
            }

            public String youtubeKey() {
                return "";
            }
        });
        assertFalse(d.confirmEnded(Platform.TWITCH, true));
        assertTrue(d.confirmEnded(Platform.TWITCH, true));
        assertFalse(d.confirmEnded(Platform.TWITCH, false));
        assertFalse(d.confirmEnded(Platform.TWITCH, true));
    }

    @Test
    void adresePrivateSuntRefuzate() throws Exception {
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("127.0.0.1")));
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("10.0.0.5")));
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("192.168.1.1")));
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("169.254.169.254")));
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("100.64.1.1")));
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("::1")));
        assertFalse(AnnounceNet.publicAddress(InetAddress.getByName("fd00::1")));
        assertTrue(AnnounceNet.publicAddress(InetAddress.getByName("8.8.8.8")));
    }

    @Test
    void webhookDiscordValid() {
        assertTrue(AnnounceNet.isDiscordWebhook("https://discord.com/api/webhooks/123/abc"));
        assertTrue(AnnounceNet.isDiscordWebhook("https://discordapp.com/api/webhooks/123/abc"));
        assertFalse(AnnounceNet.isDiscordWebhook("http://discord.com/api/webhooks/123/abc"));
        assertFalse(AnnounceNet.isDiscordWebhook("https://evil.com/api/webhooks/123/abc"));
        assertFalse(AnnounceNet.isDiscordWebhook("https://discord.com/other"));
        assertFalse(AnnounceNet.isDiscordWebhook(""));
    }

    @Test
    void imaginileInvalideSuntRefuzate() throws Exception {
        assertNull(AnnounceNet.reencode(new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13}));
        assertNull(AnnounceNet.reencode("<html>not an image at all</html>".getBytes("UTF-8")));
    }
}
