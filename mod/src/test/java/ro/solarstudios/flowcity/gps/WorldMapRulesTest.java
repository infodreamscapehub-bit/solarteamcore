package ro.solarstudios.flowcity.gps;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WorldMapRulesTest {
    @Test
    void categoriesFromIcons() {
        assertEquals("personal", WorldMapRules.catOfIcon("pin"));
        assertEquals("personal", WorldMapRules.catOfIcon("necunoscut"));
        assertEquals("personal", WorldMapRules.catOfIcon(null));
        assertEquals("police", WorldMapRules.catOfIcon("police"));
        assertEquals("smurd", WorldMapRules.catOfIcon("ambulance"));
        assertEquals("hospital", WorldMapRules.catOfIcon("pharmacy"));
        assertEquals("shop", WorldMapRules.catOfIcon("mall"));
        assertEquals("other", WorldMapRules.catOfIcon("fuel"));
    }

    @Test
    void everyCategoryIconMapsBack() {
        for (int c = 0; c < WorldMapRules.CAT_IDS.length; c++) {
            for (String icon : WorldMapRules.CAT_ICONS[c]) {
                assertEquals(WorldMapRules.CAT_IDS[c], WorldMapRules.catOfIcon(icon), icon);
            }
        }
    }

    @Test
    void locCategories() {
        assertEquals("smurd", WorldMapRules.catOfLoc("SMURD_BAZA", "pin", "other"));
        assertEquals("smurd", WorldMapRules.catOfLoc("X", "ambulance", "hospital"));
        assertEquals("police", WorldMapRules.catOfLoc("POLITIE", "pin", "police"));
        assertEquals("shop", WorldMapRules.catOfLoc("MAGAZIN", "shop", "shop"));
        assertEquals("other", WorldMapRules.catOfLoc("", "bank", "other"));
    }

    @Test
    void zoomAndCoords() {
        assertEquals(0.12f, WorldMapRules.clampZoom(0.01f));
        assertEquals(6f, WorldMapRules.clampZoom(50f));
        assertEquals(2f, WorldMapRules.clampZoom(2f));
        assertEquals(-12.5, WorldMapRules.parseCoord(" -12,5 "));
        assertNull(WorldMapRules.parseCoord("abc"));
        assertNull(WorldMapRules.parseCoord(""));
        assertNull(WorldMapRules.parseCoord("1e12"));
        assertNull(WorldMapRules.parseCoord("NaN"));
    }
}
