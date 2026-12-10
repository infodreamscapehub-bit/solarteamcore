package ro.solarstudios.flowcity.tablet;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.phone.PhoneScreen;

/** Aplicatiile FLOWPAD OS: doar cele care au o implementare reala (interna sau un ecran existent al modului). */
public final class FlowPadApps {
    private FlowPadApps() {}

    public static final class App {
        public final String id;
        public final String name;
        public final String cat;
        public final int c1;
        public final int c2;
        public final boolean internal;
        /** "" = oricine, altfel "police" / "smurd". */
        public final String perm;
        final Runnable launch;

        App(String id, String name, String cat, int c1, int c2, boolean internal, String perm, Runnable launch) {
            this.id = id;
            this.name = name;
            this.cat = cat;
            this.c1 = c1;
            this.c2 = c2;
            this.internal = internal;
            this.perm = perm;
            this.launch = launch;
        }
    }

    public static final List<App> ALL = new ArrayList<>();

    private static void in(String id, String name, int c1, int c2) {
        ALL.add(new App(id, name, "General", c1, c2, true, "", null));
    }

    private static void ph(String id, String name, String cat, int c1, int c2, String phoneId) {
        ALL.add(new App(id, name, cat, c1, c2, false, "", () -> PhoneScreen.launch(phoneId)));
    }

    private static void ext(String id, String name, String cat, int c1, int c2, String perm, Runnable r) {
        ALL.add(new App(id, name, cat, c1, c2, false, perm, r));
    }

    static {
        in("calc", "Calculator", 0xFF5A6070, 0xFF2A2E38);
        in("calendar", "Calendar", 0xFFE8574D, 0xFFB5322A);
        in("notes", "Note", 0xFFF2C94C, 0xFFD4A21E);
        in("clock", "Ceas", 0xFF2B2F3A, 0xFF0E1016);
        in("weather", "Vremea", 0xFF5AB0F5, 0xFF2D72C8);
        in("settings", "Setari", 0xFF8A93A3, 0xFF535B6A);
        ph("camera", "Camera", "General", 0xFF9AA3B2, 0xFF495064, "camera");
        ph("gallery", "Galerie", "General", 0xFFF5A623, 0xFFD0701C, "gallery");
        ext("gps", "Harta", "FlowCity", 0xFF2CB7CC, 0xFF137A92, "", () -> Minecraft.getInstance().setScreen(new ro.solarstudios.flowcity.gps.WorldMapScreen()));
        ph("bank", "Banca", "FlowCity", 0xFF3376E8, 0xFF1A44A6, "bank");
        ph("pay", "FlowPay", "FlowCity", 0xFF8264F2, 0xFF5036BA, "pay");
        ph("ads", "Marketplace", "FlowCity", 0xFFF2A33A, 0xFFC0701C, "ads");
        ph("messages", "Mesaje", "FlowCity", 0xFF42B0FF, 0xFF2174D8, "messages");
        ph("phone", "Telefon", "FlowCity", 0xFF38C86F, 0xFF208F4B, "phone");
        ph("contacts", "Contacte", "FlowCity", 0xFF8E98AC, 0xFF5A647C, "contacts");
        ph("jobs", "Joburi", "FlowCity", 0xFF6E8DBB, 0xFF405C8A, "jobs");
        ext("wallet", "Acte", "FlowCity", 0xFF18B3B0, 0xFF0E7478, "", ro.solarstudios.flowcity.city.CityClient::openWallet);
        ph("urgente", "112", "FlowCity", 0xFFE0463E, 0xFF90201A, "urgente");
        ph("notify", "Notificari", "FlowCity", 0xFFF5C044, 0xFFC98A12, "notify");
        ph("social", "Social", "FlowCity", 0xFF34B9CB, 0xFF1D808F, "social");
        ext("spital", "Spital", "FlowCity", 0xFFE0645B, 0xFFA83A33, "", ro.solarstudios.flowcity.medical.MedicalClient::open);
        ext("taxi", "Taxi", "Servicii", 0xFFF2C94C, 0xFFC4921A, "", ro.solarstudios.flowcity.taxi.TaxiClient::openFromDevice);
        ext("city", "Servicii publice", "Servicii", 0xFF2E9C9A, 0xFF176463, "", ro.solarstudios.flowcity.city.CityClient::openTerminal);
        ext("update", "Update", "General", 0xFF7A86A0, 0xFF48516A, "",
            () -> Minecraft.getInstance().setScreen(new ro.solarstudios.flowcity.update.UpdateScreen(Minecraft.getInstance().screen)));
        ext("radio", "Radio", "Servicii", 0xFFEAA63C, 0xFFB5731A, "", ro.solarstudios.flowcity.radio.RadioClient::openDevice);
        ext("mdt", "MDT Politie", "Servicii", 0xFF3F72DA, 0xFF22449A, "police", ro.solarstudios.flowcity.mdt.MdtClient::requestOpen);
        ext("dispatch", "Medical Dispatch", "Servicii", 0xFFE0645B, 0xFF8E2A24, "smurd", () -> ro.solarstudios.flowcity.medical.MedicalClient.openTab("SMURD"));
        ext("smurd", "SMURD", "Servicii", 0xFFDE5D54, 0xFF99302A, "smurd", ro.solarstudios.flowcity.medical.MedicalClient::open);
    }

    public static App get(String id) {
        for (App a : ALL) if (a.id.equals(id)) return a;
        return null;
    }

    public static boolean allowed(App a) {
        if (a.perm.isEmpty()) return true;
        return "police".equals(a.perm) ? TabletClient.police : TabletClient.smurd;
    }

    public static List<App> visible() {
        List<App> l = new ArrayList<>();
        for (App a : ALL) if (allowed(a)) l.add(a);
        return l;
    }

    public static void launchExternal(App a) {
        if (a.launch != null) a.launch.run();
    }
}
