package ro.solarstudios.flowcity.bridge.hype;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AtmPinRulesTest {
    @Test
    void formatAndWeak() {
        assertTrue(AtmPinRules.valid("4821"));
        assertFalse(AtmPinRules.valid("482"));
        assertFalse(AtmPinRules.valid("48a1"));
        assertFalse(AtmPinRules.valid(null));
        assertTrue(AtmPinRules.weak("0000"));
        assertTrue(AtmPinRules.weak("1234"));
        assertTrue(AtmPinRules.weak("4321"));
        assertFalse(AtmPinRules.weak("4821"));
    }

    @Test
    void hashVerify() {
        String s = AtmPinRules.newSalt();
        String h = AtmPinRules.hash("4821", s);
        assertTrue(AtmPinRules.verify("4821", s, h));
        assertFalse(AtmPinRules.verify("4822", s, h));
        assertNotEquals(h, AtmPinRules.hash("4821", AtmPinRules.newSalt()));
    }

    @Test
    void lockGrows() {
        assertEquals(0, AtmPinRules.lockSeconds(0));
        assertEquals(60, AtmPinRules.lockSeconds(1));
        assertEquals(120, AtmPinRules.lockSeconds(2));
        assertEquals(600, AtmPinRules.lockSeconds(9));
    }
}
