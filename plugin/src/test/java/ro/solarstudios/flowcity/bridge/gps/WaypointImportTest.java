package ro.solarstudios.flowcity.bridge.gps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** Importul fisierului real de waypoint-uri Xaero al serverului (src/test/resources/waypoints-flowcity.txt). */
class WaypointImportTest {
    private static WaypointImport.Result read(NameRules rules) throws Exception {
        File f = new File(WaypointImportTest.class.getResource("/waypoints-flowcity.txt").toURI());
        return WaypointImport.read(f, rules);
    }

    private static GpsStore store() throws Exception {
        File dir = Files.createTempDirectory("gpsimp").toFile();
        new File(dir, "gps").mkdirs();
        return new GpsStore(dir, Logger.getLogger("test"));
    }

    private static WaypointImport.Entry find(WaypointImport.Result r, String name, double x) {
        for (WaypointImport.Entry e : r.entries) if (e.name.equals(name) && e.x == x) return e;
        return null;
    }

    @Test
    void allThirtyTwoWaypointsAreReadAndNoneIsRejected() throws Exception {
        WaypointImport.Result r = read(NameRules.of(null));
        assertEquals(32, r.entries.size());
        assertEquals(0, r.bad, "linia cu Y=~ nu mai e respinsa");
        assertEquals(0, r.duplicates);
    }

    @Test
    void tildeHeightIsKeptAsUnknownNotRejected() throws Exception {
        WaypointImport.Result r = read(NameRules.of(null));
        WaypointImport.Entry h = find(r, "hotel", 435);
        assertNotNull(h);
        assertFalse(h.hasY);
        assertEquals(261d, h.z);
        WaypointImport.Entry h2 = find(r, "hotel", 137);
        assertTrue(h2.hasY);
        assertEquals(185d, h2.y);
    }

    @Test
    void parseYHandlesTildeAndGarbage() {
        assertTrue(Double.isNaN(WaypointImport.parseY("~")));
        assertTrue(Double.isNaN(WaypointImport.parseY("")));
        assertTrue(Double.isNaN(WaypointImport.parseY("abc")));
        assertEquals(64d, WaypointImport.parseY(" 64 "));
    }

    @Test
    void namesMapToCategories() {
        NameRules r = NameRules.of(null);
        assertEquals("SPITAL", r.match("SPITAL"));
        assertEquals("HOTEL", r.match("hotel"));
        assertEquals("APARTAMENT", r.match("bloc turn"));
        assertEquals("APARTAMENT", r.match("blocuri RO"));
        assertEquals("APARTAMENT", r.match("bloc prezidential 2"));
        assertEquals("APARTAMENT", r.match("penhouse"));
        assertEquals("APARTAMENT", r.match("penthouse"));
        assertEquals("PARCARE", r.match("parcare subterana"));
        assertEquals("METROU", r.match("metrou1"));
        assertEquals("METROU", r.match("metro"));
        assertEquals("GARA", r.match("gara"));
        assertEquals("GARAJ", r.match("garaj"));
        assertEquals("PETSHOP", r.match("petshop"));
        assertEquals("SUPERMARKET", r.match("market"));
        assertEquals("FASTFOOD", r.match("kfc"));
        assertEquals("AEROPORT", r.match("aeroport"));
        assertEquals("MOBILA", r.match("IKEA"));
        assertEquals("BIROURI", r.match("OFFICE"));
        assertEquals("PRIMARIE", r.match("primarie"));
        assertEquals("ELECTRONICE", r.match("iStyle"));
        assertEquals("", r.match("PLOTURI"));
        assertEquals("", r.match("CARTIER"));
    }

    @Test
    void smallCapsAndDiacriticsStillMatch() {
        NameRules r = NameRules.of(null);
        assertEquals("BANCA", r.match("ʙᴀɴᴄᴀ"));
        assertEquals("PRIMARIE", r.match("Primărie"));
    }

    @Test
    void customRulesWinOverDefaults() {
        NameRules r = NameRules.of(java.util.Arrays.asList("hotel=MOTEL", "gresit", "=X", "ploturi=CASA"));
        assertEquals("MOTEL", r.match("hotel"));
        assertEquals("CASA", r.match("PLOTURI"));
        assertEquals("HOTEL", NameRules.of(null).match("hotel"));
    }

    @Test
    void importKeepsDuplicateNamesAtDifferentPlaces() throws Exception {
        GpsStore st = store();
        WaypointApply.Stats s = WaypointApply.apply(st, read(NameRules.of(null)).entries);
        assertEquals(32, s.added);
        assertEquals(0, s.skipped);
        assertEquals(32, st.locs.size());
        int hotels = 0;
        List<String> ids = new ArrayList<>();
        for (GpsStore.Loc l : st.locs) {
            assertFalse(ids.contains(l.id), "id duplicat " + l.id);
            ids.add(l.id);
            if (l.name.equals("hotel")) {
                hotels++;
                assertEquals("HOTEL", l.cat);
            }
        }
        assertEquals(4, hotels);
    }

    @Test
    void importSetsCategoryHeightAndColor() throws Exception {
        GpsStore st = store();
        WaypointApply.Stats s = WaypointApply.apply(st, read(NameRules.of(null)).entries);
        assertEquals(1, s.noY);
        assertEquals(2, s.generic, "doar PLOTURI si CARTIER ramana fara categorie recunoscuta");
        GpsStore.Loc spital = st.loc("spital");
        assertNotNull(spital);
        assertEquals("SPITAL", spital.cat);
        assertTrue(spital.hasY);
        assertEquals(37, spital.y);
        assertEquals(1213d, spital.x);
        assertEquals(-258d, spital.z);
        // culoarea 19 e in afara paletei -> mosteneste culoarea categoriei
        assertEquals("", spital.color);
        // culoarea 1 (albastru) din paleta se pastreaza
        GpsStore.Loc turn = st.loc("bloc_turn");
        assertNotNull(turn);
        assertEquals("#0000AA", turn.color);
        GpsStore.Loc ploturi = st.loc("ploturi");
        assertEquals(WaypointApply.DEFAULT_CAT_NAME, st.cat(ploturi.cat).name);
        for (GpsStore.Loc l : st.locs) assertNotNull(st.cat(l.cat), "categorie lipsa pentru " + l.name);
    }

    @Test
    void secondImportIsIdempotent() throws Exception {
        GpsStore st = store();
        WaypointApply.apply(st, read(NameRules.of(null)).entries);
        int cats = st.cats.size();
        WaypointApply.Stats s2 = WaypointApply.apply(st, read(NameRules.of(null)).entries);
        assertEquals(0, s2.added);
        assertEquals(32, s2.skipped);
        assertEquals(32, st.locs.size());
        assertEquals(cats, st.cats.size());
    }

    @Test
    void rawFileHasThirtyTwoWaypointLines() throws Exception {
        long n = Files.readAllLines(Paths.get(WaypointImportTest.class.getResource("/waypoints-flowcity.txt").toURI()))
            .stream().filter(l -> l.startsWith("waypoint:")).count();
        assertEquals(32, n);
    }
}
