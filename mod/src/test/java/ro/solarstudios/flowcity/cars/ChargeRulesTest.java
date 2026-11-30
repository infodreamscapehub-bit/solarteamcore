package ro.solarstudios.flowcity.cars;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ChargeRulesTest {
    @Test
    void speedScalesWithPowerAndTime() {
        assertEquals(22000.0 / 3600.0 * 60, ChargeRules.unitsPerSecond(22, 60), 1e-6);
        assertEquals(0, ChargeRules.unitsPerSecond(0, 60), 0);
        assertEquals(0, ChargeRules.unitsPerSecond(22, 0), 0);
        assertEquals(10f, ChargeRules.unitsPerTick(200), 1e-6);
    }

    @Test
    void incrementNeverExceedsPaidOrBatteryRoom() {
        assertEquals(5f, ChargeRules.increment(1000, 0, 1000, 5), 1e-6);
        assertEquals(3f, ChargeRules.increment(1000, 997, 1000, 5), 1e-6);   // a ramas putin din ce s-a platit
        assertEquals(2f, ChargeRules.increment(1000, 0, 2, 5), 1e-6);        // bateria aproape plina
        assertEquals(0f, ChargeRules.increment(1000, 1000, 1000, 5), 1e-6);
        assertEquals(0f, ChargeRules.increment(1000, 1200, 1000, 5), 1e-6);
    }

    @Test
    void chargingSimulationDeliversExactlyWhatWasBought() {
        float bought = 1000, delivered = 0, perTick = ChargeRules.unitsPerTick(180);
        int ticks = 0;
        while (delivered < bought && ticks < 100000) {
            delivered += ChargeRules.increment(bought, delivered, 5000, perTick);
            ticks++;
        }
        assertEquals(bought, delivered, 0.01f);
        assertTrue(ticks > 100 && ticks < 130);
    }

    @Test
    void connectRequiresRangeAndStandstill() {
        assertTrue(ChargeRules.canConnect(3, 0));
        assertFalse(ChargeRules.canConnect(8, 0));
        assertFalse(ChargeRules.canConnect(3, 0.5));
    }

    @Test
    void disconnectsWhenVehicleLeavesRangeOrMovesOrDisappears() {
        assertNull(ChargeRules.disconnectReason(true, true, 3, 0, 5));
        assertNotNull(ChargeRules.disconnectReason(true, true, 9, 0, 5));      // s-a indepartat
        assertNotNull(ChargeRules.disconnectReason(true, true, 3, 0.4, 5));    // a pornit
        assertNotNull(ChargeRules.disconnectReason(false, true, 0, 0, 5));     // a disparut
        assertNotNull(ChargeRules.disconnectReason(true, false, 3, 0, 5));     // incarcator distrus
        assertNotNull(ChargeRules.disconnectReason(true, true, 3, 0, 40));     // jucatorul prea departe
    }

    @Test
    void distanceToBoxIsZeroInsideAndEuclideanOutside() {
        assertEquals(0, ChargeRules.distanceToBox(1, 1, 1, 0, 0, 0, 2, 2, 2), 1e-9);
        assertEquals(3, ChargeRules.distanceToBox(5, 1, 1, 0, 0, 0, 2, 2, 2), 1e-9);
        assertEquals(5, ChargeRules.distanceToBox(5, 6, 1, 0, 0, 0, 2, 2, 2), 1e-9);
    }
}
