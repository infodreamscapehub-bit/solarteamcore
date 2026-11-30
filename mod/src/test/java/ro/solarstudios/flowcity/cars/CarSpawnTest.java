package ro.solarstudios.flowcity.cars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarSpawnTest {
    @Test
    void firstCandidateIsExactSpot() {
        double[][] c = CarSpawn.candidates(10, 64, -5);
        assertArrayEquals(new double[] {10, 64, -5}, c[0]);
    }

    @Test
    void searchesRingsAndUp() {
        double[][] c = CarSpawn.candidates(0, 0, 0);
        // 2 de baza + inele 8+16+24+32 + 2 in sus
        assertEquals(2 + 80 + 2, c.length);
        assertTrue(c[c.length - 1][1] == 2);
    }
}
