package ro.solarstudios.flowcity.interact;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Interactiunea dintre jucatori, partea de client: detecteaza jucatorul din cadru (raycast care se opreste la obstacole), arata discret
 * numele si ID-ul, deschide meniul la tasta G si afiseaza cererile primite (Y = accept, U = refuz) si urmarirea activa.
 * Clientul doar ARATA si CERE; distanta, linia de vedere, rolurile si starea se decid pe server (modulul "interact").
 */
public final class InteractClient extends JsonClientModule {
    private static InteractClient instance;

    public static KeyMapping open;
    public static KeyMapping accept;
    public static KeyMapping decline;

    /** Raza de detectie (o primeste de la server la conectare). */
    static float range = 6.0f;
    static boolean enabled = true;

    static UUID targetId;
    static String targetName = "";
    static final Map<UUID, JsonObject> INFO = new HashMap<>();
    private static final Map<UUID, Long> INFO_AT = new HashMap<>();
    private static int lock;
    private static float tagA;
    private static long lastNs;

    // cerere primita
    static String reqText = "";
    static String reqFrom = "";
    static long reqUntil;
    static long reqTotal = 1;

    // urmarire activa
    static UUID followId;
    static String followName = "";
    static long followUntil;
    static double fx;
    static double fy;
    static double fz;
    static boolean fHas;

