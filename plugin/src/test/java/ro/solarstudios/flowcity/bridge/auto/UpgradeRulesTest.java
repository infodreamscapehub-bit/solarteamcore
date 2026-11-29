package ro.solarstudios.flowcity.bridge.auto;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class UpgradeRulesTest {
    private static final UpgradeRules.Prices PRICES = new UpgradeRules.Prices() {
        public double paint() {
            return 1500;
        }

        public double rim() {
            return 700;
        }

        public double engine(String tier) {
            switch (tier) {
                case "iron": return 0;
                case "gold": return 10000;
                case "diamond": return 25000;
                default: return 60000;
            }
        }

        public double wheels(String type) {
            return "sports".equals(type) ? 4000 : 500;
        }

        public double cosmetic(String slot, String model) {
            return 800;
        }

        public double plate() {
            return 2500;
        }
    };

    private static VehCaps caps() {
        JsonObject o = new JsonParser().parse("{\"type\":\"vehicle:sports_car\",\"canPaint\":true,\"canWheels\":true,\"hasEngine\":true,"
            + "\"engineFamily\":\"large\",\"tiers\":[{\"name\":\"iron\",\"power\":1.0,\"addSpeed\":0},{\"name\":\"gold\",\"power\":1.15,\"addSpeed\":1},"
            + "{\"name\":\"diamond\",\"power\":1.3,\"addSpeed\":2},{\"name\":\"netherite\",\"power\":1.5,\"addSpeed\":3}],"
            + "\"wheelTypes\":[{\"id\":\"standard\"},{\"id\":\"sports\"},{\"id\":\"off_road\"}],"
            + "\"cosmetics\":{\"vehicle:spoiler\":[\"vehicle:item/spoiler\"]}}").getAsJsonObject();
        return VehCaps.from(o);
    }

    private static VehCfg now() {
        VehCfg c = new VehCfg();
        c.color = 0xFFFFFF;
        c.engine = "iron";
        c.wheels = "standard";
        return c;
    }

    @Test
    void engineUpgradeCostIsTheDifference() {
        VehCfg w = new VehCfg();
        w.engine = "diamond";
        UpgradeRules.Result r = UpgradeRules.evaluate(caps(), now(), w, PRICES);
        assertNull(r.error);
        assertEquals(25000, r.parts, 0.001);
        assertTrue(r.advanced);
        VehCfg cur = now();
        cur.engine = "gold";
        assertEquals(15000, UpgradeRules.evaluate(caps(), cur, w, PRICES).parts, 0.001);
    }

    @Test
    void downgradeIsFreeButAllowed() {
        VehCfg cur = now();
        cur.engine = "diamond";
        VehCfg w = new VehCfg();
        w.engine = "iron";
        UpgradeRules.Result r = UpgradeRules.evaluate(caps(), cur, w, PRICES);
        assertNull(r.error);
        assertEquals(0, r.parts, 0.001);
    }

    @Test
    void unsupportedThingsAreRejected() {
        VehCaps c = caps();
        c.canPaint = false;
        VehCfg w = new VehCfg();
        w.color = 0xFF0000;
        assertNotNull(UpgradeRules.evaluate(c, now(), w, PRICES).error);

        c = caps();
        c.hasEngine = false;
        w = new VehCfg();
        w.engine = "gold";
        assertNotNull(UpgradeRules.evaluate(c, now(), w, PRICES).error);

        c = caps();
        w = new VehCfg();
        w.wheels = "racing";
        assertNotNull(UpgradeRules.evaluate(c, now(), w, PRICES).error);

        w = new VehCfg();
        w.cosm.put("vehicle:wings", "vehicle:item/x");
        assertNotNull(UpgradeRules.evaluate(c, now(), w, PRICES).error);

        w = new VehCfg();
        w.cosm.put("vehicle:spoiler", "vehicle:item/fake");
        assertNotNull(UpgradeRules.evaluate(c, now(), w, PRICES).error);
    }

    @Test
    void unchangedCostsNothing() {
        VehCfg w = new VehCfg();
        w.color = 0xFFFFFF;
        w.engine = "iron";
        w.wheels = "standard";
        UpgradeRules.Result r = UpgradeRules.evaluate(caps(), now(), w, PRICES);
        assertNull(r.error);
        assertTrue(r.empty());
    }

    @Test
    void combinedChangesSum() {
        VehCfg w = new VehCfg();
        w.color = 0x112233;
        w.wheels = "sports";
        w.cosm.put("vehicle:spoiler", "vehicle:item/spoiler");
        UpgradeRules.Result r = UpgradeRules.evaluate(caps(), now(), w, PRICES);
        assertNull(r.error);
        assertEquals(1500 + 4000 + 800, r.parts, 0.001);
        assertFalse(r.advanced);
    }

    @Test
    void invoiceTotals() {
        UpgradeRules.Invoice i = UpgradeRules.invoice(10000, 1500, 19);
        assertEquals(10000, i.parts, 0.001);
        assertEquals(1500, i.labour, 0.001);
        assertEquals(2185, i.tax, 0.001);
        assertEquals(13685, i.total, 0.001);
    }

    @Test
    void engineLevels() {
        assertEquals(1, UpgradeRules.engineLevel("iron"));
        assertEquals(4, UpgradeRules.engineLevel("netherite"));
        assertEquals(0, UpgradeRules.engineLevel("wood"));
    }

    @Test
    void cfgCleansUnsafeIds() {
        JsonObject o = new JsonParser().parse("{\"engine\":\"gold; op me\",\"wheels\":\"sports\",\"plate\":\"fc-12-abc\"}").getAsJsonObject();
        VehCfg c = VehCfg.from(o);
        assertEquals("", c.engine);
        assertEquals("sports", c.wheels);
        assertEquals("FC-12-ABC", c.plate);
    }
}
