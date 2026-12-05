package ro.solarstudios.flowcity.wheel;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import ro.solarstudios.flowcity.content.ModContent;

/** Starea animatiei rotilor 3D de pe client (pozitie -> unghi) si efectele de castig. Doar thread-ul clientului. */
public final class WheelFx {
    private WheelFx() {}

    /** Animatia unei roti: pana la `end` se invarte spre `to`, apoi sta pe premiu pana la `holdUntil`, apoi se invarte lent. */
    public static final class Anim {
        public long start;
        public long end;
        public long holdUntil;
        public double from;
        public double to;
        public int index = -1;
        public int n = 12;
        public String who = "";
        public String prize = "";
        public String detail = "";
        public boolean mine;
        public boolean ended = true;
        public int lastSeg = -1;
        public long lastInfoReq;
    }

    private static final Map<Long, Anim> MAP = new HashMap<>();
    private static final Random RND = new Random();
    private static long lastInfo;
    private static long lastUse;
    private static final double IDLE_DEG_PER_MS = 0.005;

    public static Anim get(BlockPos pos) {
        long key = pos.asLong();
        Anim a = MAP.get(key);
        if (a == null) {
            a = new Anim();
            long now = System.currentTimeMillis();
            a.start = now;
            a.end = now;
            a.holdUntil = now;
            a.from = (pos.hashCode() & 255) * 1.4; // roti diferite nu pornesc sincron
            a.to = a.from;
            MAP.put(key, a);
        }
        return a;
    }

    /** Unghiul rotii (grade, in sens orar vazut din fata) la momentul now. */
    public static double angle(Anim a, long now) {
        if (now < a.end) {
            double t = Math.max(0.0, Math.min(1.0, (double) (now - a.start) / Math.max(1L, a.end - a.start)));
            double e = 1.0 - Math.pow(1.0 - t, 4.0);
            return a.from + (a.to - a.from) * e;
        }
        if (now < a.holdUntil) return a.to;
        return a.to + (now - a.holdUntil) * IDLE_DEG_PER_MS;
    }

    public static boolean spinning(Anim a, long now) {
        return now < a.end;
    }

    public static boolean showingWinner(Anim a, long now) {
        return now >= a.end && now < a.holdUntil && !a.who.isEmpty();
    }

    /** Porneste o rotire catre premiul `index` (decis deja de server). */
    public static void start(BlockPos pos, int index, int n, String who, String prize, String detail, int animSec, boolean mine) {
        Anim a = get(pos);
        long now = System.currentTimeMillis();
        double cur = angle(a, now);
        int cnt = Math.max(2, n);
        double seg = 360.0 / cnt;
        double center = (Math.max(0, Math.min(cnt - 1, index)) + 0.5) * seg;
        double jitter = (RND.nextDouble() - 0.5) * seg * 0.6;
        double need = ((-center + jitter - cur) % 360.0 + 360.0) % 360.0;
        int sec = Math.max(3, Math.min(20, animSec));
        a.from = cur;
        a.to = cur + 360.0 * (3 + sec) + need;
        a.start = now;
        a.end = now + sec * 1000L;
        a.holdUntil = a.end + 9000L;
        a.index = index;
        a.n = cnt;
        a.who = who == null ? "" : who;
        a.prize = prize == null ? "" : prize;
        a.detail = detail == null ? "" : detail;
        a.mine = mine;
        a.ended = false;
        a.lastSeg = -1;
    }

    // ------------------------------------------------------------------ interactiune

    /** Click dreapta pe bloc: rotire (sau ecranul cu premii la Shift). */
    public static void use(BlockPos pos, boolean shift) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        if (shift) {
            WheelClient.sendAction("panel", new com.google.gson.JsonObject());
            return;
        }
        Anim a = get(pos);
        if (spinning(a, now)) {
            mc.player.displayClientMessage(Component.literal("Roata se invârte..."), true);
            return;
        }
        if (now - lastUse < 1500L) return;
        lastUse = now;
        if (WheelState.prizes.isEmpty()) WheelClient.requestInfo();
        WheelClient.spinAt(pos);
    }

    /** Cere informatiile rotii (premii, stare) daca nu le avem, cel mult o data la cateva secunde. */
    public static void ensureInfo() {
        long now = System.currentTimeMillis();
        // fara date: reincercam des; cu date: reimprospatam rar (premiile se pot schimba din editor)
        if (now - lastInfo < (WheelState.prizes.isEmpty() ? 8000L : 60000L)) return;
        lastInfo = now;
        WheelClient.requestInfo();
    }

    // ------------------------------------------------------------------ evenimente

    public static void register() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(WheelFx::renderers);
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ModContent.WHEEL_BE.get(), WheelBlockRenderer::new);
    }

    public static final class Events {
        @SubscribeEvent
        public void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || MAP.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            long now = System.currentTimeMillis();
            Iterator<Map.Entry<Long, Anim>> it = MAP.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Long, Anim> en = it.next();
                Anim a = en.getValue();
                if (mc.level == null) {
                    it.remove();
                    continue;
                }
                if (!a.ended && now >= a.end) {
                    a.ended = true;
                    finish(mc, BlockPos.of(en.getKey()), a);
                }
            }
        }

        @SubscribeEvent
        public void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) {
            MAP.clear();
        }
    }

    private static void finish(Minecraft mc, BlockPos pos, Anim a) {
        if (mc.level == null || mc.player == null) return;
        if (!mc.level.isLoaded(pos)) return;
        BlockState st = mc.level.getBlockState(pos);
        if (!(st.getBlock() instanceof ro.solarstudios.flowcity.wheel.WheelBlock)) return;
        Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
        double cx = pos.getX() + 0.5 + f.getStepX() * 0.5;
        double cy = pos.getY() + 1.8;
        double cz = pos.getZ() + 0.5 + f.getStepZ() * 0.5;
        if (mc.player.distanceToSqr(cx, cy, cz) < 40.0 * 40.0) {
            mc.level.playLocalSound(cx, cy, cz, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.0f, false);
            for (int i = 0; i < 40; i++) {
                double vx = (RND.nextDouble() - 0.5) * 0.35 + f.getStepX() * 0.08;
                double vy = RND.nextDouble() * 0.25 + 0.05;
                double vz = (RND.nextDouble() - 0.5) * 0.35 + f.getStepZ() * 0.08;
                mc.level.addParticle(i % 3 == 0 ? ParticleTypes.FIREWORK : (i % 3 == 1 ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER),
                    cx + (RND.nextDouble() - 0.5) * 0.8, cy + (RND.nextDouble() - 0.5) * 0.6, cz + (RND.nextDouble() - 0.5) * 0.8, vx, vy, vz);
            }
        }
        if (a.mine) {
            String text = "Ai câștigat: " + a.prize + (a.detail.isEmpty() ? "" : " (" + a.detail + ")");
            mc.player.displayClientMessage(Component.literal(text), true);
        }
    }
}
