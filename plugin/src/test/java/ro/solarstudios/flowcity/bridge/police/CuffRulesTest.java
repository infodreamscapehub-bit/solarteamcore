package ro.solarstudios.flowcity.bridge.police;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CuffRulesTest {
    @Test
    void escortLimitIsOneByDefault() {
        assertTrue(CuffRules.canStartEscort(0, 1));
        assertFalse(CuffRules.canStartEscort(1, 1));
        assertFalse(CuffRules.canStartEscort(1, 0));
        assertTrue(CuffRules.canStartEscort(1, 2));
    }

    @Test
    void releaseNeedsRightOrKeyOrStaffOverride() {
        assertTrue(CuffRules.releaseAllowed(true, false, false, false));
        assertTrue(CuffRules.releaseAllowed(false, true, false, false));
        assertFalse(CuffRules.releaseAllowed(false, false, false, false));
        assertFalse(CuffRules.releaseAllowed(false, false, true, false));
        assertTrue(CuffRules.releaseAllowed(false, false, true, true));
    }

    @Test
    void neverSeatsSuspectInDriverSeat() {
        assertEquals(1, CuffRules.pickSeat(4, Collections.<Integer>emptySet()));
        assertEquals(1, CuffRules.pickSeat(2, new HashSet<Integer>(Arrays.asList(0))));
        assertEquals(-1, CuffRules.pickSeat(1, Collections.<Integer>emptySet()));
        assertEquals(-1, CuffRules.pickSeat(2, new HashSet<Integer>(Arrays.asList(0, 1))));
        Set<Integer> occ = new HashSet<Integer>(Arrays.asList(0, 1, 2));
        assertEquals(3, CuffRules.pickSeat(4, occ));
    }

    @Test
    void vehicleTypeFilter() {
        assertTrue(CuffRules.vehicleAllowed("vehicle:sports_car", Collections.<String>emptyList()));
        assertTrue(CuffRules.vehicleAllowed("vehicle:sports_car", Arrays.asList("SPORTS")));
        assertFalse(CuffRules.vehicleAllowed("vehicle:bicycle", Arrays.asList("car")));
        assertFalse(CuffRules.vehicleAllowed(null, Arrays.asList("car")));
    }

    @Test
    void rangeIsSquared() {
        assertTrue(CuffRules.inRange(15.9, 4));
        assertFalse(CuffRules.inRange(16.1, 4));
    }

    @Test
    void newPermissionNodesAliasLegacy() {
        assertTrue(PolicePerms.has(n -> n.equals("flowcity.politie.officer"), PolicePerms.CUFFS));
        assertTrue(PolicePerms.has(n -> n.equals("flowcity.police.handcuffs.release"), PolicePerms.RELEASE));
        assertTrue(PolicePerms.has(n -> n.equals("flowcity.police.*"), PolicePerms.ESCORT));
        assertTrue(PolicePerms.has(n -> n.equals("flowcity.mdt.admin"), PolicePerms.BODYCAM_MANAGE));
        assertFalse(PolicePerms.has(n -> false, PolicePerms.CUFFS));
        assertFalse(PolicePerms.has(n -> n.equals("flowcity.politie.officer"), PolicePerms.BODYCAM_MANAGE));
    }
}
