package ro.solarstudios.flowcity.bridge.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.items.RadioAccess.Verdict;

class RadioAccessTest {
    @Test
    void validRadioPasses() {
        assertEquals(Verdict.OK, RadioAccess.decide(true, Serials.Check.OK, true, false, true));
    }

    @Test
    void creativeRadioIsStampedForStaffOnly() {
        assertEquals(Verdict.STAMP, RadioAccess.decide(false, null, true, true, true));
        assertEquals(Verdict.UNREGISTERED, RadioAccess.decide(false, null, true, false, true));
    }

    @Test
    void stackIsNeverStamped() {
        assertEquals(Verdict.UNREGISTERED, RadioAccess.decide(false, null, true, true, false));
    }

    @Test
    void forgedAndRevokedAreRejectedEvenForStaff() {
        assertEquals(Verdict.FORGED, RadioAccess.decide(true, Serials.Check.UNKNOWN, true, true, true));
        assertEquals(Verdict.FORGED, RadioAccess.decide(true, Serials.Check.WRONG_ITEM, true, true, true));
        assertEquals(Verdict.REVOKED, RadioAccess.decide(true, Serials.Check.REVOKED, true, true, true));
    }

    @Test
    void noRadioAtAll() {
        assertEquals(Verdict.NONE, RadioAccess.decide(false, null, false, true, true));
    }

    @Test
    void messagesExplainHowToGetOne() {
        assertTrue(RadioAccess.message(Verdict.UNREGISTERED).contains("admin"));
        assertTrue(RadioAccess.message(Verdict.NONE).contains("magazin"));
        assertTrue(RadioAccess.message(Verdict.REVOKED).contains("revocat"));
    }
}
