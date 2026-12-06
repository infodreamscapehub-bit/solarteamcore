package ro.solarstudios.flowcity.phone;

import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.content.PhoneItem;

/**
 * Cele sapte modele FlowPhone. Fiecare are un profil propriu: dimensiuni, rama, decupajul ecranului,
 * stilul iconitelor, dock-ul, widget-urile, ecranul de blocare, centrele de control si fundalurile FLOW OS.
 * Clasa nu atinge nimic din client, ca sa poata fi incarcata si pe server.
 */
public enum PhoneModel {
    FP11("flowphone11", "FlowPhone 11", "FLOW OS 11", 178, 330),
    FP12("flowphone12", "FlowPhone 12", "FLOW OS 12", 182, 340),
    FP13("flowphone13", "FlowPhone 13", "FLOW OS 13", 184, 344),
    FP14("flowphone14", "FlowPhone 14", "FLOW OS 14", 186, 350),
    FP14PRO("flowphone14pro", "FlowPhone 14 Pro", "FLOW OS 14 Pro", 190, 356),
    FP15("flowphone15", "FlowPhone 15", "FLOW OS 15", 190, 356),
    FP15PRO("flowphone15pro", "FlowPhone 15 Pro", "FLOW OS 15 Pro", 194, 362);

    public final String id;
    public final String title;
    public final String os;
    /** Latimea si inaltimea maxima a ecranului (in pixeli de interfata). */
    public final int w;
    public final int maxH;

    public float bezel = 5f;
    public float screenR = 17f;
    /** true = Dynamic Island, false = decupaj (notch). */
    public boolean island;
    public int notchW = 60;
    public int notchH = 13;
    public int frameTop = 0xFF5A6068;
    public int frameBot = 0xFF2B2F36;
    public String colorName = "";
    public boolean actionButton;
    public int icon = 30;
    public float iconK = 0.235f;
    /** 0 = clasic lucios, 1 = plat, 2 = sticla. */
    public int iconStyle;
    /** 0 = bara pe toata latimea, 1 = pastila, 2 = plutitor rotunjit, 3 = pastila cu contur, 4 = sticla cu accent. */
    public int dock = 1;
    /** 0 = fara, 1 = ceas mare, 2 = doua placi interactive, 3 = ceas interactiv, 4 = teanc manual, 5 = doua placi cu sold, 6 = teanc dinamic. */
    public int widgets;
    /** 0..6, cate un ecran de blocare propriu. */
    public int lock;
    /** 0 = placi simple, 1 = sticla cu bare, 2 = premium cu accent. */
    public int cc;
    /** Indicatoare pentru aplicatiile deschise sub dock. */
    public boolean activeDots;
    /** Activitate live (traseul GPS) in insula. */
    public boolean liveIsland;
    public int accent = 0xFF3BA7FF;
    /** 3 fundaluri inchise + aceleasi 3 luminoase. */
    public int[][] wall = new int[6][];
    public String[] wallNames = new String[3];
    public int price = 799;
    public String[] specs = new String[0];

    PhoneModel(String id, String title, String os, int w, int maxH) {
        this.id = id;
        this.title = title;
        this.os = os;
        this.w = w;
        this.maxH = maxH;
    }

    private static int[][] walls(int a0, int a1, int b0, int b1, int c0, int c1, int la0, int la1, int lb0, int lb1, int lc0, int lc1) {
        return new int[][] {{a0, a1}, {b0, b1}, {c0, c1}, {la0, la1}, {lb0, lb1}, {lc0, lc1}};
    }

