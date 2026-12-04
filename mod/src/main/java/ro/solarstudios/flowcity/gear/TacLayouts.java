package ro.solarstudios.flowcity.gear;

/** GENERAT de tools/gen_tacvests.py - nu edita de mana. Geometria 3D a vestelor tactice (cuburi + regiuni UV). */
final class TacLayouts {
    private TacLayouts() {}

    record Cube(String part, int u, int v, float x, float y, float z, int w, int h, int d, float infl) {}

    static final int TEX = 128;

    static final Cube[][] TIERS = {
        {
            new Cube("body", 0, 0, -4f, 0f, -2f, 8, 12, 4, 0.3f),
            new Cube("body", 24, 0, -3.5f, -0.7f, -2.5f, 2, 1, 5, 0.1f),
            new Cube("body", 38, 0, 1.5f, -0.7f, -2.5f, 2, 1, 5, 0.1f),
            new Cube("body", 52, 0, -3.5f, 5.5f, -3.1f, 3, 4, 1, 0.1f),
            new Cube("body", 60, 0, 0.5f, 5.5f, -3.1f, 3, 4, 1, 0.1f),
        },
        {
            new Cube("body", 0, 0, -4f, 0f, -2f, 8, 12, 4, 0.45f),
            new Cube("body", 24, 0, -4f, 7.5f, -2f, 8, 3, 4, 0.7f),
            new Cube("body", 48, 0, -3f, 1f, -3f, 6, 7, 1, 0.1f),
            new Cube("body", 62, 0, -3f, 1f, 2f, 6, 7, 1, 0.1f),
            new Cube("body", 76, 0, -3.6f, 7.8f, -3.3f, 2, 3, 1, 0.1f),
            new Cube("body", 82, 0, -1f, 7.8f, -3.3f, 2, 3, 1, 0.1f),
            new Cube("body", 88, 0, 1.6f, 7.8f, -3.3f, 2, 3, 1, 0.1f),
            new Cube("body", 94, 0, -3.5f, -0.9f, -2.6f, 2, 1, 5, 0.1f),
            new Cube("body", 108, 0, 1.5f, -0.9f, -2.6f, 2, 1, 5, 0.1f),
        },
        {
            new Cube("body", 0, 0, -4f, 0f, -2f, 8, 12, 4, 0.6f),
            new Cube("body", 24, 0, -4f, 7f, -2f, 8, 4, 4, 0.85f),
            new Cube("body", 48, 0, -3.5f, 0.5f, -3.4f, 7, 8, 1, 0.15f),
            new Cube("body", 64, 0, -3.5f, 0.5f, 2.4f, 7, 8, 1, 0.15f),
            new Cube("body", 80, 0, -3f, -1.4f, -2.5f, 6, 2, 5, 0.2f),
            new Cube("body", 102, 0, -2.5f, 11f, -3.0f, 5, 3, 1, 0.1f),
            new Cube("body", 114, 0, -3.8f, 8.2f, -3.8f, 2, 3, 1, 0.1f),
            new Cube("body", 120, 0, -1.7f, 8.2f, -3.8f, 2, 3, 1, 0.1f),
            new Cube("body", 0, 16, 0.4f, 8.2f, -3.8f, 2, 3, 1, 0.1f),
            new Cube("body", 6, 16, 2.5f, 8.2f, -3.8f, 2, 3, 1, 0.1f),
            new Cube("body", 12, 16, -2f, 2f, 3f, 4, 5, 1, 0.1f),
            new Cube("right_arm", 22, 16, -3.6f, -3.0f, -2.7f, 5, 2, 5, 0.3f),
            new Cube("left_arm", 42, 16, -1.4f, -3.0f, -2.7f, 5, 2, 5, 0.3f),
        },
    };

    /** id, treapta (0 usoara, 1 medie, 2 grea). */
    static final Object[][] ITEMS = {
        {"vest_light_black", 0},
        {"vest_light_olive", 0},
        {"vest_light_tan", 0},
        {"vest_medium_black", 1},
        {"vest_medium_olive", 1},
        {"vest_medium_tan", 1},
        {"vest_heavy_black", 2},
        {"vest_heavy_olive", 2},
        {"vest_heavy_tan", 2},
        {"vest_light_police", 0},
        {"vest_medium_police", 1},
        {"vest_heavy_police", 2},
        {"vest_light_smurd", 0},
        {"vest_medium_smurd", 1},
    };
}
