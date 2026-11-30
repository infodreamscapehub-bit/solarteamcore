package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class NewsSourceTest {
    @Test
    void parsesListAndObjectForms() {
        List<NewsSource.Item> a = NewsSource.parseJson("[{\"title\":\"Salut\",\"date\":\"2026-11-30\",\"text\":\"Bun venit\"},{\"foo\":1}]");
        assertEquals(1, a.size());
        assertEquals("Salut", a.get(0).title);
        assertEquals(1, NewsSource.parseJson("{\"items\":[{\"title\":\"X\"}]}").size());
        assertTrue(NewsSource.parseJson("garbage").isEmpty());
    }

    @Test
    void realSourcesOnly() {
        assertNull(NewsSource.fromMotd(""));
        assertNull(NewsSource.fromUpdate(0, Arrays.asList("x")));
        assertNull(NewsSource.fromUpdate(5, Arrays.asList(" ")));
        assertEquals("Update #7", NewsSource.fromUpdate(7, Arrays.asList("Fix 1", "Fix 2")).title);
        assertEquals("Fix 1\nFix 2", NewsSource.fromUpdate(7, Arrays.asList("Fix 1", "Fix 2")).text);
    }

    @Test
    void mergeKeepsOrderAndSkipsNulls() {
        List<NewsSource.Item> local = NewsSource.parseJson("[{\"title\":\"A\"}]");
        List<NewsSource.Item> m = NewsSource.merge(local, NewsSource.fromMotd("§aHello"), null);
        assertEquals(2, m.size());
        assertEquals("MOTD", m.get(1).source);
    }
}
