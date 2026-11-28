package ro.solarstudios.flowcity.client.debug;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharModsCallback;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWMouseButtonCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Test automat de tastare (doar pentru CI, pornit cu -Dflowcity.inputtest=true).
 * Creeaza o lume, deschide pe rand ecranele FlowCity cu campuri de text, trimite click + taste prin
 * callback-urile GLFW reale ale ferestrei (acelasi drum ca o tastatura fizica: GLFW -> MouseHandler/KeyboardHandler
 * -> evenimente Forge -> ecran) si verifica textul din camp. Rezultatul apare in log cu prefixul FCINPUT.
 * Cu -Dflowcity.inputdebug=true logheaza si evenimentele Forge de tastare (si daca le anuleaza cineva).
 */
public final class InputSelfTest {
    private static final Logger LOG = LogManager.getLogger("FlowCityInputTest");
    private static final String TYPED = "ab1";

    public static boolean enabled() {
        return Boolean.getBoolean("flowcity.inputtest") || "1".equals(System.getenv("FLOWCITY_INPUTTEST"));
    }

    public static boolean debug() {
        return Boolean.getBoolean("flowcity.inputdebug") || "1".equals(System.getenv("FLOWCITY_INPUTDEBUG"));
    }

    // ------------------------------------------------------------------ jurnal de evenimente (inputdebug)