    static {
        FP11.bezel = 6.4f;
        FP11.screenR = 13f;
        FP11.island = false;
        FP11.notchW = 84;
        FP11.notchH = 15;
        FP11.frameTop = 0xFFB9BDC4;
        FP11.frameBot = 0xFF8A8F98;
        FP11.colorName = "Argintiu";
        FP11.icon = 29;
        FP11.iconK = 0.22f;
        FP11.iconStyle = 0;
        FP11.dock = 0;
        FP11.widgets = 0;
        FP11.lock = 0;
        FP11.cc = 0;
        FP11.accent = 0xFF4AA3FF;
        FP11.wall = walls(0xFF0B3A5C, 0xFF062033, 0xFF2B1B4A, 0xFF120B26, 0xFF164A3A, 0xFF08241C,
            0xFFBFE3FF, 0xFF7DB4E6, 0xFFE4D8FF, 0xFFB5A2E6, 0xFFD2F2E2, 0xFF9AD0B6);
        FP11.wallNames = new String[] {"Ocean", "Violet", "Padure"};
        FP11.price = 2399;
        FP11.specs = new String[] {"Ecran 6.1\" LCD", "Decupaj lat cu Face ID", "Camera dubla 12 MP", "Rama din aluminiu"};

        FP12.bezel = 5.2f;
        FP12.screenR = 16f;
        FP12.notchW = 70;
        FP12.notchH = 14;
        FP12.frameTop = 0xFF5F86AD;
        FP12.frameBot = 0xFF3A5775;
        FP12.colorName = "Albastru";
        FP12.icon = 30;
        FP12.iconK = 0.25f;
        FP12.iconStyle = 1;
        FP12.dock = 1;
        FP12.widgets = 1;
        FP12.lock = 1;
        FP12.cc = 0;
        FP12.accent = 0xFF5AB0FF;
        FP12.wall = walls(0xFF123B6B, 0xFF07182E, 0xFF5B2548, 0xFF260F20, 0xFF1F4E4A, 0xFF0B1F1D,
            0xFFCBE4FF, 0xFF86B4E8, 0xFFFFD9E6, 0xFFE59BB8, 0xFFD4F1EC, 0xFF93CBC2);
        FP12.wallNames = new String[] {"Azur", "Roze", "Mare"};
        FP12.price = 3199;
        FP12.specs = new String[] {"Ecran 6.1\" OLED", "Margini plate, decupaj redus", "Camera dubla 12 MP", "Widget-uri pe ecranul principal"};

        FP13.bezel = 5f;
        FP13.screenR = 17f;
        FP13.notchW = 54;
        FP13.notchH = 13;
        FP13.frameTop = 0xFF454B58;
        FP13.frameBot = 0xFF22262E;
        FP13.colorName = "Miezul noptii";
        FP13.icon = 30;
        FP13.iconK = 0.24f;
        FP13.iconStyle = 1;
        FP13.dock = 2;
        FP13.widgets = 2;
        FP13.lock = 2;
        FP13.cc = 1;
        FP13.accent = 0xFF63D2B4;
        FP13.wall = walls(0xFF16213A, 0xFF080C18, 0xFF2A1E3A, 0xFF0F0A18, 0xFF1D3A32, 0xFF0A1612,
            0xFFD8E2F6, 0xFF93A9D4, 0xFFEBDDF6, 0xFFBBA0D6, 0xFFDAF1E6, 0xFF9CCDB5);
        FP13.wallNames = new String[] {"Miez de noapte", "Prune", "Salvie"};
        FP13.price = 3799;
        FP13.specs = new String[] {"Ecran 6.1\" OLED", "Decupaj mai mic", "Camere diagonale 12 MP", "Widget-uri interactive"};

        FP14.bezel = 4.8f;
        FP14.screenR = 18f;
        FP14.notchW = 54;
        FP14.notchH = 13;
        FP14.frameTop = 0xFF9A8CB5;
        FP14.frameBot = 0xFF6D6088;
        FP14.colorName = "Mov";
        FP14.icon = 30;
        FP14.iconK = 0.235f;
        FP14.iconStyle = 2;
        FP14.dock = 2;
        FP14.widgets = 3;
        FP14.lock = 3;
        FP14.cc = 1;
        FP14.accent = 0xFFB69CFF;
        FP14.wall = walls(0xFF2B2150, 0xFF0E0A22, 0xFF3C1F3E, 0xFF150A17, 0xFF1D3552, 0xFF0A141F,
            0xFFE6DEFF, 0xFFAF9CE0, 0xFFF6DCEB, 0xFFD79DC0, 0xFFD8E8FA, 0xFF9DB9DC);
        FP14.wallNames = new String[] {"Amurg", "Mur", "Cer"};
        FP14.price = 4299;
        FP14.specs = new String[] {"Ecran 6.1\" OLED", "Decupaj cu Face ID", "Camera principala 12 MP", "Ecran de blocare cu carduri"};

        FP14PRO.bezel = 4.5f;
        FP14PRO.screenR = 19f;
        FP14PRO.island = true;
        FP14PRO.frameTop = 0xFF4E4E54;
        FP14PRO.frameBot = 0xFF1F1F23;
        FP14PRO.colorName = "Negru spatial";
        FP14PRO.icon = 30;
        FP14PRO.iconK = 0.235f;
        FP14PRO.iconStyle = 0;
        FP14PRO.dock = 3;
        FP14PRO.widgets = 4;
        FP14PRO.lock = 4;
        FP14PRO.cc = 2;
        FP14PRO.activeDots = true;
        FP14PRO.accent = 0xFF3BA7FF;
        FP14PRO.wall = walls(0xFF0E1A2E, 0xFF060A14, 0xFF12283C, 0xFF08121E, 0xFF1B2433, 0xFF0A0F18,
            0xFFCFE6FA, 0xFF8FB8E0, 0xFFE2EEF8, 0xFFA9C8E4, 0xFFD6DEEA, 0xFF9AA8BD);
        FP14PRO.wallNames = new String[] {"Noapte", "Gheata", "Fiord"};
        FP14PRO.price = 5499;
        FP14PRO.specs = new String[] {"Ecran 6.1\" OLED 120 Hz", "Dynamic Island", "Camera triplă 48 MP", "Rama din otel inoxidabil"};

        FP15.bezel = 4.2f;
        FP15.screenR = 20f;
        FP15.island = true;
        FP15.frameTop = 0xFF8FA896;
        FP15.frameBot = 0xFF5D7364;
        FP15.colorName = "Verde";
        FP15.icon = 31;
        FP15.iconK = 0.24f;
        FP15.iconStyle = 2;
        FP15.dock = 3;
        FP15.widgets = 5;
        FP15.lock = 5;
        FP15.cc = 2;
        FP15.activeDots = false;
        FP15.accent = 0xFF7BD6A0;
        FP15.wall = walls(0xFF16382F, 0xFF08150F, 0xFF173A4A, 0xFF08161D, 0xFF3A2D1A, 0xFF150F08,
            0xFFD7F2E3, 0xFF93C9AB, 0xFFD3EAF4, 0xFF8FBBD2, 0xFFF4E6CF, 0xFFD2B88D);
        FP15.wallNames = new String[] {"Frunza", "Laguna", "Nisip"};
        FP15.price = 5199;
        FP15.specs = new String[] {"Ecran 6.1\" OLED", "Dynamic Island", "Camera principala 48 MP", "Incarcare USB-C"};

        FP15PRO.bezel = 3.4f;
        FP15PRO.screenR = 20f;
        FP15PRO.island = true;
        FP15PRO.actionButton = true;
        FP15PRO.frameTop = 0xFF8C8780;
        FP15PRO.frameBot = 0xFF5C5852;
        FP15PRO.colorName = "Titan natural";
        FP15PRO.icon = 31;
        FP15PRO.iconK = 0.25f;
        FP15PRO.iconStyle = 2;
        FP15PRO.dock = 4;
        FP15PRO.widgets = 6;
        FP15PRO.lock = 6;
        FP15PRO.cc = 2;
        FP15PRO.activeDots = true;
        FP15PRO.liveIsland = true;
        FP15PRO.accent = 0xFFE6B94A;
        FP15PRO.wall = walls(0xFF2A2418, 0xFF0D0B07, 0xFF1D2433, 0xFF080B12, 0xFF2E1F2E, 0xFF100A10,
            0xFFF3E8CE, 0xFFD2BC8A, 0xFFDCE4F2, 0xFF9FB0CE, 0xFFF1DDEA, 0xFFC9A0BD);
        FP15PRO.wallNames = new String[] {"Aur", "Cobalt", "Struguri"};
        FP15PRO.price = 7299;
        FP15PRO.specs = new String[] {"Ecran 6.1\" OLED 120 Hz", "Dynamic Island cu activitati live", "Camera triplă 48 MP", "Rama din titan, buton de actiune"};
    }

    public static PhoneModel byId(String id) {
        for (PhoneModel m : values()) if (m.id.equals(id)) return m;
        return null;
    }

    /** Modelul unui item-telefon (telefoanele vechi folosesc profilul 14 Pro), sau null daca nu e telefon. */
    public static PhoneModel of(ItemStack s) {
        if (s == null || s.isEmpty() || !(s.getItem() instanceof PhoneItem)) return null;
        return ((PhoneItem) s.getItem()).model();
    }
}