    private InteractClient() {
        on("cfg", d -> {
            range = (float) Mth.clamp(num(d, "range", 6.0), 2.0, 12.0);
            enabled = bool(d, "enabled", true);
        });
        on("info", d -> {
            try {
                UUID u = UUID.fromString(str(d, "uuid", ""));
                INFO.put(u, d);
                INFO_AT.put(u, System.currentTimeMillis());
            } catch (IllegalArgumentException ignored) {
                // uuid invalid
            }
        });
        on("menu", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof InteractScreen) ((InteractScreen) mc.screen).update(d);
            else mc.setScreen(new InteractScreen(d));
        });
        on("view", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof InteractScreen) ((InteractScreen) mc.screen).showView(d);
        });
        on("msg", d -> {
            String text = str(d, "text", "");
            boolean ok = bool(d, "ok", true);
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof InteractScreen) ((InteractScreen) mc.screen).toast(text, !ok);
            else if (mc.player != null) mc.player.displayClientMessage(Component.literal((ok ? "§a" : "§c") + text), true);
        });
        on("wave", d -> {
            try {
                GreetWave.start(UUID.fromString(str(d, "uuid", "")));
            } catch (IllegalArgumentException ignored) {
                // uuid invalid: ignoram, nu e nimic de animat
            }
        });
        on("request", d -> {
            reqText = str(d, "text", "");
            reqFrom = str(d, "from", "");
            reqTotal = Math.max(1, integer(d, "seconds", 30)) * 1000L;
            reqUntil = System.currentTimeMillis() + reqTotal;
            FlowSounds.play("notify", 0.7f, 1.2f);
        });
        on("request_end", d -> reqUntil = 0);
        on("follow", d -> {
            try {
                followId = UUID.fromString(str(d, "uuid", ""));
            } catch (IllegalArgumentException e) {
                return;
            }
            followName = str(d, "name", "");
            followUntil = System.currentTimeMillis() + Math.max(5, integer(d, "seconds", 120)) * 1000L;
            fHas = false;
        });
        on("fpos", d -> {
            fx = num(d, "x", 0);
            fy = num(d, "y", 0);
            fz = num(d, "z", 0);
            fHas = true;
        });
        on("follow_end", d -> {
            followId = null;
            fHas = false;
        });
    }

    @Override
    public String id() {
        return "interact";
    }

    @Override
    public void onLogout() {
        INFO.clear();
        INFO_AT.clear();
        targetId = null;
        reqUntil = 0;
        followId = null;
    }

    public static void register() {
        instance = new InteractClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    public static void registerKeys(RegisterKeyMappingsEvent e) {
        open = new KeyMapping("key.flowcity.interact.open", GLFW.GLFW_KEY_G, "key.categories.flowcity");
        accept = new KeyMapping("key.flowcity.interact.accept", GLFW.GLFW_KEY_Y, "key.categories.flowcity");
        decline = new KeyMapping("key.flowcity.interact.decline", GLFW.GLFW_KEY_U, "key.categories.flowcity");
        e.register(open);
        e.register(accept);
        e.register(decline);
    }

    // ------------------------------------------------------------------ trimitere

    static void sendTarget(UUID u) {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("uuid", u.toString());
        instance.send("target", o);
    }

    static void sendOpen(UUID u) {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("uuid", u.toString());
        instance.send("open", o);
    }

    static void sendAct(UUID u, String id, String text, int amount) {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("uuid", u.toString());
        o.addProperty("id", id);
        o.addProperty("text", text);
        o.addProperty("amount", amount);
        instance.send("act", o);
    }

    static void sendRespond(boolean yes) {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("accept", yes);
        instance.send("respond", o);
        reqUntil = 0;
    }

    // ------------------------------------------------------------------ culori pe rol

    /** Culoarea accentului dupa rolul cel mai important al jucatorului. */
    static int roleColor(JsonObject info) {
        if (info == null) return Theme.MUTED;
        JsonArray rs = info.has("roles") ? info.getAsJsonArray("roles") : new JsonArray();
        String[] order = {"founder", "police", "ems", "fire", "security", "mechanic", "staff"};
        int[] cols = {0xFFE9A23B, 0xFF5B8DEF, 0xFFE5534B, 0xFFEE8A2E, 0xFFC9B458, 0xFF7FB38A, 0xFF9B8CFF};
        for (int i = 0; i < order.length; i++) {
            for (JsonElement e : rs) if (order[i].equals(e.getAsString())) return cols[i];
        }
        return Theme.MUTED;
    }

    static boolean hasRole(JsonObject info, String role) {
        if (info == null || !info.has("roles")) return false;
        for (JsonElement e : info.getAsJsonArray("roles")) if (role.equals(e.getAsString())) return true;
        return false;
    }

    // ------------------------------------------------------------------ evenimente

    public static final class Events {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || open == null) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer me = mc.player;
            if (me == null || mc.level == null) {
                targetId = null;
                return;
            }
            detect(mc, me);
            while (open.consumeClick()) {
                if (mc.screen != null || !enabled) continue;
                if (targetId != null) sendOpen(targetId);
                else me.displayClientMessage(Component.literal("§7Privește un jucător ca să interacționezi."), true);
            }
            boolean pending = reqUntil > System.currentTimeMillis();
            while (accept.consumeClick()) if (pending && mc.screen == null) sendRespond(true);
            while (decline.consumeClick()) if (pending && mc.screen == null) sendRespond(false);
            if (followId != null && System.currentTimeMillis() > followUntil) followId = null;
        }

        /** Raycast din ochii jucatorului: cel mai apropiat jucator prins de raza, doar daca nu e un bloc intre noi. */
        private void detect(Minecraft mc, LocalPlayer me) {
            Player found = null;
            if (enabled && mc.screen == null && !me.isSpectator() && !mc.options.hideGui) {
                Vec3 eye = me.getEyePosition(1f);
                Vec3 look = me.getViewVector(1f);
                Vec3 end = eye.add(look.scale(range));
                double blockD = Double.MAX_VALUE;
                BlockHitResult bh = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me));
                if (bh.getType() == HitResult.Type.BLOCK) blockD = bh.getLocation().distanceToSqr(eye);
                AABB box = me.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
                double best = Double.MAX_VALUE;
                for (Player o : mc.level.getEntitiesOfClass(Player.class, box, p -> p != me && !p.isSpectator() && !p.isInvisibleTo(me))) {
                    Optional<Vec3> hit = o.getBoundingBox().inflate(0.12).clip(eye, end);
                    if (hit.isEmpty()) continue;
                    double d = hit.get().distanceToSqr(eye);
                    if (d < blockD && d < best) {
                        best = d;
                        found = o;
                    }
                }
            }
            UUID prev = targetId;
            if (found != null) {
                lock = 6; // tine tinta cateva tick-uri dupa ce o pierzi din cadru (fara palpait)
                targetId = found.getUUID();
                targetName = found.getGameProfile().getName();
            } else if (lock > 0) {
                lock--;
            } else {
                targetId = null;
            }
            if (targetId != null) {
                Long at = INFO_AT.get(targetId);
                boolean stale = at == null || System.currentTimeMillis() - at > 4000;
                if (!targetId.equals(prev) || stale) {
                    INFO_AT.put(targetId, System.currentTimeMillis()); // nu cerem de mai multe ori pana vine raspunsul
                    sendTarget(targetId);
                }
            }
        }

        @SubscribeEvent
        public void onHud(RenderGuiEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
            long ns = System.nanoTime();
            float dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (ns - lastNs) / 1_000_000_000f);
            lastNs = ns;
            tagA = Mth.clamp(tagA + (targetId != null ? dt * 7f : -dt * 7f), 0f, 1f);
            GuiGraphics g = e.getGuiGraphics();
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            try {
                drawTag(g, mc, w, h);
                drawRequest(g, w);
                drawFollow(g, mc, w, h);
            } finally {
                Gfx.alpha = 1f;
            }
        }
    }

    // ------------------------------------------------------------------ HUD

    private static void drawTag(GuiGraphics g, Minecraft mc, int w, int h) {
        if (tagA <= 0.01f || targetName.isEmpty()) return;
        JsonObject info = targetId == null ? null : INFO.get(targetId);
        int accent = roleColor(info);
        String name = info != null ? str(info, "name", targetName) : targetName;
        String id = info != null && integer(info, "id", 0) > 0 ? "#" + integer(info, "id", 0) : "";
        String sub = "";
        if (info != null) {
            String fac = str(info, "faction", "");
            String rank = str(info, "rank", "");
            sub = fac.isEmpty() ? rank : (rank.isEmpty() ? fac : fac + " · " + rank);
        }
        String key = open == null ? "G" : open.getTranslatedKeyMessage().getString();
        String hint = "[" + key + "] Interacționează";
        int wName = Ui.width(name) + (id.isEmpty() ? 0 : Ui.width(id) + 6);
        int bw = Math.max(Math.max(wName, Ui.width(sub)), Ui.width(hint)) + 22;
        int bh = sub.isEmpty() ? 34 : 45;
        int x = w / 2 - bw / 2;
        int y = h / 2 + 14 + Math.round((1f - tagA) * 4f);
        Gfx.alpha = tagA;
        Gfx.rrect(g, x - 1, y - 1, bw + 2, bh + 2, 7, 0x22FFFFFF);
        Gfx.rrect(g, x, y, bw, bh, 6, 0xC0181B21, 0xC00F1115);
        Gfx.rrect(g, x + 5, y + 6, 2, bh - 12, 1, accent);
        int tx = x + 12;
        Ui.textShadow(g, name, tx, y + 6, Theme.TEXT);
        if (!id.isEmpty()) Ui.text(g, id, tx + Ui.width(name) + 6, y + 6, Theme.MUTED);
        int ty = y + 18;
        if (!sub.isEmpty()) {
            Ui.text(g, sub, tx, ty, Theme.mix(accent, 0xFFFFFFFF, 0.25f));
            ty += 12;
        }
        Ui.text(g, hint, tx, ty, Theme.FAINT);
        Gfx.alpha = 1f;
    }

    private static void drawRequest(GuiGraphics g, int w) {
        long now = System.currentTimeMillis();
        if (reqUntil <= now) return;
        int bw = 270;
        int bh = 46;
        int x = w / 2 - bw / 2;
        int y = 14;
        Gfx.rrect(g, x - 1, y - 1, bw + 2, bh + 2, 9, 0x30FFFFFF);
        Gfx.rrect(g, x, y, bw, bh, 8, 0xE0181B21, 0xE00F1115);
        Gfx.rrect(g, x + 6, y + 8, 3, bh - 22, 1, Theme.ACCENT);
        Ui.text(g, Ui.clip(reqText, bw - 26), x + 16, y + 8, Theme.TEXT);
        String a = "[" + (accept == null ? "Y" : accept.getTranslatedKeyMessage().getString()) + "] Acceptă";
        String d = "[" + (decline == null ? "U" : decline.getTranslatedKeyMessage().getString()) + "] Refuză";
        Ui.text(g, a, x + 16, y + 22, Theme.OK);
        Ui.text(g, d, x + 16 + Ui.width(a) + 14, y + 22, Theme.BAD);
        float frac = Mth.clamp((reqUntil - now) / (float) reqTotal, 0f, 1f);
        Gfx.bar(g, x + 12, y + bh - 8, bw - 24, 3, frac, 0x33FFFFFF, Theme.ACCENT);
    }

    private static void drawFollow(GuiGraphics g, Minecraft mc, int w, int h) {
        if (followId == null || mc.player == null) return;
        double tx;
        double tz;
        double ty;
        Player p = mc.level == null ? null : mc.level.getPlayerByUUID(followId);
        if (p != null) {
            tx = p.getX();
            ty = p.getY();
            tz = p.getZ();
        } else if (fHas) {
            tx = fx;
            ty = fy;
            tz = fz;
        } else {
            return;
        }
        double dx = tx - mc.player.getX();
        double dz = tz - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz + Math.pow(ty - mc.player.getY(), 2));
        float want = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float rel = Mth.wrapDegrees(want - mc.player.getYRot());
        String text = "Urmărești " + followName + " · " + (int) dist + " m";
        int bw = Ui.width(text) + 52;
        int x = w / 2 - bw / 2;
        int y = h - 70;
        Gfx.rrect(g, x - 1, y - 1, bw + 2, 30, 9, 0x30FFFFFF);
        Gfx.rrect(g, x, y, bw, 28, 8, 0xD0181B21, 0xD00F1115);
        // sageata: triunghi rotit cu unghiul relativ fata de directia in care privesti
        float cx = x + 18;
        float cy = y + 14;
        double r = Math.toRadians(rel);
        float[] pts = new float[6];
        double[][] base = {{0, -8}, {6, 6}, {-6, 6}};
        for (int i = 0; i < 3; i++) {
            pts[i * 2] = (float) (cx + base[i][0] * Math.cos(r) - base[i][1] * Math.sin(r));
            pts[i * 2 + 1] = (float) (cy + base[i][0] * Math.sin(r) + base[i][1] * Math.cos(r));
        }
        Gfx.poly(g, pts, Theme.ACCENT);
        Ui.text(g, text, x + 36, y + 10, Theme.TEXT);
    }
}