    public static final class DebugEvents {
        @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
        public void charFirst(ScreenEvent.CharacterTyped.Pre e) {
            LOG.info("FCINPUT-EV charTyped.Pre(first) screen={} char='{}' canceled={}", name(e.getScreen()), e.getCodePoint(), e.isCanceled());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void charLast(ScreenEvent.CharacterTyped.Pre e) {
            LOG.info("FCINPUT-EV charTyped.Pre(last) screen={} char='{}' canceled={}", name(e.getScreen()), e.getCodePoint(), e.isCanceled());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void charPost(ScreenEvent.CharacterTyped.Post e) {
            LOG.info("FCINPUT-EV charTyped.Post screen={} char='{}' (ecranul NU a consumat caracterul)", name(e.getScreen()), e.getCodePoint());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void keyLast(ScreenEvent.KeyPressed.Pre e) {
            LOG.info("FCINPUT-EV keyPressed.Pre(last) screen={} key={} canceled={}", name(e.getScreen()), e.getKeyCode(), e.isCanceled());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void mouseLast(ScreenEvent.MouseButtonPressed.Pre e) {
            LOG.info("FCINPUT-EV mouse.Pre(last) screen={} x={} y={} canceled={}", name(e.getScreen()), (int) e.getMouseX(), (int) e.getMouseY(), e.isCanceled());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void mousePost(ScreenEvent.MouseButtonPressed.Post e) {
            LOG.info("FCINPUT-EV mouse.Post screen={} handled={}", name(e.getScreen()), e.wasHandled());
        }
    }

    // ------------------------------------------------------------------ scenariul de test

    private static final class Case {
        final String name;
        final Supplier<Screen> make;
        final java.util.function.Consumer<Screen> prepare;

        Case(String name, Supplier<Screen> make, java.util.function.Consumer<Screen> prepare) {
            this.name = name;
            this.make = make;
            this.prepare = prepare;
        }
    }

    private static final class Target {
        final String label;
        final int x;
        final int y;
        final int w;
        final int h;
        final Supplier<String> value;

        Target(String label, int x, int y, int w, int h, Supplier<String> value) {
            this.label = label;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.value = value;
        }
    }

    private final List<Case> cases = new ArrayList<>();
    private int tick;
    private boolean worldRequested;
    private int caseIdx = -1;
    private int step;
    private int wait;
    private List<Target> targets = Collections.emptyList();
    private int targetIdx;
    private int pass;
    private int fail;
    private boolean done;

    public InputSelfTest() {
        cases.add(new Case("PhoneScreen/STORE", ro.solarstudios.flowcity.phone.PhoneScreen::new, s -> setEnum(s, "page", "STORE")));
        cases.add(new Case("PhoneScreen/CONTACTS", ro.solarstudios.flowcity.phone.PhoneScreen::new, s -> setEnum(s, "page", "CONTACTS")));
        cases.add(new Case("PhoneScreen/NOTE_EDIT", ro.solarstudios.flowcity.phone.PhoneScreen::new, s -> setEnum(s, "page", "NOTE_EDIT")));
        cases.add(new Case("GpsScreen", ro.solarstudios.flowcity.gps.GpsScreen::new, s -> {}));
        cases.add(new Case("FAdminScreen", ro.solarstudios.flowcity.client.fadmin.FAdminScreen::new, s -> {}));
        cases.add(new Case("AdminPanelScreen", () -> new ro.solarstudios.flowcity.client.admin.AdminPanelScreen("Test", "Test"), s -> {}));
        cases.add(new Case("MapEditorScreen", () -> new ro.solarstudios.flowcity.gps.MapEditorScreen(0, 0, 1f), s -> {}));
        cases.add(new Case("FlowBankScreen", ro.solarstudios.flowcity.bank.FlowBankScreen::new, s -> {}));
        cases.add(new Case("RadioScreen", () -> construct("ro.solarstudios.flowcity.radio.RadioScreen"), s -> {}));
        cases.add(new Case("AnnounceScreen", () -> construct("ro.solarstudios.flowcity.announce.AnnounceScreen"), s -> {}));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || done) return;
        Minecraft mc = Minecraft.getInstance();
        tick++;
        if (tick % 200 == 1) LOG.info("FCINPUT tick={} screen={} level={} overlay={}", tick, name(mc.screen), mc.level != null, mc.getOverlay() != null);
        if (mc.level == null || mc.player == null) {
            if (!worldRequested && tick > 100 && mc.getOverlay() == null && mc.screen != null) {
                worldRequested = true;
                LOG.info("FCINPUT creez lumea de test (ecran curent {})", name(mc.screen));
                try {
                    mc.createWorldOpenFlows().createFreshLevel("fcinputtest",
                        new LevelSettings("fcinputtest", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1L, false, false),
                        WorldPresets::createNormalWorldDimensions);
                } catch (Throwable t) {
                    LOG.error("FCINPUT nu am putut crea lumea", t);
                    finish(mc);
                }
            }
            if (tick > 20 * 60 * 6) {
                LOG.error("FCINPUT timeout: lumea nu s-a incarcat");
                finish(mc);
            }
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        try {
            run(mc);
        } catch (Throwable t) {
            LOG.error("FCINPUT exceptie in test", t);
            fail++;
            nextCase();
        }
    }

    private void run(Minecraft mc) {
        if (caseIdx < 0) {
            // lumea e incarcata: lasam cateva secunde sa se aseze
            caseIdx = 0;
            step = 0;
            wait = 60;
            return;
        }
        if (caseIdx >= cases.size()) {
            finish(mc);
            return;
        }
        Case c = cases.get(caseIdx);
        switch (step) {
            case 0: {
                Screen s = c.make.get();
                mc.setScreen(s);
                c.prepare.accept(s);
                LOG.info("FCINPUT [{}] deschis; mc.screen={}", c.name, name(mc.screen));
                step = 1;
                wait = 6; // cateva cadre randate: campurile isi primesc pozitia la desenare
                return;
            }
            case 1: {
                targets = collect(mc.screen);
                LOG.info("FCINPUT [{}] campuri gasite: {}", c.name, targets.size());
                if (targets.isEmpty()) {
                    LOG.warn("FCINPUT [{}] SKIP: niciun camp vizibil pe ecran", c.name);
                    nextCase();
                    return;
                }
                targetIdx = 0;
                step = 2;
                return;
            }
            case 2: {
                if (targetIdx >= targets.size()) {
                    nextCase();
                    return;
                }
                Target t = targets.get(targetIdx);
                click(mc, t.x + t.w / 2, t.y + t.h / 2);
                step = 3;
                wait = 2;
                return;
            }
            case 3: {
                Target t = targets.get(targetIdx);
                LOG.info("FCINPUT [{}] {} dupa click: {}", c.name, t.label, focusInfo(mc.screen));
                for (char ch : TYPED.toCharArray()) type(mc, ch);
                step = 4;
                wait = 2;
                return;
            }
            default: {
                Target t = targets.get(targetIdx);
                String v = t.value.get();
                boolean ok = v != null && v.contains(TYPED);
                if (ok) pass++;
                else fail++;
                LOG.info("FCINPUT|{}|{}|{}|value='{}'|{}", ok ? "PASS" : "FAIL", c.name, t.label, v, focusInfo(mc.screen));
                targetIdx++;
                step = 2;
                // ecranul curent poate s-a inchis (ex. tasta a fost luata drept scurtatura): redeschidem
                if (!ok && mc.screen == null) {
                    LOG.warn("FCINPUT [{}] ecranul s-a inchis in timpul tastarii", c.name);
                    nextCase();
                }
            }
        }
    }

    private void nextCase() {
        caseIdx++;
        step = 0;
        wait = 4;
        Minecraft.getInstance().setScreen(null);
    }

    private void finish(Minecraft mc) {
        done = true;
        LOG.info("FCINPUT RESULT pass={} fail={}", pass, fail);
        mc.setScreen(null);
        mc.stop();
    }

    // ------------------------------------------------------------------ campuri

    @SuppressWarnings("unchecked")
    private List<Target> collect(Screen s) {
        List<Target> out = new ArrayList<>();
        if (s == null) return out;
        // EditBox-urile din fields() (FlowScreen) sau din campurile ecranului (AdminPanelScreen)
        List<EditBox> boxes = new ArrayList<>();
        Method m = findMethod(s.getClass(), "fields");
        if (m != null) {
            try {
                m.setAccessible(true);
                Object r = m.invoke(s);
                if (r instanceof List) boxes.addAll((List<EditBox>) r);
            } catch (Exception ex) {
                LOG.warn("FCINPUT fields() a esuat", ex);
            }
        }
        if (boxes.isEmpty()) {
            for (Class<?> k = s.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
                for (Field f : k.getDeclaredFields()) {
                    try {
                        f.setAccessible(true);
                        Object o = f.get(s);
                        if (o instanceof EditBox) {
                            boxes.add((EditBox) o);
                        } else if (o instanceof List) {
                            for (Object x : (List<?>) o) {
                                if (x instanceof EditBox) boxes.add((EditBox) x);
                            }
                        } else if (o instanceof Map) {
                            for (Object x : ((Map<?, ?>) o).values()) {
                                if (x instanceof EditBox) boxes.add((EditBox) x);
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        for (EditBox b : boxes) {
            if (b == null || !b.isVisible() || b.getWidth() <= 0) continue;
            if (b.getX() <= 0 && b.getY() <= 0) continue; // nedesenat in cadrul curent
            final EditBox fb = b;
            out.add(new Target("EditBox'" + b.getMessage().getString() + "'", b.getX(), b.getY(), b.getWidth(), Math.max(8, b.getHeight()), fb::getValue));
        }
        // campurile simple din FScreen (fara widget vanilla)
        if (s instanceof ro.solarstudios.flowcity.client.ui.FScreen) {
            ro.solarstudios.flowcity.client.ui.FScreen fs = (ro.solarstudios.flowcity.client.ui.FScreen) s;
            for (Map.Entry<String, int[]> en : fs.debugInputRects().entrySet()) {
                int[] r = en.getValue();
                final String id = en.getKey();
                out.add(new Target("FInput'" + id + "'", r[0], r[1], r[2], r[3], () -> fs.debugText(id)));
            }
        }
        return out;
    }

    private static String focusInfo(Screen s) {
        if (s == null) return "screen=null";
        StringBuilder b = new StringBuilder("screen=").append(name(s)).append(" getFocused=").append(s.getFocused() == null ? "null" : s.getFocused().getClass().getSimpleName());
        if (s instanceof ro.solarstudios.flowcity.client.ui.FScreen) b.append(" focusId=").append(((ro.solarstudios.flowcity.client.ui.FScreen) s).debugFocusId());
        Method m = findMethod(s.getClass(), "fields");
        if (m != null) {
            try {
                m.setAccessible(true);
                Object r = m.invoke(s);
                if (r instanceof List) {
                    for (Object o : (List<?>) r) {
                        if (o instanceof EditBox) {
                            EditBox e = (EditBox) o;
                            b.append(" [").append(e.getMessage().getString()).append(" focused=").append(e.isFocused()).append(" visible=").append(e.isVisible())
                                .append(" pos=").append(e.getX()).append(',').append(e.getY()).append(" val='").append(e.getValue()).append("']");
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return b.toString();
    }

    // ------------------------------------------------------------------ intrare reala prin callback-urile GLFW

    private static void click(Minecraft mc, int gx, int gy) {
        long w = mc.getWindow().getWindow();
        double px = gx * (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth() + 0.5;
        double py = gy * (double) mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight() + 0.5;
        GLFWCursorPosCallback pos = GLFW.glfwSetCursorPosCallback(w, null);
        GLFW.glfwSetCursorPosCallback(w, pos);
        GLFWMouseButtonCallback btn = GLFW.glfwSetMouseButtonCallback(w, null);
        GLFW.glfwSetMouseButtonCallback(w, btn);
        if (pos == null || btn == null) {
            LOG.error("FCINPUT callback-urile de mouse lipsesc");
            return;
        }
        pos.invoke(w, px, py);
        btn.invoke(w, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
        btn.invoke(w, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
    }

    private static void type(Minecraft mc, char ch) {
        long w = mc.getWindow().getWindow();
        GLFWKeyCallback key = GLFW.glfwSetKeyCallback(w, null);
        GLFW.glfwSetKeyCallback(w, key);
        GLFWCharModsCallback chr = GLFW.glfwSetCharModsCallback(w, null);
        GLFW.glfwSetCharModsCallback(w, chr);
        if (key == null || chr == null) {
            LOG.error("FCINPUT callback-urile de tastatura lipsesc");
            return;
        }
        int code = Character.isDigit(ch) ? GLFW.GLFW_KEY_0 + (ch - '0') : GLFW.GLFW_KEY_A + (Character.toLowerCase(ch) - 'a');
        int scan = GLFW.glfwGetKeyScancode(code);
        key.invoke(w, code, scan, GLFW.GLFW_PRESS, 0);
        chr.invoke(w, ch, 0);
        key.invoke(w, code, scan, GLFW.GLFW_RELEASE, 0);
    }

    // ------------------------------------------------------------------ utilitare

    private static String name(Object o) {
        return o == null ? "null" : o.getClass().getName();
    }

    private static Method findMethod(Class<?> k, String n) {
        for (; k != null && k != Object.class; k = k.getSuperclass()) {
            try {
                return k.getDeclaredMethod(n);
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    private static Screen construct(String cls) {
        try {
            java.lang.reflect.Constructor<?> c = Class.forName(cls).getDeclaredConstructor();
            c.setAccessible(true);
            return (Screen) c.newInstance();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setEnum(Object o, String field, String value) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(field);
                f.setAccessible(true);
                f.set(o, Enum.valueOf((Class) f.getType(), value));
                return;
            } catch (NoSuchFieldException ignored) {
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
    }
}
