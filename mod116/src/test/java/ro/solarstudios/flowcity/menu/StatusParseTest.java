package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class StatusParseTest {
    @Test
    void playersFromColoredStatus() {
        int[] p = StatusParse.players("§7" + 12 + "§8/§7" + 100);
        assertArrayEquals(new int[] {12, 100}, p);
        assertArrayEquals(new int[] {0, 50}, StatusParse.players(" 0 / 50 "));
    }

    @Test
    void playersInvalid() {
        assertNull(StatusParse.players(null));
        assertNull(StatusParse.players("Offline"));
        assertNull(StatusParse.players("3/0"));
    }

    @Test
    void qualityBands() {
        assertEquals(StatusParse.Quality.NONE, StatusParse.quality(-1));
        assertEquals(StatusParse.Quality.GOOD, StatusParse.quality(40));
        assertEquals(StatusParse.Quality.OK, StatusParse.quality(120));
        assertEquals(StatusParse.Quality.BAD, StatusParse.quality(400));
    }

    @Test
    void stateAndProtocol() {
        assertEquals(StatusParse.State.UNKNOWN, StatusParse.state(false, true));
        assertEquals(StatusParse.State.ONLINE, StatusParse.state(true, true));
        assertEquals(StatusParse.State.OFFLINE, StatusParse.state(true, false));
        assertFalse(StatusParse.protocolMismatch(0, 763));
        assertFalse(StatusParse.protocolMismatch(763, 763));
        assertTrue(StatusParse.protocolMismatch(762, 763));
    }

    @Test
    void versionAndMotd() {
        assertEquals("Arclight 1.20.1", StatusParse.version("§aArclight 1.20.1", 40));
        assertEquals(10, StatusParse.version(new String(new char[50]).replace((char) 0, (char) 120), 10).length());
        assertEquals("FlowCity", StatusParse.motdLine("\n§bFlowCity\nline2"));
    }

    @Test
    void joinGateOrder() {
        EnumSet<JoinGate.Decision> none = EnumSet.noneOf(JoinGate.Decision.class);
        assertEquals(JoinGate.Decision.CONNECT, JoinGate.decide(true, true, false, false, false, none));
        assertEquals(JoinGate.Decision.CONNECT, JoinGate.decide(false, false, false, false, false, none));
        assertEquals(JoinGate.Decision.CONFIRM_OFFLINE, JoinGate.decide(true, false, false, false, false, none));
        assertEquals(JoinGate.Decision.CONFIRM_VERSION, JoinGate.decide(true, true, true, false, false, none));
        assertEquals(JoinGate.Decision.OFFER_UPDATE, JoinGate.decide(true, true, true, true, false, none));
        EnumSet<JoinGate.Decision> ign = EnumSet.of(JoinGate.Decision.OFFER_UPDATE);
        assertEquals(JoinGate.Decision.CONFIRM_VERSION, JoinGate.decide(true, true, true, true, false, ign));
        // update obligatoriu nu poate fi ignorat
        assertEquals(JoinGate.Decision.REQUIRE_UPDATE, JoinGate.decide(true, true, false, true, true, ign));
    }
}
