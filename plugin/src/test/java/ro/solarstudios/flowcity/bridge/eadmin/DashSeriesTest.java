package ro.solarstudios.flowcity.bridge.eadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import org.junit.jupiter.api.Test;

class DashSeriesTest {
    @Test
    void emptyIsEmpty() {
        assertEquals(0, new DashSeries(5).toJson().size());
    }

    @Test
    void ringKeepsLatestInOrder() {
        DashSeries s = new DashSeries(3);
        for (int i = 1; i <= 5; i++) s.add(i * 1000L, i, 20);
        JsonArray a = s.toJson();
        assertEquals(3, a.size());
        assertEquals(3000L, a.get(0).getAsJsonArray().get(0).getAsLong());
        assertEquals(5, a.get(2).getAsJsonArray().get(1).getAsInt());
    }
}
