package ro.solarstudios.flowcity.interact;

import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Theme;

/**
 * Iconitele meniului de interactiune, desenate din forme (nu din imagini): raman clare la orice scara si iau culoarea accentului.
 * {@code s} = jumatate din latura (in pixeli GUI); detaliile "decupate" folosesc o varianta mai inchisa a culorii.
 */
final class InteractIcons {
    private InteractIcons() {}

    static void draw(GuiGraphics g, String id, float cx, float cy, float s, int col) {
        int dk = Theme.mix(col, 0xFF0B0D10, 0.62f);
        switch (id) {
            case "profile":
                person(g, cx, cy, s, col);
                break;
            case "idcard":
            case "license":
                Gfx.rrect(g, cx - s, cy - 0.68f * s, 2 * s, 1.36f * s, 0.2f * s, col);
                Gfx.disc(g, cx - 0.5f * s, cy - 0.08f * s, 0.26f * s, dk);
                Gfx.rrect(g, cx - 0.5f * s, cy + 0.2f * s, 0.55f * s, 0.2f * s, 0.1f * s, dk);
                Gfx.rrect(g, cx + 0.15f * s, cy - 0.35f * s, 0.65f * s, 0.14f * s, 0.07f * s, dk);
                Gfx.rrect(g, cx + 0.15f * s, cy - 0.05f * s, 0.65f * s, 0.14f * s, 0.07f * s, dk);
                if (id.equals("license")) Gfx.ring(g, cx + 0.48f * s, cy + 0.33f * s, 0.14f * s, 0.26f * s, dk, dk);
                break;
            case "message":
                Gfx.rrect(g, cx - s, cy - 0.78f * s, 2 * s, 1.4f * s, 0.35f * s, col);
                Gfx.poly(g, new float[] {cx - 0.5f * s, cy + 0.5f * s, cx - 0.1f * s, cy + 0.5f * s, cx - 0.55f * s, cy + 1.0f * s}, col);
                for (int i = -1; i <= 1; i++) Gfx.disc(g, cx + i * 0.5f * s, cy - 0.08f * s, 0.14f * s, dk);
                break;
            case "greet":
                Gfx.rrect(g, cx - 0.55f * s, cy - 0.05f * s, 1.1f * s, 0.95f * s, 0.3f * s, col);
                for (int i = 0; i < 4; i++) Gfx.rrect(g, cx - 0.55f * s + i * 0.29f * s, cy - 0.85f * s + (i == 0 || i == 3 ? 0.2f * s : 0), 0.22f * s, 0.95f * s, 0.11f * s, col);
                Gfx.line(g, cx - 0.55f * s, cy + 0.2f * s, cx - 0.95f * s, cy - 0.15f * s, 0.3f * s, col);
                break;
            case "trade":
                Gfx.line(g, cx - s, cy - 0.35f * s, cx + 0.7f * s, cy - 0.35f * s, 0.2f * s, col);
                Gfx.poly(g, new float[] {cx + s, cy - 0.35f * s, cx + 0.5f * s, cy - 0.8f * s, cx + 0.5f * s, cy + 0.1f * s}, col);
                Gfx.line(g, cx + s, cy + 0.4f * s, cx - 0.7f * s, cy + 0.4f * s, 0.2f * s, col);
                Gfx.poly(g, new float[] {cx - s, cy + 0.4f * s, cx - 0.5f * s, cy - 0.05f * s, cx - 0.5f * s, cy + 0.85f * s}, col);
                break;
            case "give":
                Gfx.rrect(g, cx - 0.8f * s, cy + 0.05f * s, 1.6f * s, 0.85f * s, 0.15f * s, col);
                Gfx.rrect(g, cx - 0.1f * s, cy + 0.05f * s, 0.2f * s, 0.85f * s, 0, dk);
                Gfx.line(g, cx, cy - 0.9f * s, cx, cy - 0.15f * s, 0.2f * s, col);
                Gfx.poly(g, new float[] {cx - 0.4f * s, cy - 0.3f * s, cx + 0.4f * s, cy - 0.3f * s, cx, cy + 0.1f * s}, col);
                break;
            case "group":
                person(g, cx - 0.62f * s, cy + 0.05f * s, s * 0.72f, Theme.mix(col, 0xFF000000, 0.25f));
                person(g, cx + 0.62f * s, cy + 0.05f * s, s * 0.72f, Theme.mix(col, 0xFF000000, 0.25f));
                person(g, cx, cy, s * 0.9f, col);
                break;
            case "leave":
                Gfx.rrect(g, cx - 0.9f * s, cy - 0.9f * s, 1.1f * s, 1.8f * s, 0.12f * s, col);
                Gfx.line(g, cx - 0.1f * s, cy, cx + 0.8f * s, cy, 0.2f * s, dk);
                Gfx.poly(g, new float[] {cx + 0.95f * s, cy, cx + 0.5f * s, cy - 0.4f * s, cx + 0.5f * s, cy + 0.4f * s}, col);
                break;
            case "help":
                Gfx.disc(g, cx, cy, s, col);
                Gfx.rrect(g, cx - 0.1f * s, cy - 0.6f * s, 0.2f * s, 0.75f * s, 0.1f * s, dk);
                Gfx.disc(g, cx, cy + 0.5f * s, 0.13f * s, dk);
                break;
            case "follow":
                Gfx.poly(g, new float[] {cx, cy - s, cx + 0.8f * s, cy + 0.15f * s, cx + 0.25f * s, cy + 0.15f * s, cx + 0.25f * s, cy + 0.9f * s,
                    cx - 0.25f * s, cy + 0.9f * s, cx - 0.25f * s, cy + 0.15f * s, cx - 0.8f * s, cy + 0.15f * s}, col);
                break;
            case "report":
                Gfx.poly(g, new float[] {cx, cy - s, cx + s, cy + 0.85f * s, cx - s, cy + 0.85f * s}, col);
                Gfx.rrect(g, cx - 0.1f * s, cy - 0.3f * s, 0.2f * s, 0.65f * s, 0.1f * s, dk);
                Gfx.disc(g, cx, cy + 0.62f * s, 0.12f * s, dk);
                break;
            case "search":
                Gfx.ring(g, cx - 0.2f * s, cy - 0.2f * s, 0.5f * s, 0.78f * s, col, col);
                Gfx.line(g, cx + 0.38f * s, cy + 0.38f * s, cx + 0.95f * s, cy + 0.95f * s, 0.3f * s, col);
                break;
            case "cuffs":
                Gfx.ring(g, cx - 0.5f * s, cy, 0.38f * s, 0.7f * s, col, col);
                Gfx.ring(g, cx + 0.5f * s, cy, 0.38f * s, 0.7f * s, col, col);
                Gfx.rrect(g, cx - 0.25f * s, cy - 0.1f * s, 0.5f * s, 0.2f * s, 0.1f * s, col);
                break;
            case "escort":
                person(g, cx - 0.35f * s, cy, s * 0.85f, col);
                Gfx.line(g, cx + 0.25f * s, cy, cx + 0.8f * s, cy, 0.2f * s, col);
                Gfx.poly(g, new float[] {cx + s, cy, cx + 0.65f * s, cy - 0.32f * s, cx + 0.65f * s, cy + 0.32f * s}, col);
                break;
            case "ambulance":
            case "treat":
                Gfx.rrect(g, cx - 0.28f * s, cy - s, 0.56f * s, 2 * s, 0.14f * s, col);
                Gfx.rrect(g, cx - s, cy - 0.28f * s, 2 * s, 0.56f * s, 0.14f * s, col);
                break;
            case "heart":
                Gfx.disc(g, cx - 0.4f * s, cy - 0.3f * s, 0.5f * s, col);
                Gfx.disc(g, cx + 0.4f * s, cy - 0.3f * s, 0.5f * s, col);
                Gfx.poly(g, new float[] {cx - 0.88f * s, cy - 0.1f * s, cx + 0.88f * s, cy - 0.1f * s, cx, cy + 0.95f * s}, col);
                break;
            case "stretcher":
                Gfx.rrect(g, cx - s, cy - 0.15f * s, 2 * s, 0.4f * s, 0.15f * s, col);
                Gfx.disc(g, cx - 0.6f * s, cy + 0.6f * s, 0.2f * s, col);
                Gfx.disc(g, cx + 0.6f * s, cy + 0.6f * s, 0.2f * s, col);
                Gfx.rrect(g, cx - 0.12f * s, cy - 0.7f * s, 0.24f * s, 0.5f * s, 0.1f * s, col);
                Gfx.rrect(g, cx - 0.35f * s, cy - 0.55f * s, 0.7f * s, 0.2f * s, 0.1f * s, col);
                break;
            case "admin":
                Gfx.poly(g, new float[] {cx - 0.8f * s, cy - 0.8f * s, cx + 0.8f * s, cy - 0.8f * s, cx + 0.8f * s, cy + 0.1f * s, cx, cy + s, cx - 0.8f * s, cy + 0.1f * s}, col);
                Gfx.line(g, cx - 0.3f * s, cy - 0.05f * s, cx - 0.05f * s, cy + 0.3f * s, 0.2f * s, dk);
                Gfx.line(g, cx - 0.05f * s, cy + 0.3f * s, cx + 0.4f * s, cy - 0.35f * s, 0.2f * s, dk);
                break;
            case "tp":
                for (int i = 0; i < 3; i++) Gfx.disc(g, cx - 0.9f * s + i * 0.5f * s, cy, 0.14f * s, col);
                Gfx.poly(g, new float[] {cx + s, cy, cx + 0.45f * s, cy - 0.5f * s, cx + 0.45f * s, cy + 0.5f * s}, col);
                break;
            default:
                Gfx.disc(g, cx, cy, 0.6f * s, col);
                break;
        }
    }

    private static void person(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.disc(g, cx, cy - 0.45f * s, 0.34f * s, col);
        Gfx.rrect(g, cx - 0.65f * s, cy + 0.05f * s, 1.3f * s, 0.9f * s, 0.4f * s, col);
    }
}
