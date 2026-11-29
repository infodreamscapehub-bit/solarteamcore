package ro.solarstudios.flowcity.bridge.auto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class AutoRulesTest {
    @Test
    void quoteAddsTaxOnVehicleAndOptionsOnly() {
        AutoRules.Quote q = AutoRules.quote(10000, 2000, 19, 150, 2500);
        assertEquals(2280, q.tax, 0.001);
        assertEquals(10000 + 2000 + 2280 + 150 + 2500, q.total, 0.001);
        assertEquals(5, q.lines.size());
    }

    @Test
    void quoteClampsNegativesAndRounds() {
        AutoRules.Quote q = AutoRules.quote(-5, 0, 150, -1, 0);
        assertEquals(0, q.total, 0.001);
        assertEquals(0.01, AutoRules.round(0.005), 0.0001);
    }

    @Test
    void plateFormats() {
        assertTrue(AutoRules.validPlate("fc-12-abc"));
        assertTrue(AutoRules.validPlate("B-123-XYZ"));
        assertFalse(AutoRules.validPlate("FC12ABC"));
        assertFalse(AutoRules.validPlate("FC-1-ABC"));
        assertFalse(AutoRules.validPlate("FC-12-AB1"));
        assertFalse(AutoRules.validPlate("FC-12-ABC; op"));
        assertFalse(AutoRules.validPlate(null));
    }

    @Test
    void generatedPlatesAreValid() {
        Random r = new Random(1);
        for (int i = 0; i < 200; i++) assertTrue(AutoRules.validPlate(AutoRules.randomPlate(r, "FC")));
    }

    @Test
    void categoriesPreferConfigThenPathThenFamily() {
        Map<String, String> byPath = new HashMap<>();
        byPath.put("sports_car", "SPORT");
        assertEquals("SUV", AutoRules.categoryFor("suv", "sports_car", "land", byPath));
        assertEquals("SPORT", AutoRules.categoryFor("", "sports_car", "land", byPath));
        assertEquals("SPECIAL", AutoRules.categoryFor(null, "x", "air", byPath));
        assertEquals("MOTORCYCLES", AutoRules.categoryFor("nonsense", "y", "bike", byPath));
        assertEquals("UTILITY", AutoRules.categoryFor(null, "z", "land", byPath));
    }
}
