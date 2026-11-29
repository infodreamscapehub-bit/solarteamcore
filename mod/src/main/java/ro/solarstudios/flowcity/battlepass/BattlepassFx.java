package ro.solarstudios.flowcity.battlepass;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Efecte si desen procedural pentru Battle Pass: arta sezonului (desenata in cod, originala, pe teme), culorile raritatilor,
 * pictograma recompensei (modelul real al itemului cand exista) si cinematica de Level Up.
 */
public final class BattlepassFx {
    private BattlepassFx() {}

    // ------------------------------------------------------------------ raritati

    public static int rarityColor(String r) {
        switch (r == null ? "" : r.toUpperCase(Locale.ROOT)) {
            case "UNCOMMON":
                return 0xFF4FCB7A;
            case "RARE":
                return 0xFF38BDF8;
            case "EPIC":
                return 0xFFA78BFA;
            case "LEGENDARY":
                return 0xFFF5B942;
            case "MYTHIC":
                return 0xFFFF5C8A;
            case "EXCLUSIVE":
                return 0xFFFF8A3D;
            default:
                return 0xFF9CA3AF;
        }
    }

    public static String rarityLabel(String r) {
        switch (r == null ? "" : r.toUpperCase(Locale.ROOT)) {
            case "UNCOMMON":
                return "NEOBIȘNUIT";
            case "RARE":
                return "RAR";
            case "EPIC":
                return "EPIC";
            case "LEGENDARY":
                return "LEGENDAR";
            case "MYTHIC":
                return "MITIC";
            case "EXCLUSIVE":
                return "EXCLUSIV";
            default:
                return "COMUN";
        }
    }

    public static boolean showy(String r) {
        String u = r == null ? "" : r.toUpperCase(Locale.ROOT);
        return u.equals("RARE") || u.equals("EPIC") || u.equals("LEGENDARY") || u.equals("MYTHIC") || u.equals("EXCLUSIVE");
    }

    // ------------------------------------------------------------------ pictograma recompensei

    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    /** Stack-ul itemului vanilla dupa nume (cache); gol daca numele nu exista. */
    static ItemStack stack(String mat) {
        if (mat == null || mat.isEmpty()) return ItemStack.EMPTY;
        ItemStack s = STACKS.get(mat);
        if (s != null) return s;
        ItemStack out = ItemStack.EMPTY;
        try {
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft", mat.toLowerCase(Locale.ROOT)));
            if (it != null && it != net.minecraft.world.item.Items.AIR) out = new ItemStack(it);
        } catch (RuntimeException ignored) {
            // nume de item invalid: ramane pictograma procedurala
        }
        STACKS.put(mat, out);
        return out;
    }

