package ro.solarstudios.flowcity.bridge.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Ce actiuni de iteme reusite devin activitati Battle Pass (si ce nu). */
class BpActivityTest {
    @Test
    void actiuniReusiteSeMapeazaPeMisiuni() {
        assertEquals("ems", FlowCityItemActions.bpActivity("geanta_medicala", "STABILIZE"));
        assertEquals("ems", FlowCityItemActions.bpActivity("defibrilator", "SHOCK_OK"));
        assertEquals("repair", FlowCityItemActions.bpActivity("trusa_reparatii", "REPAIR"));
        assertEquals("police", FlowCityItemActions.bpActivity("catuse", "CUFF"));
        assertEquals("police", FlowCityItemActions.bpActivity("scanner_amprente", "MATCH"));
    }

    @Test
    void esecurileSiAnularileNuDauXp() {
        assertEquals("", FlowCityItemActions.bpActivity("defibrilator", "SHOCK_FAIL"));
        assertEquals("", FlowCityItemActions.bpActivity("catuse", "CANCEL"));
        assertEquals("", FlowCityItemActions.bpActivity("catuse", "DENIED"));
        assertEquals("", FlowCityItemActions.bpActivity("x", null));
    }
}
