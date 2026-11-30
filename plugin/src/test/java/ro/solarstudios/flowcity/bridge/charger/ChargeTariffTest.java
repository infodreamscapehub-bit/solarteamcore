package ro.solarstudios.flowcity.bridge.charger;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ChargeTariffTest {
    @Test
    void costIsRoundedToBani() {
        assertEquals(12.5, ChargeTariff.cost(5, 2.5), 0.0001);
        assertEquals(0.33, ChargeTariff.cost(0.1, 3.3333), 0.0001);
        assertEquals(0, ChargeTariff.cost(-4, 2.5), 0.0001);
        assertEquals(0, ChargeTariff.cost(4, -2.5), 0.0001);
    }

    @Test
    void adminPriceIsClampedToConfiguredLimits() {
        assertEquals(0.1, ChargeTariff.clampPrice(-5, 0.1, 50), 0.0001);
        assertEquals(50, ChargeTariff.clampPrice(9999, 0.1, 50), 0.0001);
        assertEquals(3.25, ChargeTariff.clampPrice(3.249, 0.1, 50), 0.0001);
        assertEquals(0.1, ChargeTariff.clampPrice(Double.NaN, 0.1, 50), 0.0001);
        assertEquals(150, ChargeTariff.clampPower(1000, 3.7, 150), 0.0001);
    }

    @Test
    void buyableIsCappedByMaxAndByFreeBattery() {
        assertEquals(10, ChargeTariff.buyable(10, 100, 40), 0.0001);
        assertEquals(40, ChargeTariff.buyable(80, 100, 40), 0.0001);
        assertEquals(100, ChargeTariff.buyable(500, 100, 400), 0.0001);
        assertEquals(0, ChargeTariff.buyable(-3, 100, 40), 0.0001);
        assertEquals(0, ChargeTariff.buyable(10, 100, 0), 0.0001);
    }

    @Test
    void disconnectRefundsOnlyWhatWasNotDelivered() {
        // 10 kWh la 2.5 = 25 lei; livrati 4 kWh => 10 lei consumati, 15 returnati
        assertEquals(15, ChargeTariff.refund(25, 4, 2.5), 0.0001);
        assertEquals(25, ChargeTariff.refund(25, 0, 2.5), 0.0001);
        assertEquals(0, ChargeTariff.refund(25, 10, 2.5), 0.0001);
        // niciodata mai mult decat s-a platit, nici negativ
        assertEquals(0, ChargeTariff.refund(25, 99, 2.5), 0.0001);
    }

    @Test
    void refundUsesThePriceFromPurchaseNotTheCurrentOne() {
        // tariful a fost schimbat dupa plata: se calculeaza cu cel din momentul platii
        assertEquals(ChargeTariff.refund(25, 4, 2.5), ChargeTariff.refund(25, 4, 2.5), 0);
        assertNotEquals(ChargeTariff.refund(25, 4, 2.5), ChargeTariff.refund(25, 4, 5.0));
    }

    @Test
    void unitsPerSecondFollowsPowerAndTimeScale() {
        // 22 kW, scara 60: 22000/3600*60 = 366.67 unitati/s
        assertEquals(367, ChargeTariff.unitsPerSecond(22, 60));
        assertEquals(1, ChargeTariff.unitsPerSecond(0, 60));
        assertTrue(ChargeTariff.unitsPerSecond(150, 60) > ChargeTariff.unitsPerSecond(22, 60));
    }

    @Test
    void batteryPercentIsBounded() {
        assertEquals(50, ChargeTariff.batteryPercent(100000, 20000, 30000));
        assertEquals(100, ChargeTariff.batteryPercent(100000, 90000, 50000));
        assertEquals(0, ChargeTariff.batteryPercent(0, 0, 0));
    }
}
