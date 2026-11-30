package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.menu.JoinGate.Decision;

class JoinGateTest {
    private static Set<Decision> none() {
        return EnumSet.noneOf(Decision.class);
    }

    @Test
    void connectsWhenEverythingIsFineOrUnknown() {
        assertEquals(Decision.CONNECT, JoinGate.decide(true, true, false, false, false, none()));
        assertEquals(Decision.CONNECT, JoinGate.decide(false, false, false, false, false, none()));
    }

    @Test
    void offlineAsksOnceThenConnects() {
        assertEquals(Decision.CONFIRM_OFFLINE, JoinGate.decide(true, false, false, false, false, none()));
        Set<Decision> ign = none();
        ign.add(Decision.CONFIRM_OFFLINE);
        assertEquals(Decision.CONNECT, JoinGate.decide(true, false, false, false, false, ign));
    }

    @Test
    void updateIsOfferedAndIgnorableUnlessForced() {
        assertEquals(Decision.OFFER_UPDATE, JoinGate.decide(true, true, false, true, false, none()));
        Set<Decision> ign = none();
        ign.add(Decision.OFFER_UPDATE);
        assertEquals(Decision.CONNECT, JoinGate.decide(true, true, false, true, false, ign));
        assertEquals(Decision.REQUIRE_UPDATE, JoinGate.decide(true, true, false, true, true, ign));
    }

    @Test
    void versionMismatchComesAfterUpdateAndOffline() {
        assertEquals(Decision.CONFIRM_VERSION, JoinGate.decide(true, true, true, false, false, none()));
        assertEquals(Decision.OFFER_UPDATE, JoinGate.decide(true, true, true, true, false, none()));
    }
}