    /** Pictograma unei recompense, centrata in (cx, cy), cu latura aproximativa {@code s}. */
    static void rewardIcon(GuiGraphics g, String type, String mat, float cx, float cy, float s, int rc) {
        ItemStack st = "item".equals(type) ? stack(mat) : ItemStack.EMPTY;
        if (!st.isEmpty()) {
            float k = s / 16f;
            g.pose().pushPose();
            g.pose().translate(cx - 8f * k, cy - 8f * k, 0);
            g.pose().scale(k, k, 1f);
            g.renderItem(st, 0, 0);
            g.pose().popPose();
            return;
        }
        switch (type == null ? "" : type) {
            case "money": {
                Gfx.disc(g, cx, cy, s * 0.46f, 0xFFC98A1B);
                Gfx.disc(g, cx, cy, s * 0.40f, 0xFFF5B942);
                Gfx.ring(g, cx, cy, s * 0.27f, s * 0.31f, 0xFFC98A1B, 0xFFC98A1B);
                Gfx.text(g, "$", cx, cy + s * 0.17f, s * 0.46f, 0xFF7A4B06, 1, true, 0f);
                break;
            }
            case "bank": {
                float w = s * 0.92f;
                float h = s * 0.62f;
                Gfx.rrect(g, cx - w / 2f, cy - h / 2f, w, h, 4f, 0xFF3B82F6, 0xFF1E3A8A);
                Gfx.rrect(g, cx - w / 2f, cy - h / 2f + h * 0.2f, w, h * 0.16f, 0f, 0x66000000);
                Gfx.rrect(g, cx - w / 2f + 3f, cy + h * 0.1f, w * 0.28f, h * 0.2f, 1.5f, 0xFFF5B942);
                break;
            }
            case "xp": {
                Gfx.disc(g, cx, cy, s * 0.44f, 0xFF166534);
                Gfx.disc(g, cx, cy, s * 0.36f, 0xFF4ADE80);
                FUi.starShape(g, cx, cy, s * 0.24f, s * 0.11f, 0xFF14532D);
                break;
            }
            case "badge": {
                FUi.icon(g, "shield", cx, cy, s * 0.95f, rc);
                FUi.starShape(g, cx, cy, s * 0.17f, s * 0.08f, 0xFFFFFFFF);
                break;
            }
            case "fcitem": {
                Gfx.rrect(g, cx - s * 0.4f, cy - s * 0.4f, s * 0.8f, s * 0.8f, 5f, rc);
                Gfx.rrect(g, cx - s * 0.4f + 2f, cy - s * 0.4f + 2f, s * 0.8f - 4f, s * 0.8f - 4f, 4f, 0xFF161B24);
                FUi.icon(g, "layers", cx, cy, s * 0.5f, rc);
                break;
            }
            case "command": {
                FUi.starShape(g, cx, cy, s * 0.48f, s * 0.22f, rc);
                FUi.starShape(g, cx, cy, s * 0.30f, s * 0.14f, 0xFF161B24);
                FUi.starShape(g, cx, cy, s * 0.18f, s * 0.08f, rc);
                break;
            }
            default:
                FUi.icon(g, "star", cx, cy, s * 0.8f, rc);
        }
    }

    // ------------------------------------------------------------------ arta sezonului

    private static final String[] THEMES = {"aurora", "ember", "ocean", "neon", "forest", "royal"};

    private static int[] palette(String theme) {
        // {cer sus, cer jos, accent 1, accent 2}
        switch (theme == null ? "" : theme) {
            case "ember":
                return new int[] {0xFF2A0F10, 0xFF5A1D12, 0xFFFF7A3D, 0xFFFFC857};
            case "ocean":
                return new int[] {0xFF06192F, 0xFF0B4E7A, 0xFF38BDF8, 0xFF22D3EE};
            case "neon":
                return new int[] {0xFF140A2E, 0xFF2B0F55, 0xFFFF3DA5, 0xFF3DE8FF};
            case "forest":
                return new int[] {0xFF08190F, 0xFF14402A, 0xFF7BE07A, 0xFFE6D65C};
            case "royal":
                return new int[] {0xFF1A1030, 0xFF3B1F5E, 0xFFF5B942, 0xFFC084FC};
            default:
                return new int[] {0xFF0B1B2E, 0xFF123B4A, 0xFF3EE6B0, 0xFF7C5CFF};
        }
    }

    public static String[] themes() {
        return THEMES.clone();
    }

    private static float hash(int i) {
        int x = i * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        return ((x ^ (x >>> 16)) & 0xFFFF) / 65535f;
    }

    /** Arta procedurala a sezonului in dreptunghiul dat; se anima cu timpul. Nu foloseste nicio imagine. */
    static void hero(GuiGraphics g, String theme, float x, float y, float w, float h, double t, float r) {
        int[] p = palette(theme);
        Gfx.rrect(g, x, y, w, h, r, p[0], p[1]);
        // stele fine
        for (int i = 0; i < 34; i++) {
            float sx = x + hash(i * 3) * w;
            float sy = y + hash(i * 3 + 1) * h * 0.7f;
            float tw = 0.5f + 0.5f * (float) Math.sin(t * (0.8 + hash(i * 3 + 2)) + i);
            Gfx.disc(g, sx, sy, 0.5f + hash(i + 90) * 0.9f, FTheme.alpha(0xFFFFFF, (int) (40 + 120 * tw)));
        }
        // aureole moi
        Gfx.disc(g, x + w * 0.72f, y + h * 0.38f, h * 0.62f, FTheme.alpha(p[2], 20), FTheme.alpha(p[2], 0), 0, 0);
        Gfx.disc(g, x + w * 0.30f, y + h * 0.15f, h * 0.55f, FTheme.alpha(p[3], 16), FTheme.alpha(p[3], 0), 0, 0);
        // panglici ondulate
        for (int k = 0; k < 4; k++) {
            int c = k % 2 == 0 ? p[2] : p[3];
            float base = y + h * (0.36f + 0.1f * k);
            float amp = h * (0.07f + 0.02f * k);
            float fx = 0.018f + 0.004f * k;
            float px0 = x;
            float py0 = base + (float) Math.sin(t * (0.5 + 0.12 * k) + k) * amp;
            for (float sx = 8f; sx <= w + 8f; sx += 8f) {
                float py1 = base + (float) Math.sin(sx * fx + t * (0.5 + 0.12 * k) + k * 1.7) * amp;
                Gfx.line(g, px0, py0, x + Math.min(sx, w), py1, 3.4f - k * 0.5f, FTheme.alpha(c, 70 - k * 10));
                px0 = x + Math.min(sx, w);
                py0 = py1;
            }
        }
        // creste in fata (triunghiuri), mai inchise
        float baseY = y + h;
        for (int i = 0; i < 6; i++) {
            float bx = x + (i - 0.5f) * w / 5f;
            float pk = h * (0.28f + 0.22f * hash(i + 7));
            Gfx.poly(g, new float[] {bx - w * 0.17f, baseY, bx, baseY - pk, bx + w * 0.17f, baseY}, FTheme.alpha(p[0], 200));
        }
        // emblema: stea mare, foarte discreta
        BattlepassHud.star(g, x + w * 0.8f, y + h * 0.46f, h * 0.42f, h * 0.19f, (float) (t * 6), FTheme.alpha(p[3], 34));
        BattlepassHud.star(g, x + w * 0.8f, y + h * 0.46f, h * 0.26f, h * 0.12f, (float) (-t * 9), FTheme.alpha(p[2], 44));
        // voal spre stanga, ca textul sa se citeasca
        Gfx.rrect(g, x, y, w * 0.62f, h, r, FTheme.alpha(0xFF0B0D11, 170), FTheme.alpha(0xFF0B0D11, 0));
    }

    // ------------------------------------------------------------------ cinematica Level Up

    /** Durata cinematicii in ms (mai lunga la nivelurile speciale). */
    static long luDuration() {
        return BattlepassClient.luSpecial > 0 ? 5200L : 3000L;
    }

    static boolean levelUpActive() {
        return BattlepassClient.luAt > 0 && System.currentTimeMillis() - BattlepassClient.luAt < luDuration();
    }

    /** Deseneaza cinematica pe o zona (w x h) in coordonatele curente. */
    static void levelUp(GuiGraphics g, float w, float h) {
        long up = System.currentTimeMillis() - BattlepassClient.luAt;
        if (BattlepassClient.luAt <= 0 || up >= luDuration()) return;
        boolean sp = BattlepassClient.luSpecial > 0;
        long dur = luDuration();
        float a = up < 260 ? up / 260f : up > dur - 520 ? (dur - up) / 520f : 1f;
        a = Math.max(0f, Math.min(1f, a));
        float cx = w / 2f;
        float cy = h / 2f - 6f;
        int c1 = sp ? 0xFFFF8A3D : FTheme.GOLD;
        int c2 = sp ? 0xFFC084FC : 0xFFFFE08A;
        Gfx.rrect(g, 0, 0, w, h, 0, FTheme.alpha(0xFF05070B, (int) (200 * a)));
        float k = Math.min(1f, up / 900f);
        float ek = 1f - (1f - k) * (1f - k);
        // raze rotative
        int rays = sp ? 18 : 12;
        for (int i = 0; i < rays; i++) {
            double ang = i * Math.PI * 2 / rays + up / (sp ? 1400.0 : 2200.0);
            float len = (sp ? 150f : 110f) * ek;
            float wd = sp ? 9f : 6f;
            float x1 = cx + (float) Math.cos(ang) * len;
            float y1 = cy + (float) Math.sin(ang) * len;
            float nx = (float) -Math.sin(ang) * wd;
            float ny = (float) Math.cos(ang) * wd;
            Gfx.poly(g, new float[] {cx + nx * 0.2f, cy + ny * 0.2f, x1, y1, cx - nx * 0.2f, cy - ny * 0.2f},
                FTheme.alpha(i % 2 == 0 ? c1 : c2, (int) (70 * a)));
        }
        // unda de soc
        float rr = 18f + 120f * ek;
        Gfx.ring(g, cx, cy, rr - 2f, rr, FTheme.alpha(c1, (int) (170 * a * (1f - k))), FTheme.alpha(c1, (int) (170 * a * (1f - k))));
        if (sp) {
            float r2 = 10f + 90f * ek;
            Gfx.ring(g, cx, cy, r2 - 1.5f, r2, FTheme.alpha(c2, (int) (150 * a * (1f - k))), FTheme.alpha(c2, (int) (150 * a * (1f - k))));
        }
        // medalion
        float pop = 1f + 0.14f * (float) Math.sin(Math.min(1f, up / 500f) * Math.PI);
        float mr = 34f * pop;
        Gfx.disc(g, cx, cy, mr + 7f, FTheme.alpha(c1, (int) (50 * a)));
        Gfx.disc(g, cx, cy, mr, FTheme.alpha(0xFF10131A, (int) (250 * a)));
        Gfx.ring(g, cx, cy, mr - 2.4f, mr, FTheme.alpha(c1, (int) (255 * a)), FTheme.alpha(c1, (int) (255 * a)));
        BattlepassHud.star(g, cx, cy - 2f, mr * 0.78f, mr * 0.36f, (float) (up * 0.03), FTheme.alpha(c1, (int) (255 * a)));
        BattlepassHud.star(g, cx, cy - 2f, mr * 0.6f, mr * 0.28f, (float) (up * 0.03), FTheme.alpha(c2, (int) (255 * a)));
        Gfx.text(g, String.valueOf(BattlepassClient.luTo), cx, cy + 6f, 17f, FTheme.alpha(0xFF1A1305, (int) (255 * a)), 1, true, 0f);
        // titlu
        String title = sp ? "NIVEL SPECIAL" : "NIVEL NOU";
        Gfx.text(g, title, cx, cy + mr + 24f, sp ? 15f : 12f, FTheme.alpha(c1, (int) (255 * a)), 1, true, 1.2f);
        String sub = BattlepassClient.luTo - BattlepassClient.luFrom > 1
            ? "Ai avansat de la nivelul " + BattlepassClient.luFrom + " la " + BattlepassClient.luTo
            : "Ai ajuns la nivelul " + BattlepassClient.luTo;
        Gfx.text(g, sub, cx, cy + mr + 38f, 7.4f, FTheme.alpha(0xFFFFFFFF, (int) (230 * a)), 1, true, 0f);
        if (BattlepassClient.claimable > 0) {
            Gfx.text(g, "Ai recompense de colectat", cx, cy + mr + 50f, 6.6f, FTheme.alpha(FTheme.OK, (int) (240 * a)), 1, true, 0f);
        }
        // scantei
        int n = sp ? 26 : 14;
        for (int i = 0; i < n; i++) {
            float ph = hash(i + 11);
            float life = (up / 1000f + ph) % 1f;
            double ang = hash(i + 51) * Math.PI * 2;
            float d = 30f + 120f * life * (0.5f + hash(i + 31));
            float sx = cx + (float) Math.cos(ang) * d;
            float sy = cy + (float) Math.sin(ang) * d * 0.8f + 30f * life * life;
            BattlepassHud.star(g, sx, sy, 3.6f * (1f - life * 0.5f), 1.6f, up * 0.2f + i * 30, FTheme.alpha(i % 2 == 0 ? c1 : c2, (int) (230 * a * (1f - life))));
        }
    }
}
